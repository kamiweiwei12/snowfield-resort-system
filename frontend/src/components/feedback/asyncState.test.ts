import assert from 'node:assert/strict'
import test from 'node:test'
import { resolveAsyncViewState } from './asyncState.ts'

test('loading has priority over other states', () => {
  assert.equal(resolveAsyncViewState({ loading: true, error: new Error('ignored'), itemCount: 0 }), 'loading')
})

test('error is returned after loading completes', () => {
  assert.equal(resolveAsyncViewState({ loading: false, error: new Error('failed'), itemCount: 0 }), 'error')
})

test('empty is returned when a successful response has no items', () => {
  assert.equal(resolveAsyncViewState({ loading: false, error: null, itemCount: 0 }), 'empty')
})

test('success is returned when data is available', () => {
  assert.equal(resolveAsyncViewState({ loading: false, error: null, itemCount: 1 }), 'success')
})
