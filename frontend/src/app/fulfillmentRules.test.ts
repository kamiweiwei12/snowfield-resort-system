import { test } from 'node:test'
import assert from 'node:assert/strict'
import type { DeskRental } from '../types/api.ts'
import { pickupBlock, repairWindow, returnActions } from './fulfillmentRules.ts'

const rental: DeskRental = {
  id: '1', orderId: '2', orderNo: 'SO3', modelName: '雪板', trackingMode: 'ASSET', quantity: 1,
  status: 'RESERVED', orderStatus: 'CONFIRMED', itemStatus: 'CONFIRMED',
  startAt: '2027-01-01T08:00:00+08:00', endAt: '2027-01-01T10:00:00+08:00',
}

test('pickup checks payment, item confirmation and time boundary', () => {
  const start = Date.parse(rental.startAt)
  assert.ok(pickupBlock(rental, start - 1))
  assert.ok(pickupBlock({ ...rental, orderStatus: 'PENDING_PAYMENT' }, start))
  assert.ok(pickupBlock({ ...rental, itemStatus: 'CANCELLED' }, start))
  assert.equal(pickupBlock(rental, start), '')
})

test('pickup closes exactly at the end, but overdue equipment can still come back', () => {
  const end = Date.parse(rental.endAt)
  assert.equal(pickupBlock(rental, end - 1), '')
  assert.equal(pickupBlock(rental, end), '租期已结束，无法取件')
  assert.ok(pickupBlock({ ...rental, orderStatus: 'IN_USE' }, end + 1))
  assert.deepEqual(returnActions({ ...rental, status: 'OVERDUE' }), ['return', 'damage'])
})

test('a used ticket leaves only confirmed, due rentals eligible for pickup', () => {
  const mixed: DeskRental = { ...rental, orderStatus: 'IN_USE' }
  const start = Date.parse(mixed.startAt)
  assert.equal(pickupBlock(mixed, start), '')
  assert.ok(pickupBlock(mixed, start - 1))
  assert.ok(pickupBlock({ ...mixed, itemStatus: 'IN_USE' }, start))
  assert.ok(pickupBlock({ ...mixed, status: 'PICKED_UP' }, start))
  assert.ok(pickupBlock({ ...mixed, orderStatus: 'COMPLETED' }, start))
  assert.ok(pickupBlock({ ...mixed, orderStatus: 'CANCELLED' }, start))
})

test('damage is only available on outstanding asset rentals', () => {
  assert.deepEqual(returnActions(rental), [])
  assert.deepEqual(returnActions({ ...rental, status: 'RETURNED' }), [])
  assert.deepEqual(returnActions({ ...rental, status: 'OVERDUE' }), ['return', 'damage'])
  assert.deepEqual(returnActions({ ...rental, trackingMode: 'BULK', status: 'PICKED_UP' }), ['return'])
})

test('maintenance requires a forward interval in Beijing time', () => {
  const start = '2027-01-01T08:00'
  const end = '2027-01-01T10:00'
  assert.equal(repairWindow(start, start), null)
  assert.equal(repairWindow(end, start), null)
  assert.deepEqual(repairWindow(start, end), { startAt: rental.startAt, endAt: rental.endAt })
})
