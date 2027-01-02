import assert from 'node:assert/strict'
import test from 'node:test'
import { originalPriceChanged, savingsSummary, estimatedTotal, matchOffer, offerSubtotal, rentalDefaults, winterWindow, replaceItem, winterSelections, type WinterItem } from './winter.ts'

const item: WinterItem = {
  id: '1', name: '雪板', category: '装备', campgroundId: '2', kind: 'equipment', quantity: 2,
  startAt: '2027-12-20T09:00:00+08:00', endAt: '2027-12-20T17:00:00+08:00',
  price: '100.00', deposit: '50.00', available: 2,
}

test('equipment follows day and overnight stays in Beijing time', () => {
  const now = Date.parse('2027-06-30T10:00:00+08:00')
  const day = { startAt: '2027-07-01T01:00:00Z', endAt: '2027-07-01T10:00:00Z' }
  assert.deepEqual(rentalDefaults([day, day], now),
    { date: '2027-07-01', start: '09:00', until: '2027-07-01', end: '18:00' })
  assert.deepEqual(rentalDefaults([day], Date.parse('2027-07-01T11:15:30+08:00')),
    { date: '2027-07-01', start: '11:16', until: '2027-07-01', end: '18:00' })
  const night = { startAt: '2027-07-01T15:00:00+08:00', endAt: '2027-07-02T11:00:00+08:00' }
  const preset = rentalDefaults([night], now)
  assert.deepEqual(winterWindow(preset.date, preset), { from: night.startAt, to: night.endAt })
})

test('without a common future stay, default to the next 09:00 pickup', () => {
  const today = Date.parse('2027-12-31T09:00:00+08:00')
  assert.equal(rentalDefaults([], today - 1).date, '2027-12-31')
  const next = { date: '2028-01-01', start: '09:00', until: '2028-01-01', end: '17:00' }
  assert.deepEqual(rentalDefaults([], today), next)
  assert.deepEqual(rentalDefaults([item], today), next)
  const future = { ...item, startAt: '2028-02-01T09:00:00+08:00', endAt: '2028-02-01T18:00:00+08:00' }
  assert.deepEqual(rentalDefaults([future, { ...future, endAt: '2028-02-02T11:00:00+08:00' }], today), next)
})

test('mixed selections omit local price labels and include deposit exactly once per unit', () => {
  const items: WinterItem[] = [
    { ...item, quantity: 1 },
    { ...item, kind: 'ski', quantity: 1, deposit: '0.00' },
    { ...item, kind: 'ski', id: '2', quantity: 1, price: '200.00', deposit: '0.00' },
    { ...item, kind: 'lift', quantity: 1, price: '90.00', deposit: '0.00' },
  ]
  assert.equal(estimatedTotal('1280.00', items), '1820.00')
  assert.deepEqual(winterSelections(items), {
    skiSelections: [{ skiSessionId: '1', quantity: 1 }, { skiSessionId: '2', quantity: 1 }],
    liftSelections: [{ liftSlotId: '1', quantity: 1 }],
    equipmentSelections: [{ equipmentModelId: '1', startAt: item.startAt, endAt: item.endAt, quantity: 1 }],
  })
})

test('winter-only totals retain fractional cents precision without floating point', () => {
  assert.equal(estimatedTotal('0.00', [{ ...item, price: '0.10', deposit: '0.20' }]), '0.60')
  assert.equal(estimatedTotal('1280.00', []), '1280.00')
})

test('a duplicate model replaces its previous rental without replacing a different kind', () => {
  const ticket = { ...item, kind: 'ski' as const }
  const changed = { ...item, quantity: 1 }
  assert.deepEqual(replaceItem([item, ticket], changed), [ticket, changed])
})

test('revalidation rejects expired, rescheduled, missing, wrong camp or insufficient offers', () => {
  const start = Date.parse(item.startAt)
  assert.equal(matchOffer(item, [], 0), null)
  assert.equal(matchOffer(item, [item], start), null)
  for (const change of [{ available: 1 }, { campgroundId: '3' }, { startAt: item.endAt }]) {
    assert.equal(matchOffer(item, [{ ...item, ...change }], 0), null)
  }
  assert.equal(matchOffer(item, [{ ...item, price: '80.00', startAt: '2027-12-20T01:00:00Z' }], 0)?.price, '80.00')
})

test('ski and lift queries span one Shanghai calendar day including year end', () => {
  assert.deepEqual(winterWindow('2027-12-31'), { from: '2027-12-31T00:00:00+08:00', to: '2027-12-31T16:00:00.000Z' })
  assert.equal(winterWindow(''), null)
})

test('rentals reject missing or reversed times and allow overnight returns', () => {
  const rental = { start: '17:00', until: '2027-12-20', end: '09:00' }
  assert.equal(winterWindow('2027-12-20', rental), null)
  assert.equal(winterWindow('2027-12-20', { ...rental, end: '17:00' }), null)
  assert.equal(winterWindow('2027-12-20', { ...rental, start: '' }), null)
  assert.equal(winterWindow('2027-12-20', { ...rental, until: '2027-12-21' })?.to, '2027-12-21T09:00:00+08:00')
})

test('offer preview includes deposit per unit and suppresses invalid quantities', () => {
  assert.equal(offerSubtotal(item, 2), '300.00')
  assert.equal(offerSubtotal({ ...item, kind: 'lift', deposit: '0.00' }, 2), '200.00')
  for (const q of [null, 0, -1, 1.1, 3]) assert.equal(offerSubtotal(item, q), null)
})

test('a server discount alone does not trigger the stale price warning', () => {
  const pass = { ...item, kind: 'ski' as const, price: '188.00', deposit: '0.00' }
  assert.equal(originalPriceChanged(pass, '357.20', '18.80'), false)
  assert.equal(originalPriceChanged(pass, '357.21', '18.80'), true)
})

test('checkout reconciles the server total and each saving exactly once', () => {
  const quote = { currency: 'CNY' as const, totalAmount: '1000.01', items: [], packages: [],
    winterItems: [{ itemType: 'SKI_TICKET', targetId: '1', name: '日票', quantity: 2, subtotal: '1000.01', multiDayDiscount: '12.99' }] }
  assert.deepEqual(savingsSummary(quote), { original: '1013.00', saved: '12.99' })
  assert.equal(savingsSummary({ ...quote, winterItems: [] }), null)
})
