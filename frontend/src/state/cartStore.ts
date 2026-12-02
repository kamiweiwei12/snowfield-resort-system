import type { QuoteItemResponse, ResourceResponse } from '../types/api'

const STORAGE_KEY = 'snowfield.cart'

export interface LodgingCartItem {
  resource: ResourceResponse
  quote: QuoteItemResponse
}

export interface CartState {
  lodgingItems: LodgingCartItem[]
}

const emptyState: CartState = { lodgingItems: [] }
let state = readStoredState()
const listeners = new Set<() => void>()

function readStoredState(): CartState {
  if (typeof window === 'undefined') return emptyState
  try {
    const stored = JSON.parse(window.localStorage.getItem(STORAGE_KEY) ?? '') as CartState
    return Array.isArray(stored.lodgingItems) ? stored : emptyState
  } catch {
    return emptyState
  }
}

function publish(nextState: CartState) {
  state = nextState
  window.localStorage.setItem(STORAGE_KEY, JSON.stringify(nextState))
  listeners.forEach((listener) => listener())
}

export const cartStore = {
  getSnapshot: () => state,
  subscribe: (listener: () => void) => {
    listeners.add(listener)
    return () => listeners.delete(listener)
  },
  addLodging: (item: LodgingCartItem) => {
    const remaining = state.lodgingItems.filter(({ resource }) => resource.id !== item.resource.id)
    publish({ lodgingItems: [...remaining, item] })
  },
  removeLodging: (resourceUnitId: string) => {
    publish({ lodgingItems: state.lodgingItems.filter(({ resource }) => resource.id !== resourceUnitId) })
  },
  clear: () => publish(emptyState),
}

if (typeof window !== 'undefined') {
  window.addEventListener('storage', (event) => {
    if (event.key === STORAGE_KEY) {
      state = readStoredState()
      listeners.forEach((listener) => listener())
    }
  })
}
