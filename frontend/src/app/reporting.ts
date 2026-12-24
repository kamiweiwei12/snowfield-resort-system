import type { ReportingDay } from '../types/api'

export function rate(used: number, total: number) {
  return total ? (100 * used / total).toFixed(1) + '%' : '—'
}

export function summarize(days: ReportingDay[]) {
  const sum = (key: Exclude<keyof ReportingDay, 'date' | 'revenue'>) =>
    days.reduce((total, day) => total + day[key], 0)
  const cents = days.reduce((total, day) => total + BigInt(day.revenue.replace('.', '')), 0n)
  return {
    revenue: (cents / 100n).toLocaleString('zh-CN') + '.' + String(cents % 100n).padStart(2, '0'),
    orders: sum('orders'),
    nights: rate(sum('bookedNights'), sum('availableNights')),
    equipment: rate(sum('rentalSeconds'), sum('capacitySeconds')),
    ski: [sum('skiBooked'), sum('skiUsed')],
    lift: [sum('liftBooked'), sum('liftUsed')],
  }
}
