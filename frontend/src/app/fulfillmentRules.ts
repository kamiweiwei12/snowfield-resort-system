import type { DeskRental } from '../types/api'

export function pickupBlock(row: DeskRental, now: number) {
  if (row.status !== 'RESERVED') return '当前状态不可取件'
  if (row.orderStatus !== 'CONFIRMED' && row.orderStatus !== 'IN_USE') return '订单当前不可取件'
  if (row.itemStatus !== 'CONFIRMED') return '装备明细尚未确认'
  if (now >= Date.parse(row.endAt)) return '租期已结束，无法取件'
  if (Date.parse(row.startAt) > now) return '未到取件时间'
  return ''
}

export function returnActions(row: DeskRental): ('return' | 'damage')[] {
  if (row.status !== 'PICKED_UP' && row.status !== 'OVERDUE') return []
  return row.trackingMode === 'ASSET' ? ['return', 'damage'] : ['return']
}

export function repairWindow(start: string, end: string) {
  const startAt = start + ':00+08:00'
  const endAt = end + ':00+08:00'
  return Date.parse(startAt) < Date.parse(endAt) ? { startAt, endAt } : null
}
