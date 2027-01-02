import type { CalendarInterval } from '../types/api'

export function monthDays(month: string) {
  const [year, number] = month.split('-').map(Number)
  const count = new Date(Date.UTC(year, number, 0)).getUTCDate()
  return Array.from({ length: count }, (_, index) => month + '-' + String(index + 1).padStart(2, '0'))
}

export function midnight(date: string) {
  return Date.parse(date + 'T00:00:00+08:00')
}

export function onDay(date: string, interval: CalendarInterval) {
  const start = midnight(date)
  return (!interval.startAt || Date.parse(interval.startAt) < start + 86400000)
    && (!interval.endAt || Date.parse(interval.endAt) > start)
}
