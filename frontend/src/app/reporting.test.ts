import assert from 'node:assert/strict'
import test from 'node:test'
import { rate, summarize } from './reporting.ts'

test('weighted ratios and exact cents across unequal days', () => {
  const day = { date: '2026-12-24', revenue: '0.10', orders: 1, bookedNights: 1, availableNights: 1,
    skiUsed: 1, skiBooked: 2, liftBooked: 0, liftUsed: 0, rentalSeconds: 60, capacitySeconds: 120 }
  const totals = summarize([day, { ...day, date: '2026-12-25', revenue: '0.20', availableNights: 9, capacitySeconds: 480 }])
  assert.deepEqual(totals, { revenue: '0.30', orders: 2, nights: '20.0%', equipment: '20.0%', ski: [4, 2], lift: [0, 0] })
  assert.equal(rate(0, 0), '—')
  assert.equal(rate(0, 8), '0.0%')
})
