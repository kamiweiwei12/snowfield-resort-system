import type { LodgingSelection, ResourceKind, StayMode } from '../types/api'

export interface StaySearchValues {
  campgroundId?: string
  arrivalDate: string
  departureDate: string
  stayMode: StayMode
  guestCount: number
  resourceKind?: ResourceKind
}

function shanghaiDate(now: Date) {
  return new Date(now.getTime() + 8 * 60 * 60 * 1000).toISOString().slice(0, 10)
}

export function addDays(date: string, days: number) {
  const parsed = new Date(`${date}T00:00:00Z`)
  parsed.setUTCDate(parsed.getUTCDate() + days)
  return parsed.toISOString().slice(0, 10)
}

export function shiftStay(search: StaySearchValues, days: number): StaySearchValues {
  return normalizeStaySearch({
    ...search,
    arrivalDate: addDays(search.arrivalDate, days),
    departureDate: addDays(search.departureDate, days),
  })
}

export function defaultStaySearch(now = new Date()): StaySearchValues {
  const arrivalDate = addDays(shanghaiDate(now), 1)
  return { arrivalDate, departureDate: addDays(arrivalDate, 1), stayMode: 'OVERNIGHT', guestCount: 2 }
}

export function normalizeStaySearch(values: StaySearchValues): StaySearchValues {
  return values.stayMode === 'DAY_PASS' ? { ...values, departureDate: values.arrivalDate } : values
}

export function buildLodgingSelection(resourceUnitId: string, values: StaySearchValues): LodgingSelection {
  if (!/^\d{4}-\d{2}-\d{2}$/.test(values.arrivalDate) || !/^\d{4}-\d{2}-\d{2}$/.test(values.departureDate)) {
    throw new Error('请选择有效日期')
  }
  if (!Number.isInteger(values.guestCount) || values.guestCount < 1) throw new Error('人数必须为正整数')

  if (values.stayMode === 'DAY_PASS') {
    return {
      resourceUnitId,
      stayMode: values.stayMode,
      startAt: `${values.arrivalDate}T09:00:00+08:00`,
      endAt: `${values.arrivalDate}T18:00:00+08:00`,
      guestCount: values.guestCount,
    }
  }

  if (values.departureDate <= values.arrivalDate) throw new Error('离店日期必须晚于到店日期')
  return {
    resourceUnitId,
    stayMode: values.stayMode,
    startAt: `${values.arrivalDate}T15:00:00+08:00`,
    endAt: `${values.departureDate}T11:00:00+08:00`,
    guestCount: values.guestCount,
  }
}

export function staySearchFromParams(params: URLSearchParams, now = new Date()): StaySearchValues {
  const defaults = defaultStaySearch(now)
  const stayMode = params.get('stayMode') === 'DAY_PASS' ? 'DAY_PASS' : 'OVERNIGHT'
  const guestCount = Number(params.get('guestCount'))
  const resourceKind = params.get('resourceKind') as ResourceKind | null
  const campgroundId = params.get('campgroundId')
  return {
    arrivalDate: params.get('arrivalDate') ?? defaults.arrivalDate,
    departureDate: params.get('departureDate') ?? defaults.departureDate,
    stayMode,
    guestCount: Number.isInteger(guestCount) && guestCount > 0 ? guestCount : defaults.guestCount,
    ...(campgroundId ? { campgroundId } : {}),
    ...(resourceKind ? { resourceKind } : {}),
  }
}

export function staySearchParams(values: StaySearchValues) {
  const params = new URLSearchParams({
    arrivalDate: values.arrivalDate,
    departureDate: values.departureDate,
    stayMode: values.stayMode,
    guestCount: String(values.guestCount),
  })
  if (values.campgroundId) params.set('campgroundId', values.campgroundId)
  if (values.resourceKind) params.set('resourceKind', values.resourceKind)
  return params
}

export function lodgingPhoto(kind: ResourceKind) {
  switch (kind) {
    case 'CABIN': return '/alpine/lake.jpg'
    case 'HOMESTAY_ROOM': return '/alpine/lodge.jpg'
    case 'GRASS_SITE': return '/alpine/camp.jpg'
    case 'PLATFORM_SITE': return '/alpine/forest.jpg'
    case 'RV_SITE': return '/alpine/valley.jpg'
  }
}

export function stayDetailParams(search: StaySearchValues, campgroundId: string, page: number) {
  const params = staySearchParams({ ...search, campgroundId })
  if (page > 0) params.set('page', String(page))
  return params
}

export function calendarNight(resourceId: string, search: StaySearchValues, arrivalDate: string) {
  return buildLodgingSelection(resourceId, {
    ...search, stayMode: 'OVERNIGHT', arrivalDate, departureDate: addDays(arrivalDate, 1),
  })
}
