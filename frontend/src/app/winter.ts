import type { CreateOrderRequest, QuoteResponse } from '../types/api'

export type WinterKind = 'ski' | 'lift' | 'equipment'
export interface Offer {
  kind: WinterKind
  campgroundId: string
  id: string
  name: string
  category: string
  startAt: string
  endAt: string
  available: number
  price: string
  deposit: string
}
export type WinterItem = Offer & { quantity: number }

export function itemKey(item: Offer) {
  return item.kind + ':' + item.id
}

export function replaceItem(items: WinterItem[], item: WinterItem) {
  return [...items.filter(old => itemKey(old) !== itemKey(item)), item]
}

function cents(amount: string) {
  const [integer, fraction = ''] = amount.split('.')
  return BigInt(integer) * 100n + BigInt(fraction.padEnd(2, '0'))
}

export function estimatedTotal(lodging: string, items: WinterItem[]) {
  const total = items.reduce((sum, item) =>
    sum + (cents(item.price) + cents(item.deposit)) * BigInt(item.quantity), cents(lodging))
  return (total / 100n) + '.' + String(total % 100n).padStart(2, '0')
}

export function winterSelections(items: WinterItem[]): Pick<CreateOrderRequest, 'skiSelections' | 'liftSelections' | 'equipmentSelections'> {
  return {
    skiSelections: items.filter(i => i.kind === 'ski').map(i => ({ skiSessionId: i.id, quantity: i.quantity })),
    liftSelections: items.filter(i => i.kind === 'lift').map(i => ({ liftSlotId: i.id, quantity: i.quantity })),
    equipmentSelections: items.filter(i => i.kind === 'equipment').map(i => ({
      equipmentModelId: i.id, startAt: i.startAt, endAt: i.endAt, quantity: i.quantity,
    })),
  }
}

export function matchOffer(item: WinterItem, offers: Offer[], now: number) {
  const offer = offers.find(o => itemKey(o) === itemKey(item) && o.campgroundId === item.campgroundId
    && Date.parse(o.startAt) === Date.parse(item.startAt) && Date.parse(o.endAt) === Date.parse(item.endAt))
  if (!offer || !Number.isSafeInteger(item.quantity) || item.quantity < 1 || item.quantity > offer.available
    || Date.parse(offer.startAt) <= now) return null
  return { ...offer, quantity: item.quantity }
}

export function winterWindow(date: string, rental?: { start: string; until: string; end: string }) {
  const from = date + 'T' + (rental ? rental.start : '00:00') + ':00+08:00'
  const start = Date.parse(from)
  if (!Number.isFinite(start)) return null
  const to = rental ? rental.until + 'T' + rental.end + ':00+08:00' : new Date(start + 86400000).toISOString()
  return Date.parse(to) > start ? { from, to } : null
}

export function offerSubtotal(offer: Offer, quantity: number | null) {
  if (!quantity || !Number.isSafeInteger(quantity) || quantity < 1 || quantity > offer.available) return null
  return estimatedTotal('0.00', [{ ...offer, quantity }])
}

export function originalPriceChanged(item: WinterItem, subtotal: string, saving: string) {
  return cents(estimatedTotal('0.00', [item])) !== cents(subtotal) + cents(saving)
}

export function savingsSummary(quote: QuoteResponse) {
  const saved = [
    ...quote.items.map(item => item.multiDayDiscount),
    ...quote.winterItems.map(item => item.multiDayDiscount),
    ...quote.packages.map(pack => pack.discountAmount),
  ].reduce((sum, amount) => sum + cents(amount), 0n)
  const money = (value: bigint) => (value / 100n) + '.' + String(value % 100n).padStart(2, '0')
  return saved > 0n ? { saved: money(saved), original: money(cents(quote.totalAmount) + saved) } : null
}
