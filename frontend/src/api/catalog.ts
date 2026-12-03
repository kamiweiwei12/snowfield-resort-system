import { apiRequest } from './client'
import type { CampgroundResponse, PageResponse, ResourceAvailabilityQuery, ResourceResponse } from '../types/api'

export function getCampgrounds() {
  return apiRequest<CampgroundResponse[]>({ method: 'GET', url: '/campgrounds' })
}

export function getAvailableResources(query: ResourceAvailabilityQuery) {
  return apiRequest<PageResponse<ResourceResponse>>({ method: 'GET', url: '/availability/resources', params: query })
}

export function getResource(resourceUnitId: string) {
  return apiRequest<ResourceResponse>({ method: 'GET', url: `/resources/${resourceUnitId}` })
}
