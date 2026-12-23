// capture-pages.mjs — 驱动独立 Chrome 抓取课程报告所需关键页面截图
// 用法: node scripts/demo/capture-pages.mjs
// 前置: 后端 :18080（干净库 snowfield_clean_v1v10 + demo-seed），前端 :5173，
//       独立 Chrome 以 --remote-debugging-port=9222 启动。
import puppeteer from '../../.tools/node_modules/puppeteer-core/lib/puppeteer/puppeteer-core.js'
import { mkdirSync } from 'node:fs'

const OUT = 'docs/report/screenshots'
mkdirSync(OUT, { recursive: true })
// 必须与后端 SNOWFIELD_CORS_ALLOWED_ORIGIN=http://localhost:5173 一致，否则浏览器请求被 403 拦截
const BASE = 'http://localhost:5173'
const API = 'http://127.0.0.1:18080/api/v1'

const browser = await puppeteer.connect({ browserURL: 'http://127.0.0.1:9222', defaultViewport: null })
const page = await browser.newPage()
await page.setViewport({ width: 1440, height: 900, deviceScaleFactor: 2 })

const shots = []
const sleep = (ms) => new Promise((r) => setTimeout(r, ms))

async function shot(name, note, opts = {}) {
  await sleep(opts.wait ?? 800)
  await page.screenshot({ path: `${OUT}/${name}.png`, fullPage: Boolean(opts.fullPage) })
  shots.push({ name, note, url: page.url() })
  console.log(`  captured ${name} <- ${page.url()}`)
}
async function goto(path) {
  await page.goto(BASE + path, { waitUntil: 'networkidle2', timeout: 30000 })
}

// ---------- 用真实 API 准备一个已支付订单（页面截图用） ----------
const email = `shot-${Date.now()}@example.com`
// 一次性演示账号的公开测试口令：每次运行都新建账号并只存在于本地演示库，不是真实凭据
const password = 'DemoPassw0rd!2027'
const camp = (await (await fetch(`${API}/campgrounds`)).json()).data[0]
const campId = camp.id
const d = (offset) => { const t = new Date(Date.now() + offset * 86400000); return t.toISOString().slice(0, 10) }
const arrival = d(10), departure = d(12)
const avail = await (await fetch(`${API}/availability/resources?${new URLSearchParams({
  campgroundId: campId, stayMode: 'OVERNIGHT', startAt: `${arrival}T15:00:00+08:00`,
  endAt: `${departure}T11:00:00+08:00`, guestCount: '2', page: '0', size: '20' })}`)).json()
const unit = avail.data.content[0]
console.log(`可用资源 ${avail.data.totalElements} 个，选用 ${unit.id}:${unit.name}`)

await fetch(`${API}/auth/register`, { method: 'POST', headers: { 'Content-Type': 'application/json' },
  body: JSON.stringify({ email, password, displayName: '报告截图用户' }) })
const loginRes = await fetch(`${API}/auth/login`, { method: 'POST', headers: { 'Content-Type': 'application/json' },
  body: JSON.stringify({ email, password }) })
const token = (await loginRes.json()).data.accessToken

const lodging = { resourceUnitId: String(unit.id), stayMode: 'OVERNIGHT',
  startAt: `${arrival}T15:00:00+08:00`, endAt: `${departure}T11:00:00+08:00`, guestCount: 2 }
const quote = (await (await fetch(`${API}/quotes`, { method: 'POST',
  headers: { 'Content-Type': 'application/json', Authorization: `Bearer ${token}` },
  body: JSON.stringify({ lodgingSelections: [lodging] }) })).json()).data
console.log('报价:', quote.totalAmount)

async function createOrder(unitIndex = 0) {
  const u = avail.data.content[unitIndex]
  const sel = { resourceUnitId: String(u.id), stayMode: 'OVERNIGHT',
    startAt: `${arrival}T15:00:00+08:00`, endAt: `${departure}T11:00:00+08:00`, guestCount: 2 }
  const q = (await (await fetch(`${API}/quotes`, { method: 'POST',
    headers: { 'Content-Type': 'application/json', Authorization: `Bearer ${token}` },
    body: JSON.stringify({ lodgingSelections: [sel] }) })).json()).data
  const res = await fetch(`${API}/orders`, { method: 'POST', headers: {
    'Content-Type': 'application/json', Authorization: `Bearer ${token}`, 'Idempotency-Key': `shot-${Date.now()}-${unitIndex}` },
    body: JSON.stringify({ expectedTotal: q.totalAmount, contact: { name: '报告截图用户', phone: '13800000000' },
      lodgingSelections: [sel] }) })
  const j = await res.json()
  if (!res.ok) { console.log('  create order failed:', JSON.stringify(j.error).slice(0, 160)); return null }
  return j.data
}

