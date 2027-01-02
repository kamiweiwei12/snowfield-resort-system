import { useEffect, useState } from 'react'
import { ErrorAlert } from '../components/feedback/ErrorAlert'
import { PageSkeleton } from '../components/feedback/PageSkeleton'

// The caller memoizes the request. Never show stale rows after changing filters or campground.
export function useAdminData<T>(request: () => Promise<T>) {
  const [revision, setRevision] = useState(0)
  const [result, setResult] = useState<{ request: typeof request; revision: number; data?: T; error?: unknown }>()
  useEffect(() => {
    let active = true
    request().then(data => {
      if (active) setResult({ request, revision, data })
    }, error => {
      if (active) setResult({ request, revision, error })
    })
    return () => { active = false }
  }, [request, revision])
  const current = result?.request === request && result.revision === revision ? result : undefined
  const reload = () => setRevision(value => value + 1)
  const feedback = !current ? <PageSkeleton /> : current.error ? <ErrorAlert error={current.error} onRetry={reload} /> : null
  return { data: current?.data, feedback, reload }
}
