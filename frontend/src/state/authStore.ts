import type { AuthResponse, UserResponse } from '../types/api'

const STORAGE_KEY = 'snowfield.auth'
export const AUTH_EXPIRED_EVENT = 'snowfield:auth-expired'

export interface AuthState {
  accessToken: string | null
  expiresAt: string | null
  user: UserResponse | null
}

const emptyState: AuthState = { accessToken: null, expiresAt: null, user: null }
let state = readStoredState()
const listeners = new Set<() => void>()

function isExpired(expiresAt: string | null) {
  return expiresAt ? Date.parse(expiresAt) <= Date.now() : true
}

function readStoredState(): AuthState {
  if (typeof window === 'undefined') return emptyState

  try {
    const raw = window.localStorage.getItem(STORAGE_KEY)
    if (!raw) return emptyState
    const stored = JSON.parse(raw) as AuthState
    if (!stored.accessToken || !stored.user || isExpired(stored.expiresAt)) {
      window.localStorage.removeItem(STORAGE_KEY)
      return emptyState
    }
    return stored
  } catch {
    window.localStorage.removeItem(STORAGE_KEY)
    return emptyState
  }
}

function publish(nextState: AuthState) {
  state = nextState
  listeners.forEach((listener) => listener())
}

export const authStore = {
  getSnapshot: () => state,
  subscribe: (listener: () => void) => {
    listeners.add(listener)
    return () => listeners.delete(listener)
  },
  login: (auth: AuthResponse) => {
    const nextState = { accessToken: auth.accessToken, expiresAt: auth.expiresAt, user: auth.user }
    window.localStorage.setItem(STORAGE_KEY, JSON.stringify(nextState))
    publish(nextState)
  },
  updateUser: (user: UserResponse) => {
    if (!state.accessToken || !state.expiresAt) return
    const nextState = { ...state, user }
    window.localStorage.setItem(STORAGE_KEY, JSON.stringify(nextState))
    publish(nextState)
  },
  logout: () => {
    window.localStorage.removeItem(STORAGE_KEY)
    publish(emptyState)
  },
  getAccessToken: () => {
    if (!state.accessToken) return null
    if (isExpired(state.expiresAt)) {
      authStore.logout()
      return null
    }
    return state.accessToken
  },
}

if (typeof window !== 'undefined') {
  window.addEventListener('storage', (event) => {
    if (event.key === STORAGE_KEY) publish(readStoredState())
  })
}
