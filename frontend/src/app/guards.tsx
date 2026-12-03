import { useSyncExternalStore } from 'react'
import { Navigate, Outlet, useLocation } from 'react-router-dom'
import { authStore } from '../state/authStore'
import { resolveAccess, type AccessRequirement } from './access'

function AccessGuard({ requirement }: { requirement: AccessRequirement }) {
  const auth = useSyncExternalStore(authStore.subscribe, authStore.getSnapshot, authStore.getSnapshot)
  const location = useLocation()
  const result = resolveAccess(auth, requirement)
  const returnTo = `${location.pathname}${location.search}`

  if (result === 'login') {
    const loginPath = requirement === 'admin' ? '/admin/login' : '/login'
    return <Navigate replace to={`${loginPath}?returnTo=${encodeURIComponent(returnTo)}`} />
  }

  if (result === 'forbidden') return <Navigate replace to="/admin/forbidden" />
  return <Outlet />
}

export function RequireAuth() {
  return <AccessGuard requirement="customer" />
}

export function RequireAdmin() {
  return <AccessGuard requirement="admin" />
}
