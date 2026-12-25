import { apiRequest } from './client'
import { matchOffer, type Offer, type WinterItem, type WinterKind } from '../app/winter'
import type { EquipmentModelResponse, LiftSlotResponse, PageResponse, SkiSessionResponse } from '../types/api'

export function availableSessions(kind: 'ski' | 'lift', campgroundId: string, from: string, to: string, page: number) {
  return apiRequest<PageResponse<SkiSessionResponse | LiftSlotResponse>>({
    url: kind === 'ski' ? '/ski/sessions' : '/lifts/slots', params: { campgroundId, from, to, page, size: 12 },
  })
}

export async function offers(kind: WinterKind, campgroundId: string, from: string, to: string, page = 0) {
  const params = { campgroundId, from, to }
  if (kind === 'equipment') {
    const models = await apiRequest<EquipmentModelResponse[]>({ url: '/equipment/models', params })
    const rows: Offer[] = models.filter(m => m.status === 'ACTIVE' && m.campgroundId === campgroundId).map(m => ({
      kind, campgroundId, id: m.id, name: m.name, category: m.trackingMode === 'ASSET' ? '单件装备' : '批量装备',
      startAt: from, endAt: to, price: m.rentalPrice, deposit: m.depositAmount, available: m.availableQuantity,
    }))
    return { rows, pages: 1 }
  }
  const result = await availableSessions(kind, campgroundId, from, to, page)
  const rows: Offer[] = result.content.map(s => ({
    kind, campgroundId, id: s.id, name: 'liftName' in s ? s.liftName : s.productName,
    category: 'liftName' in s ? '缆车' : s.productKind === 'SKI_LESSON' ? '滑雪课程' : '滑雪票',
    startAt: s.startAt, endAt: s.endAt, price: s.basePrice, deposit: '0.00', available: s.remainingCapacity,
  }))
  return { rows, pages: result.totalPages }
}

export async function refreshItem(item: WinterItem) {
  for (let page = 0; ; page++) {
    const result = await offers(item.kind, item.campgroundId, item.startAt, item.endAt, page)
    const current = matchOffer(item, result.rows, Date.now())
    if (current || page + 1 >= result.pages) return current
  }
}
