import assert from 'node:assert/strict'
import test from 'node:test'
import type { UserResponse } from '../types/api.ts'
import { resolveAccess } from './access.ts'

const customer: UserResponse = {
  id: '1',
  email: 'customer@example.com',
  displayName: 'Customer',
  roles: ['CUSTOMER'],
  createdAt: '2026-12-02T00:00:00+08:00',
}

const admin: UserResponse = { ...customer, id: '2', roles: ['ADMIN'] }

test('anonymous visitors are redirected to login', () => {
  assert.equal(resolveAccess({ user: null }, 'customer'), 'login')
  assert.equal(resolveAccess({ user: null }, 'admin'), 'login')
})

test('customers can open protected customer routes but not admin routes', () => {
  assert.equal(resolveAccess({ user: customer }, 'customer'), 'allow')
  assert.equal(resolveAccess({ user: customer }, 'admin'), 'forbidden')
})

test('admins can open both customer and admin protected routes', () => {
  assert.equal(resolveAccess({ user: admin }, 'customer'), 'allow')
  assert.equal(resolveAccess({ user: admin }, 'admin'), 'allow')
})
