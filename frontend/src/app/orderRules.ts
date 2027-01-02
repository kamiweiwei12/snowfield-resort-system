import type { OrderItemResponse, OrderResponse, OrderStatus, OrderSummaryResponse } from '../types/api'

export type OrderStatusFilter = 'ALL' | OrderStatus

// 与创建订单 ContactRequest.phone 的格式一致。
export const contactPhonePattern = /^\+?(?:[0-9][ -]?){6,14}[0-9]$/

export function validOrderId(value: string) {
  return /^[1-9]\d{0,18}$/.test(value) && BigInt(value) <= 9223372036854775807n
}

export function equipmentFacts(equipment: NonNullable<OrderItemResponse['equipment']>) {
  const statuses = { RESERVED: '已预订', PICKED_UP: '已取件', RETURNED: '已归还', CANCELLED: '已取消', OVERDUE: '已逾期' }
  const lines = [
    `${equipment.modelName}（${equipment.modelCode}） · ${statuses[equipment.rentalStatus]}`,
    `数量 ${equipment.quantity} · 每件押金 ¥${equipment.depositAmount}`,
  ]
  if (equipment.trackingMode === 'ASSET' && equipment.assetCodes.length) {
    lines.push(`资产编号 ${equipment.assetCodes.join('、')}`)
  }
  if (equipment.pickedUpAt) lines.push(`取件 ${formatOrderDate(equipment.pickedUpAt)}`)
  if (equipment.overdueAt) lines.push(`逾期 ${formatOrderDate(equipment.overdueAt)}`)
  if (equipment.returnedAt) lines.push(`归还 ${formatOrderDate(equipment.returnedAt)}`)
  return lines
}

export function filterOrders(orders: OrderSummaryResponse[], query: string, status: OrderStatusFilter) {
  const keyword = query.trim().toLocaleLowerCase()
  return orders.filter((order) => {
    const matchesStatus = status === 'ALL' || order.status === status
    const matchesQuery = !keyword || order.orderNo.toLocaleLowerCase().includes(keyword)
    return matchesStatus && matchesQuery
  })
}

export function cancellationAvailability(order: OrderResponse) {
  if (order.status !== 'PENDING_PAYMENT' && order.status !== 'CONFIRMED') {
    return { allowed: false, reason: '当前订单状态不允许取消。' }
  }
  if (order.items.some((item) => item.status === 'IN_USE' || item.status === 'FULFILLED')) {
    return { allowed: false, reason: '订单已有项目开始或完成履约，不能整单取消。' }
  }
  return { allowed: true, reason: '' }
}

export function priceExplanationLines(item: Pick<OrderItemResponse, 'priceExplanation'>) {
  if (!item.priceExplanation || typeof item.priceExplanation !== 'object') return []
  const explanation = (item.priceExplanation as { explanation?: unknown }).explanation
  return Array.isArray(explanation) ? explanation.filter((line): line is string => typeof line === 'string') : []
}

export function formatOrderDate(value: string) {
  return new Intl.DateTimeFormat('zh-CN', {
    timeZone: 'Asia/Shanghai', year: 'numeric', month: '2-digit', day: '2-digit',
    hour: '2-digit', minute: '2-digit', hour12: false,
  }).format(new Date(value))
}

export function stayProgress(status: OrderItemResponse['status'], stay: NonNullable<OrderItemResponse['lodging']>, now: number) {
  const day = stay.stayMode === 'DAY_PASS'
  const enter = day ? '入场' : '入住'
  const leave = day ? '离场' : '退房'
  if (status === 'CONFIRMED' && stay.occupancyStatus === 'CONFIRMED') {
    if (now >= Date.parse(stay.endAt)) return { label: '已过预订时段' }
    return { label: '待' + enter, action: 'check-in' as const, verb: enter, early: now < Date.parse(stay.startAt) }
  }
  if (status === 'IN_USE' && stay.occupancyStatus === 'IN_USE') {
    return { label: day ? '在场中' : '入住中', action: 'check-out' as const, verb: leave, late: now >= Date.parse(stay.endAt) }
  }
  return status === 'FULFILLED' ? { label: '已' + leave } : undefined
}