// 订单 A：保持待支付，用于详情/支付页截图（资源 0）
const pendingOrder = await createOrder(0)
// 订单 B：已支付，用不同资源（资源 1）避免时间排斥约束冲突
const paidOrder = await createOrder(1)
if (paidOrder) {
  await fetch(`${API}/orders/${paidOrder.id}/payments/simulate`, { method: 'POST',
    headers: { 'Content-Type': 'application/json', Authorization: `Bearer ${token}`, 'Idempotency-Key': `shot-pay-${Date.now()}` },
    body: JSON.stringify({ desiredOutcome: 'SUCCESS' }) })
}
console.log('待支付订单:', pendingOrder?.id, pendingOrder?.status, '| 已支付订单:', paidOrder?.id)

// ---------- 页面截图 ----------
// 1) 登录页（未登录）
await goto('/login'); await shot('01-login', '登录页')
await goto('/register'); await shot('02-register', '注册页')

// 2) 通过 UI 登录（真实键盘输入，AntD Form 需真实事件）
await goto('/login')
await page.waitForSelector('input', { timeout: 15000 })
const allInputs = await page.$$('input')
const emailInput = (await page.$('input[autocomplete="email"]')) ?? allInputs[0]
await emailInput.click({ clickCount: 3 })
await emailInput.type(email, { delay: 20 })
const pwdInput = (await page.$('input[type="password"]')) ?? allInputs[1]
await pwdInput.click({ clickCount: 3 })
await pwdInput.type(password, { delay: 20 })
await shot('03-login-filled', '登录页（已填写凭据）')
// 点击"登录"按钮（AntD 表单 Enter 在无焦点时不一定提交）
const submitBtn = (await page.$('button[type="submit"]')) ?? (await page.$('button.ant-btn-primary'))
if (submitBtn) await submitBtn.click()
else await page.keyboard.press('Enter')
try { await page.waitForFunction(() => !location.pathname.startsWith('/login'), { timeout: 15000 }) } catch { /* 处理失败态截图 */ }
await sleep(1500)
const loggedIn = !page.url().includes('/login')
console.log('  登录后 URL:', page.url(), ' loggedIn=', loggedIn)
await shot('03b-after-login', '登录成功后跳转')
if (!loggedIn) { console.log('  !! UI 登录失败，后续已登录页面将不截取'); }
// 3) 住宿搜索（默认未来日期即有数据）
await goto('/stay'); await shot('04-stay-search', '住宿搜索页：营地/日期/人数 + 服务端实时可用性', { wait: 1500 })
const links = await page.$$eval('a[href^="/stay/"]', (as) => as.map((a) => a.getAttribute('href')))
console.log('  资源卡片数:', links.length)

// 4) 报价页
if (links.length) { await goto(links[0]); await shot('05-quote', '住宿报价页：逐日价格与规则解释', { wait: 1500 }) }

// 5) 订单列表 / 详情 / 支付
await goto('/me/orders'); await shot('06-orders-list', '我的订单列表（含待支付与已确认）', { wait: 1500 })
if (pendingOrder) {
  await goto(`/me/orders/${pendingOrder.id}`); await shot('07-order-detail-pending', '订单详情（待支付 PENDING_PAYMENT）', { wait: 1200 })
  await goto(`/orders/${pendingOrder.id}/pay`); await shot('08-payment', '模拟支付页', { wait: 1200 })
}
if (paidOrder) {
  await goto(`/me/orders/${paidOrder.id}`); await shot('10-order-confirmed', '订单详情（支付成功 CONFIRMED）', { wait: 1200 })
}

// 6) 取消：通过 UI 真实触发（页面上的取消按钮）
if (paidOrder) {
  await goto(`/me/orders/${paidOrder.id}`)
  const clicked = await page.evaluate(() => {
    const btns = [...document.querySelectorAll('button')]
    const target = btns.find((b) => /取消订单|取消/.test(b.textContent ?? ''))
    if (!target) return false
    target.click(); return true
  })
  await sleep(600)
  // AntD 确认弹窗
  await page.evaluate(() => {
    const btns = [...document.querySelectorAll('.ant-modal button, .ant-popconfirm button, button')]
    const ok = btns.find((b) => /确定|确认|是/.test(b.textContent ?? ''))
    ok?.click()
  })
  await sleep(2000)
  console.log('  取消按钮可点:', clicked, '当前 URL:', page.url())
  await shot('14-order-cancelled', '订单详情（整单取消后 CANCELLED）', { wait: 1000 })
  await goto('/me/orders'); await shot('15-orders-after-cancel', '订单列表（取消后）', { wait: 1200 })
}

// 7) 权限与错误页
await goto('/admin/forbidden'); await shot('12-admin-forbidden', '403 无权限页')
await goto('/admin/login'); await shot('12b-admin-login', '管理员登录入口')
await goto('/admin'); await shot('12c-admin-placeholder', '管理端路由（受保护；页面为契约待补占位说明）', { wait: 1200 })
await goto('/no-such-page'); await shot('13-not-found', '404 页面')

console.log('\n=== CAPTURED ===')
for (const s of shots) console.log(`${s.name} | ${s.note}`)
await page.close()
browser.disconnect()
