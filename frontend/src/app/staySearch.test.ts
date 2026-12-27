import assert from 'node:assert/strict'
import test from 'node:test'
import { calendarNight, shiftStay, buildLodgingSelection, defaultStaySearch, lodgingPhoto, normalizeStaySearch, stayDetailParams, staySearchFromParams, staySearchParams } from './staySearch.ts'

test('home day pass ignores a cleared departure and preserves the chosen campground', () => {
  const search = normalizeStaySearch({ ...defaultStaySearch(), campgroundId: '7', stayMode: 'DAY_PASS', departureDate: '' })
  const result = staySearchFromParams(staySearchParams(search))
  assert.equal(result.campgroundId, '7')
  assert.equal(result.departureDate, result.arrivalDate)
  assert.equal(buildLodgingSelection('9', result).endAt, result.arrivalDate + 'T18:00:00+08:00')
})

test('overnight search uses the frozen Shanghai check-in and check-out times', () => {
  assert.deepEqual(buildLodgingSelection('9', {
    arrivalDate: '2026-12-20', departureDate: '2026-12-22', stayMode: 'OVERNIGHT', guestCount: 3,
  }), {
    resourceUnitId: '9', stayMode: 'OVERNIGHT', startAt: '2026-12-20T15:00:00+08:00',
    endAt: '2026-12-22T11:00:00+08:00', guestCount: 3,
  })
})

test('day pass stays within one business day', () => {
  const result = buildLodgingSelection('4', {
    arrivalDate: '2026-08-08', departureDate: '2026-08-09', stayMode: 'DAY_PASS', guestCount: 1,
  })
  assert.equal(result.startAt, '2026-08-08T09:00:00+08:00')
  assert.equal(result.endAt, '2026-08-08T18:00:00+08:00')
})

test('overnight rejects a non-increasing date range', () => {
  assert.throws(() => buildLodgingSelection('1', {
    arrivalDate: '2026-12-20', departureDate: '2026-12-20', stayMode: 'OVERNIGHT', guestCount: 2,
  }), /离店日期/)
})

test('stay search values including campground round-trip through URL parameters', () => {
  const values = { campgroundId: '7', arrivalDate: '2026-07-01', departureDate: '2026-07-03', stayMode: 'OVERNIGHT' as const, guestCount: 4, resourceKind: 'CABIN' as const }
  assert.deepEqual(staySearchFromParams(staySearchParams(values), new Date('2026-01-01T00:00:00Z')), values)
})

test('default search starts tomorrow in Shanghai', () => {
  assert.deepEqual(defaultStaySearch(new Date('2026-12-01T16:30:00Z')), {
    arrivalDate: '2026-12-03', departureDate: '2026-12-04', stayMode: 'OVERNIGHT', guestCount: 2,
  })
})

test('detail link keeps the selected filters, actual campground and return page', () => {
  const search = { ...defaultStaySearch(), campgroundId: '6', resourceKind: 'CABIN' as const }
  const params = stayDetailParams(search, '7', 2)
  assert.deepEqual(staySearchFromParams(params), { ...search, campgroundId: '7' })
  assert.equal(params.get('page'), '2')
  assert.equal(stayDetailParams(search, '7', 0).has('page'), false)
})

test('every lodging category has a local landscape illustration', () => {
  for (const kind of ['CABIN', 'HOMESTAY_ROOM', 'GRASS_SITE', 'PLATFORM_SITE', 'RV_SITE'] as const) {
    assert.match(lodgingPhoto(kind), /^\/alpine\/[a-z]+\.jpg$/)
  }
})

test('calendar moves both boundaries across years and keeps day passes on one date', () => {
  const stay = { ...defaultStaySearch(), arrivalDate: '2026-12-30', departureDate: '2027-01-02' }
  const next = shiftStay(stay, 2)
  assert.equal(next.arrivalDate, '2027-01-01')
  assert.equal(next.departureDate, '2027-01-04')
  assert.deepEqual(shiftStay(next, -2), stay)
  assert.equal(shiftStay({ ...stay, stayMode: 'DAY_PASS' }, 2).departureDate, next.arrivalDate)
})

test('calendar prices one night independently of the selected seven-night stay', () => {
  const stay = { ...defaultStaySearch(), arrivalDate: '2026-12-28', departureDate: '2027-01-04' }
  const night = calendarNight('9', stay, '2026-12-31')
  assert.equal(night.startAt, '2026-12-31T15:00:00+08:00')
  assert.equal(night.endAt, '2027-01-01T11:00:00+08:00')
  assert.equal(stay.departureDate, '2027-01-04')
})
