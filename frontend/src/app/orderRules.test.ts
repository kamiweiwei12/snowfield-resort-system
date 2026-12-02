import assert from 'node:assert/strict'
import test from 'node:test'
import { cancellationAvailability, filterOrders, priceExplanationLines } from './orderRules.ts'
import type { OrderResponse, OrderSummaryResponse } from '../types/api.ts'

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
