import { apiRequest } from './client'
import type { StayFilter, StayAction, StayResult, AdminPackage, PackageUpdate, AdminUnit, CalendarInterval, OrderStatus, OrderSummaryResponse, PageResponse, PriceRule, PriceRuleInput, ResourceTypeResponse } from '../types/api'

export function searchOrders(page: number, orderNo?: string, status?: OrderStatus, stayFilter?: StayFilter) {
  return apiRequest<PageResponse<OrderSummaryResponse>>({ url: '/admin/orders', params: { page, orderNo, status, stayFilter } })
}

export function listUnits(campgroundId: string, page: number) {
  return apiRequest<PageResponse<AdminUnit>>({ url: '/admin/resources', params: { campgroundId, page } })
}

export function changeUnitStatus(id: string, status: Exclude<AdminUnit['status'], 'RETIRED'>) {
  return apiRequest<{ status: AdminUnit['status'] }>({ method: 'PATCH', url: `/admin/resources/${id}/status`, data: { status } })
}

export function loadCalendar(id: string, startAt: string, endAt: string) {
  return apiRequest<CalendarInterval[]>({ url: `/admin/resources/${id}/calendar`, params: { startAt, endAt } })
}

export function resourceTypes(campgroundId: string) {
  return apiRequest<ResourceTypeResponse[]>({ url: '/resource-types', params: { campgroundId } })
}

export function listPrices(campgroundId: string, page: number) {
  return apiRequest<PageResponse<PriceRule>>({ url: '/admin/price-rules', params: { campgroundId, page } })
}

export function savePrice(data: PriceRuleInput, id?: string) {
  return apiRequest<{ id: string }>({ method: id ? 'PUT' : 'POST', url: id ? `/admin/price-rules/${id}` : '/admin/price-rules', data })
}

export function listPackages(campgroundId: string, page: number) {
  return apiRequest<PageResponse<AdminPackage>>({ url: '/admin/packages', params: { campgroundId, page } })
}

export function updatePackage(id: string, data: PackageUpdate) {
  return apiRequest<{ id: string }>({ method: 'PUT', url: `/admin/packages/${id}`, data })
}

export function handleStay(itemId: string, action: StayAction) {
  return apiRequest<StayResult>({ method: 'POST', url: `/admin/lodging/items/${itemId}/${action}` })
}
