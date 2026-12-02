import type { PaymentOutcome } from '../types/api'

export interface PaymentAttempt {
  outcome: PaymentOutcome
  idempotencyKey: string
}

export function paymentAttemptFor(
  current: PaymentAttempt | null,
  outcome: PaymentOutcome,
  createKey: () => string,
): PaymentAttempt {
  return current?.outcome === outcome ? current : { outcome, idempotencyKey: createKey() }
}

export function retainPaymentAttempt(errorCode: string) {
  return errorCode === 'NETWORK_ERROR'
}

export function remainingSeconds(expiresAt: string | undefined, now = Date.now()) {
  if (!expiresAt) return 0
  const remaining = Date.parse(expiresAt) - now
  return Number.isFinite(remaining) ? Math.max(0, Math.ceil(remaining / 1000)) : 0
}

export function formatCountdown(seconds: number) {
  const minutes = Math.floor(seconds / 60).toString().padStart(2, '0')
  const rest = Math.floor(seconds % 60).toString().padStart(2, '0')
  return `${minutes}:${rest}`
}
