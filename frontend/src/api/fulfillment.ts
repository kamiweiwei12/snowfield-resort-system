import { apiRequest } from './client'
import type { DamageRequest, DeskAsset, DeskRental, DeskRepair, MaintenanceRequest, PageResponse, VerificationRequest, VerificationResponse } from '../types/api'

export function verify(data: VerificationRequest, key: string) {
  return apiRequest<VerificationResponse>({ method: 'POST', url: '/verifications', data, headers: { 'Idempotency-Key': key } })
}

const root = '/admin/equipment/'
export function rentals(page: number, orderNo?: string) {
  return apiRequest<PageResponse<DeskRental>>({ url: root + 'rentals', params: { page, orderNo } })
}
export function assets(page: number, assetCode?: string) {
  return apiRequest<PageResponse<DeskAsset>>({ url: root + 'assets', params: { page, assetCode } })
}
export function repairs(page: number, assetCode?: string) {
  return apiRequest<PageResponse<DeskRepair>>({ url: root + 'maintenance', params: { page, assetCode } })
}

export type Action =
  | { type: 'pickup' | 'return' | 'damage'; row: DeskRental }
  | { type: 'maintenance'; row: DeskAsset }
  | { type: 'complete'; row: DeskRepair }

export function perform(action: Action, details?: DamageRequest | MaintenanceRequest) {
  const id = action.row.id
  const path = action.type === 'complete' ? 'maintenance/' + id + '/complete'
    : action.type === 'maintenance' ? 'assets/' + id + '/maintenance'
      : 'rentals/' + id + (action.type === 'pickup' ? '/pickup' : '/return')
  const data = action.type === 'damage' ? { damage: details } : details ?? {}
  return apiRequest<unknown>({ method: 'POST', url: root + path, data, headers: { 'Idempotency-Key': crypto.randomUUID() } })
}
