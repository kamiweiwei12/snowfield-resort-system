import assert from 'node:assert/strict'
import test from 'node:test'
import { formatCountdown, paymentAttemptFor, remainingSeconds, retainPaymentAttempt } from './paymentRules.ts'

test('payment retries reuse the key only for the same outcome', () => {
  const first = paymentAttemptFor(null, 'SUCCESS', () => 'key-1')
  assert.equal(paymentAttemptFor(first, 'SUCCESS', () => 'key-2'), first)
  assert.deepEqual(paymentAttemptFor(first, 'FAILURE', () => 'key-2'), {
    outcome: 'FAILURE', idempotencyKey: 'key-2',
  })
})

test('only an uncertain network result retains the payment attempt', () => {
  assert.equal(retainPaymentAttempt('NETWORK_ERROR'), true)
  assert.equal(retainPaymentAttempt('INVALID_STATE_TRANSITION'), false)
  assert.equal(retainPaymentAttempt('IDEMPOTENCY_CONFLICT'), false)
})

test('countdown never becomes negative', () => {
  assert.equal(remainingSeconds('2026-12-02T12:15:00+08:00', Date.parse('2026-12-02T12:14:01+08:00')), 59)
  assert.equal(remainingSeconds('2026-12-02T12:15:00+08:00', Date.parse('2026-12-02T12:16:00+08:00')), 0)
  assert.equal(formatCountdown(125), '02:05')
})

test('the last partial second remains visible until the exact payment deadline', () => {
  const deadline = '2027-12-20T14:00:00+08:00'
  const end = Date.parse(deadline)
  assert.equal(formatCountdown(remainingSeconds(deadline, end - 1)), '00:01')
  assert.equal(remainingSeconds(deadline, end), 0)
  assert.equal(remainingSeconds(undefined, end), 0)
  assert.equal(remainingSeconds('invalid', end), 0)
})
