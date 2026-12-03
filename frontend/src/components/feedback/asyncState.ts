export type AsyncViewState = 'loading' | 'empty' | 'error' | 'success'

export interface AsyncStateInput {
  loading: boolean
  error: unknown
  itemCount: number
}

export function resolveAsyncViewState(input: AsyncStateInput): AsyncViewState {
  if (input.loading) return 'loading'
  if (input.error) return 'error'
  if (input.itemCount === 0) return 'empty'
  return 'success'
}
