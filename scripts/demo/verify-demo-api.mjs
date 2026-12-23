// verify-demo-api.mjs — 用真实 HTTP 调用验证干净库演示数据与主流程契约
// 用法: node scripts/demo/verify-demo-api.mjs [baseUrl]
//
// 语义来自 frontend/src/app/staySearch.ts::buildLodgingSelection：
//   过夜 OVERNIGHT：startAt=<arrival>T15:00:00+08:00, endAt=<departure>T11:00:00+08:00
//   日间 DAY_PASS ：startAt=<date>T09:00:00+08:00, endAt=<date>T18:00:00+08:00
const base = process.argv[2] ?? 'http://127.0.0.1:18080/api/v1'

async function call(method, path, { body, token, idem } = {}) {
  const headers = { Accept: 'application/json' }
  if (body !== undefined) headers['Content-Type'] = 'application/json'
  if (token) headers.Authorization = `Bearer ${token}`
  if (idem) headers['Idempotency-Key'] = idem
  const res = await fetch(base + path, { method, headers, body: body === undefined ? undefined : JSON.stringify(body) })
  const text = await res.text()
  let json = null
  try { json = text ? JSON.parse(text) : null } catch { /* non-json */ }
  return { status: res.status, json, text }
}

function show(label, r, pick) {
  console.log(`\n[${label}] HTTP ${r.status} success=${r.json?.success}`)
  if (!r.json?.success) { console.log('  error:', JSON.stringify(r.json?.error ?? r.text).slice(0, 300)); return }
  if (pick) console.log('  ', JSON.stringify(pick(r.json.data)).slice(0, 500))
}

const results = {}
const today = new Date()
// 选一个未来日期，避免与既往占用冲突
const arrival = new Date(today.getTime() + 30 * 86400000).toISOString().slice(0, 10)
const departure = new Date(today.getTime() + 32 * 86400000).toISOString().slice(0, 10)
console.log(`窗口: ${arrival} 15:00 → ${departure} 11:00 (OVERNIGHT)`)

// 1) 营地
let r = await call('GET', '/campgrounds')
show('GET /campgrounds', r, (d) => d.map((c) => `${c.id}:${c.name}`))
const campgroundId = r.json?.data?.[0]?.id
if (!campgroundId) throw new Error('no active campground; run scripts/demo/demo-seed.sql first')
results.campgroundId = campgroundId

// 2) 资源类型
r = await call('GET', `/resource-types?campgroundId=${campgroundId}`)
show('GET /resource-types', r, (d) => d.map((t) => `${t.code}:${t.name}:${t.basePrice}`))
results.typeCount = r.json?.data?.length ?? 0

// 3) 契约偏差探测：缺失 campgroundId 应 400
r = await call('GET', '/resource-types')
results.missingParam = { status: r.status, code: r.json?.error?.code }
console.log(`\n[契约探测] GET /resource-types 无参数 → HTTP ${r.status} code=${r.json?.error?.code}（契约期望 400 VALIDATION_ERROR）`)

// 4) 可用性
const q = new URLSearchParams({
  campgroundId: String(campgroundId), stayMode: 'OVERNIGHT',
  startAt: `${arrival}T15:00:00+08:00`, endAt: `${departure}T11:00:00+08:00`,
  guestCount: '2', page: '0', size: '20',
})
r = await call('GET', `/availability/resources?${q}`)
show('GET /availability/resources', r, (d) => ({ total: d?.totalElements, sample: d?.content?.slice(0, 3).map((x) => `${x.id}:${x.name}:${x.basePrice}`) }))
const units = r.json?.data?.content ?? []
results.available = units.length
if (!units.length) { console.log('\n无可用资源，后续流程无法继续'); process.exit(1) }

// 5) 注册 + 登录
const email = `demo-${Date.now()}@example.com`
// 一次性演示账号的公开测试口令：每次运行都新建账号并只存在于本地演示库，不是真实凭据
const password = 'DemoPassw0rd!2027'
r = await call('POST', '/auth/register', { body: { email, password, displayName: '演示顾客' } })
show('POST /auth/register', r, () => ({ ok: true }))
r = await call('POST', '/auth/login', { body: { email, password } })
show('POST /auth/login', r, (d) => ({ hasToken: Boolean(d?.accessToken) }))
const token = r.json?.data?.accessToken
if (!token) { console.log('登录失败'); process.exit(1) }

// 6) 报价
const unitId = String(units[0].id)
const lodgingSelection = { resourceUnitId: unitId, stayMode: 'OVERNIGHT', startAt: `${arrival}T15:00:00+08:00`, endAt: `${departure}T11:00:00+08:00`, guestCount: 2 }
r = await call('POST', '/quotes', { token, body: { lodgingSelections: [lodgingSelection] } })
show('POST /quotes', r, (d) => ({ total: d?.totalAmount, sample: d?.lodgingSelections?.[0] ?? d?.lines?.[0] }))
const quote = r.json?.data
results.quoteTotal = quote?.totalAmount
if (!results.quoteTotal) { console.log('\n报价失败，无法继续创建订单'); process.exit(1) }

// 7) 创建订单（幂等键）
const idem = `demo-${Date.now()}`
const orderBody = {
  expectedTotal: results.quoteTotal,
  contact: { name: '演示顾客', phone: '13800000000' },
  lodgingSelections: [lodgingSelection],
}
r = await call('POST', '/orders', { token, idem, body: orderBody })
show('POST /orders', r, (d) => ({ orderId: d?.id ?? d?.orderId, orderNo: d?.orderNo, status: d?.status, total: d?.totalAmount }))
const orderId = r.json?.data?.id ?? r.json?.data?.orderId
results.orderId = orderId

// 7b) 同键重放必须幂等
if (orderId) {
  const r2 = await call('POST', '/orders', { token, idem, body: orderBody })
  const replayId = r2.json?.data?.id ?? r2.json?.data?.orderId
  results.idempotentReplay = String(replayId) === String(orderId)
  console.log(`\n[幂等重放] HTTP ${r2.status} 相同订单=${results.idempotentReplay}`)
}

// 8) 模拟支付
if (orderId) {
  r = await call('POST', `/orders/${orderId}/payments/simulate`, {
    token, idem: `${idem}-pay`, body: { desiredOutcome: 'SUCCESS' },
  })
  show('POST /orders/{id}/payments/simulate', r, (d) => ({ status: d?.status ?? d?.orderStatus, paymentNo: d?.paymentNo, verificationCodes: Array.isArray(d?.verificationCodes) ? d.verificationCodes.length : undefined }))
  results.payStatus = r.status
}

// 9) 订单详情
if (orderId) {
  r = await call('GET', `/orders/${orderId}`, { token })
  show('GET /orders/{id}', r, (d) => ({ status: d?.status, total: d?.totalAmount, items: d?.items?.length }))
  results.orderStatusAfterPay = r.json?.data?.status
}

// 10) 取消（幂等）
if (orderId) {
  r = await call('POST', `/orders/${orderId}/cancel`, { token, idem: `${idem}-cancel`, body: { reason: '演示脚本收尾取消' } })
  show('POST /orders/{id}/cancel', r, (d) => ({ status: d?.status }))
  results.cancelStatus = r.status
}

console.log('\n=== SUMMARY ===')
console.log(JSON.stringify(results, null, 2))
