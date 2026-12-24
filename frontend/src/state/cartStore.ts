import { itemKey, replaceItem, type WinterItem } from '../app/winter'
import type { QuoteItemResponse, ResourceResponse } from '../types/api'

const STORAGE_KEY = 'snowfield.cart'

export interface LodgingCartItem {
  resource: ResourceResponse
  quote: QuoteItemResponse
}

export interface CartState {
  lodgingItems: LodgingCartItem[]
  winterItems: WinterItem[]
}

const emptyState: CartState = { lodgingItems: [], winterItems: [] }
let state = readStoredState()
const listeners = new Set<() => void>()

function readStoredState(): CartState {
  if (typeof window === 'undefined') return emptyState
  try {
    const stored = JSON.parse(window.localStorage.getItem(STORAGE_KEY) ?? '') as CartState
    return Array.isArray(stored.lodgingItems)
      ? { lodgingItems: stored.lodgingItems, winterItems: Array.isArray(stored.winterItems) ? stored.winterItems : [] }
      : emptyState
  } catch {
    return emptyState
  }
}

function publish(nextState: CartState) {
  state = nextState
  window.localStorage.setItem(STORAGE_KEY, JSON.stringify(nextState))
  listeners.forEach((listener) => listener())
}

export function cartCamp(cart: CartState) {
  return cart.lodgingItems[0]?.resource.campgroundId ?? cart.winterItems[0]?.campgroundId
}

export const cartStore = {
  getSnapshot: () => state,
  subscribe: (listener: () => void) => {
    listeners.add(listener)
    return () => listeners.delete(listener)
  },
  addLodging: (item: LodgingCartItem) => {
    if (cartCamp(state) && cartCamp(state) !== item.resource.campgroundId) return false
    const remaining = state.lodgingItems.filter(({ resource }) => resource.id !== item.resource.id)
    publish({ ...state, lodgingItems: [...remaining, item] })
    return true
  },
  addWinter: (item: WinterItem) => {
    if (cartCamp(state) && cartCamp(state) !== item.campgroundId) return false
    publish({ ...state, winterItems: replaceItem(state.winterItems, item) })
    return true
  },
  removeWinter: (key: string) => {
    publish({ ...state, winterItems: state.winterItems.filter(item => itemKey(item) !== key) })
  },
  removeLodging: (resourceUnitId: string) => {
    publish({ ...state, lodgingItems: state.lodgingItems.filter(({ resource }) => resource.id !== resourceUnitId) })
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
