import type { VerificationCodeResponse } from '../types/api'

const codesByOrder = new Map<string, VerificationCodeResponse[]>()

export const verificationCodeStore = {
  save(orderId: string, codes: VerificationCodeResponse[]) {
    if (codes.length) codesByOrder.set(orderId, [...codes])
  },
  get(orderId: string) {
    return codesByOrder.get(orderId) ?? []
  },
}
