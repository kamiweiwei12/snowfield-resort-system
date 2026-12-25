import { apiRequest } from './client'
import type { VerificationRequest, VerificationResponse } from '../types/api'

export function verify(data: VerificationRequest, key: string) {
  return apiRequest<VerificationResponse>({ method: 'POST', url: '/verifications', data, headers: { 'Idempotency-Key': key } })
}
