import type { UserResponse } from '../types/api'

export type AccessRequirement = 'customer' | 'admin'
export type AccessResult = 'allow' | 'login' | 'forbidden'

export interface AccessSnapshot {
  user: UserResponse | null
}

export function resolveAccess(snapshot: AccessSnapshot, requirement: AccessRequirement): AccessResult {
  if (!snapshot.user) return 'login'
  if (requirement === 'admin' && !snapshot.user.roles.includes('ADMIN')) return 'forbidden'
  return 'allow'
}
