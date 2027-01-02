import assert from 'node:assert/strict'
import test from 'node:test'
import { monthDays, onDay } from './calendarRules.ts'
import { stayProgress, equipmentFacts, validOrderId, cancellationAvailability, filterOrders, priceExplanationLines, contactPhonePattern } from './orderRules.ts'
import type { OrderResponse, OrderSummaryResponse } from '../types/api.ts'

test('结算电话支持手机号、座机和国际号码，要求 7 至 15 位数字', () => {
  for (const value of ['1234567', '13800000000', '020-12345678', '+86 138 0000 0000', '+123456789012345']) {
    assert.equal(contactPhonePattern.test(value), true, value)
  }
  for (const value of ['', '   ', '123456', '1234567890123456', 'abc@example.com', '1380000ABCD', '123--4567', '123+4567']) {
    assert.equal(contactPhonePattern.test(value), false, value)
  }
})

const summary = (id: string, status: OrderSummaryResponse['status']): OrderSummaryResponse => ({
  id, orderNo: `SO-${id}`, status, currency: 'CNY', totalAmount: '1280.00',
  createdAt: '2026-12-02T12:00:00+08:00', updatedAt: '2026-12-02T12:00:00+08:00',
})

test('order filtering is explicitly limited to the current page data', () => {
  const orders = [summary('A1', 'CONFIRMED'), summary('B2', 'CANCELLED')]
  assert.deepEqual(filterOrders(orders, 'a1', 'ALL').map((order) => order.id), ['A1'])
  assert.deepEqual(filterOrders(orders, '', 'CANCELLED').map((order) => order.id), ['B2'])
})

test('only untouched pending or confirmed orders are cancellable', () => {
  const order = { ...summary('1', 'CONFIRMED'), contact: { name: 'Test', phone: '1' }, packages: [], items: [], } as OrderResponse
  assert.equal(cancellationAvailability(order).allowed, true)
  assert.equal(cancellationAvailability({ ...order, items: [{ id: '1', itemType: 'LODGING', itemName: 'Cabin', status: 'IN_USE', quantity: 1, unitPrice: '1.00', subtotal: '1.00' }] }).allowed, false)
  assert.equal(cancellationAvailability({ ...order, status: 'COMPLETED' }).allowed, false)
})

test('price explanations use only string lines from the frozen object field', () => {
  assert.deepEqual(priceExplanationLines({ priceExplanation: { explanation: ['基础价', 42, '周末价'] } }), ['基础价', '周末价'])
  assert.deepEqual(priceExplanationLines({ priceExplanation: null }), [])
})

test('lookup preserves bigint precision and rejects path fragments', () => {
  assert.equal(validOrderId('9223372036854775807'), true)
  for (const id of ['0', '01', '-1', '9223372036854775808', '../1', '1?status=HELD', '1.5']) {
    assert.equal(validOrderId(id), false)
  }
})

test('calendar uses Shanghai midnight and half-open intervals', () => {
  assert.equal(monthDays('2028-02').length, 29)
  assert.equal(monthDays('2027-02').length, 28)
  const interval = { source: 'LODGING', status: 'HELD', startAt: '2027-01-31T16:00:00Z', endAt: '2027-02-01T16:00:00Z' } as const
  assert.equal(onDay('2027-01-31', interval), false)
  assert.equal(onDay('2027-02-01', interval), true)
  assert.equal(onDay('2027-02-02', interval), false)
  assert.equal(onDay('2027-02-02', { source: 'MAINTENANCE', status: 'OPEN' }), true)
})

test('equipment facts distinguish per-unit deposit, assets and overdue rentals', () => {
  const item = {
    modelId: '1', modelCode: 'SN', modelName: '雪板', rentalStatus: 'OVERDUE', quantity: 2, depositAmount: '50.00',
    rentalPeriod: { startAt: '2027-01-01T10:00:00Z', endAt: '2027-01-02T10:00:00Z' }, assetCodes: ['A1', 'A2'],
  } as const
  const lines = equipmentFacts({ ...item, trackingMode: 'ASSET', assetCodes: [...item.assetCodes] })
  assert.match(lines.join(' '), /已逾期.*每件押金 ¥50.00.*A1、A2/)
  assert.equal(equipmentFacts({ ...item, trackingMode: 'BULK', assetCodes: [] }).length, 2)
})

test('stay actions follow the half-open arrival window and allow late departure', () => {
  const stay = { resourceUnitId: '1', stayMode: 'OVERNIGHT' as const, guestCount: 2, occupancyStatus: 'CONFIRMED',
    startAt: '2027-01-01T14:00:00+08:00', endAt: '2027-01-02T12:00:00+08:00' }
  const start = Date.parse(stay.startAt), end = Date.parse(stay.endAt)
  assert.equal(stayProgress('CONFIRMED', stay, start - 1)?.early, true)
  assert.equal(stayProgress('CONFIRMED', stay, start)?.early, false)
  assert.equal(stayProgress('CONFIRMED', stay, end)?.action, undefined)
  assert.equal(stayProgress('IN_USE', { ...stay, occupancyStatus: 'IN_USE' }, end)?.late, true)
  assert.equal(stayProgress('CANCELLED', { ...stay, occupancyStatus: 'RELEASED' }, end), undefined)
  assert.equal(stayProgress('FULFILLED', stay, end)?.label, '已退房')
  assert.equal(stayProgress('CONFIRMED', { ...stay, stayMode: 'DAY_PASS' }, start)?.verb, '入场')
})
