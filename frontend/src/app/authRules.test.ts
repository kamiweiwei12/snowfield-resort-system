import assert from 'node:assert/strict'
import test from 'node:test'
import { passwordValidationMessage, sanitizeReturnTo, shouldExpireSession } from './authRules.ts'

test('sanitizeReturnTo accepts local application paths', () => {
  assert.equal(sanitizeReturnTo('/me/orders?page=1', '/'), '/me/orders?page=1')
})

test('sanitizeReturnTo rejects external and backslash paths', () => {
  assert.equal(sanitizeReturnTo('//evil.example', '/'), '/')
  assert.equal(sanitizeReturnTo('/\\evil.example', '/'), '/')
  assert.equal(sanitizeReturnTo('https://evil.example', '/'), '/')
})

test('password validation follows character and UTF-8 byte limits', () => {
  assert.equal(passwordValidationMessage('short'), '密码长度须为 8–64 个字符')
  assert.equal(passwordValidationMessage('snowfield-2026'), null)
  assert.equal(passwordValidationMessage('雪'.repeat(25)), '密码的 UTF-8 编码不能超过 72 字节')
})

test('only authenticated protected 401 responses expire the session', () => {
  assert.equal(shouldExpireSession(401, true, '/users/me'), true)
  assert.equal(shouldExpireSession(401, true, '/auth/login'), false)
  assert.equal(shouldExpireSession(401, false, '/users/me'), false)
  assert.equal(shouldExpireSession(403, true, '/users/me'), false)
})
