import type { ReactNode } from 'react'
import { EmptyState } from './EmptyState'
import { ErrorAlert } from './ErrorAlert'
import { PageSkeleton } from './PageSkeleton'
import { resolveAsyncViewState } from './asyncState'

interface AsyncStatePanelProps {
  loading: boolean
  error: unknown
  itemCount: number
  children: ReactNode
  emptyTitle?: string
  emptyDescription?: string
  onRetry?: () => void
}

export function AsyncStatePanel(props: AsyncStatePanelProps) {
  const state = resolveAsyncViewState(props)
  if (state === 'loading') return <PageSkeleton />
  if (state === 'error') return <ErrorAlert error={props.error} onRetry={props.onRetry} />
  if (state === 'empty') return <EmptyState title={props.emptyTitle} description={props.emptyDescription} />
  return props.children
}
