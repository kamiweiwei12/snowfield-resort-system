import type { OrderItemResponse, OrderResponse, OrderStatus, OrderSummaryResponse } from '../types/api'

export type OrderStatusFilter = 'ALL' | OrderStatus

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
