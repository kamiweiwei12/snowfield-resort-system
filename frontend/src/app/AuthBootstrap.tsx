import { useEffect, useState, type ReactNode } from 'react'
import { getCurrentUser } from '../api/auth'
import { authStore } from '../state/authStore'

let bootstrapRequest: Promise<void> | null = null

function verifyStoredSession() {
  if (!authStore.getAccessToken()) return Promise.resolve()
  return getCurrentUser()
    .then((user) => authStore.updateUser(user))
    .catch(() => undefined)
}

export function AuthBootstrap({ children }: { children: ReactNode }) {
  const [ready, setReady] = useState(false)

  useEffect(() => {
    bootstrapRequest ??= verifyStoredSession()
    void bootstrapRequest.finally(() => setReady(true))
  }, [])

  if (!ready) return <div className="route-loading" role="status">正在恢复登录状态…</div>
  return children
}
