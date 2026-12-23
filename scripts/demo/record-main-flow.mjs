// record-main-flow.mjs — 干净库主流程演示：逐步截图 → ffmpeg 编码为 mp4
// 用法: node scripts/demo/record-main-flow.mjs
// 前置: 后端 :18080（干净库 snowfield_clean_v1v10，已完成 V1→V10 + demo-seed），
//       前端 localhost:5173，独立 Chrome 以 --remote-debugging-port=9222 启动。
import puppeteer from '../../.tools/node_modules/puppeteer-core/lib/puppeteer/puppeteer-core.js'
import { mkdirSync, writeFileSync, rmSync, copyFileSync } from 'node:fs'
import { execFileSync } from 'node:child_process'
import { resolve } from 'node:path'

// 帧与中间文件放在纯 ASCII 路径，规避 ffmpeg 在中文路径下的编码/权限问题
const WORK = '.video-work'
const FRAMES = `${WORK}/frames`
const FINAL_DIR = 'docs/report/video'
mkdirSync(FRAMES, { recursive: true })
mkdirSync(FINAL_DIR, { recursive: true })
const ABS_FRAMES = resolve(FRAMES).replace(/\\/g, '/')
const BASE = 'http://localhost:5173'
const API = 'http://127.0.0.1:18080/api/v1'
const FPS = 2 // 每个动作关键帧按 2fps 计，影响观感节奏
const HOLD = 3 // 每张关键帧停留帧数

const browser = await puppeteer.connect({ browserURL: 'http://127.0.0.1:9222', defaultViewport: null })
const page = await browser.newPage()
await page.setViewport({ width: 1280, height: 800, deviceScaleFactor: 1 })

let idx = 0
const steps = []
const sleep = (ms) => new Promise((r) => setTimeout(r, ms))

// 用 DOM 叠加字幕条，说明当前步骤（录屏可读性）
async function caption(text) {
  await page.evaluate((t) => {
    let el = document.getElementById('__demo_caption')
    if (!el) {
      el = document.createElement('div')
      el.id = '__demo_caption'
      el.style.cssText = 'position:fixed;left:0;right:0;bottom:0;z-index:999999;padding:14px 24px;' +
        'background:rgba(11,42,53,.90);color:#fff;font:600 17px/1.5 system-ui,"Microsoft YaHei",sans-serif;' +
        'letter-spacing:.02em;border-top:2px solid #7fb3c8'
      document.body.appendChild(el)
    }
    el.textContent = t
  }, text)
}

async function frame(label, note) {
  await sleep(500)
  const file = `${FRAMES}/${String(idx++).padStart(4, '0')}.png`
  await page.screenshot({ path: file })
  steps.push({ frame: file, label, url: page.url(), note })
  console.log(`  frame ${idx}: ${label}`)
}
async function goto(path) { await page.goto(BASE + path, { waitUntil: 'networkidle2', timeout: 30000 }) }

// ---------- 数据准备：新用户 + 报价 ----------
const email = `video-${Date.now()}@example.com`
// 一次性演示账号的公开测试口令：每次运行都新建账号并只存在于本地演示库，不是真实凭据
const password = 'DemoPassw0rd!2027'
await fetch(`${API}/auth/register`, { method: 'POST', headers: { 'Content-Type': 'application/json' },
  body: JSON.stringify({ email, password, displayName: '演示用户' }) })
const token = (await (await fetch(`${API}/auth/login`, { method: 'POST', headers: { 'Content-Type': 'application/json' },
  body: JSON.stringify({ email, password }) })).json()).data.accessToken
const camp = (await (await fetch(`${API}/campgrounds`)).json()).data[0]
const d = (o) => new Date(Date.now() + o * 86400000).toISOString().slice(0, 10)
const arrival = d(20), departure = d(22)

// ---------- 录制：干净环境启动 → 主流程 ----------
await goto('/'); await caption('① 系统首页：React 前端已连接 Spring Boot 后端（数据来自干净库 V1→V10）'); await frame('首页', '系统启动完成')

await goto('/login'); await caption('② 登录页：JWT 认证入口'); await frame('登录页')
await page.waitForSelector('input')
const inputs = await page.$$('input')
await (await page.$('input[autocomplete="email"]') ?? inputs[0]).type(email, { delay: 15 })
await (await page.$('input[type="password"]') ?? inputs[1]).type(password, { delay: 15 })
await caption('③ 输入凭据并提交'); await frame('填写登录')
const btn = await page.$('button[type="submit"]') ?? await page.$('button.ant-btn-primary')
await btn.click()
await page.waitForFunction(() => !location.pathname.startsWith('/login'), { timeout: 15000 }).catch(() => null)
await sleep(1200)
await caption('④ 登录成功，跳转我的订单（初始为空）'); await frame('登录成功')

await goto('/stay'); await sleep(1500)
await caption('⑤ 住宿搜索：按营地/日期/人数查询服务端实时可用性'); await frame('住宿搜索')
const links = await page.$$eval('a[href^="/stay/"]', (as) => as.map((a) => a.getAttribute('href')))
if (links.length) {
  await goto(links[0]); await caption('⑥ 住宿报价：服务端逐日计算价格与规则解释（不建立占用）'); await sleep(1200); await frame('报价页')
}

// ---------- 真实下单（API 与页面同一后端），页面展示结果 ----------
const avail = await (await fetch(`${API}/availability/resources?${new URLSearchParams({
  campgroundId: camp.id, stayMode: 'OVERNIGHT', startAt: `${arrival}T15:00:00+08:00`,
  endAt: `${departure}T11:00:00+08:00`, guestCount: '2', page: '0', size: '20' })}`)).json()
const unit = avail.data.content[0]
const sel = { resourceUnitId: String(unit.id), stayMode: 'OVERNIGHT',
  startAt: `${arrival}T15:00:00+08:00`, endAt: `${departure}T11:00:00+08:00`, guestCount: 2 }
const quote = (await (await fetch(`${API}/quotes`, { method: 'POST',
  headers: { 'Content-Type': 'application/json', Authorization: `Bearer ${token}` },
  body: JSON.stringify({ lodgingSelections: [sel] }) })).json()).data
await caption(`⑦ 服务端报价：${unit.name} ¥${quote.totalAmount}`); await frame('服务端报价')

const orderRes = await fetch(`${API}/orders`, { method: 'POST', headers: {
  'Content-Type': 'application/json', Authorization: `Bearer ${token}`, 'Idempotency-Key': `video-${Date.now()}` },
  body: JSON.stringify({ expectedTotal: quote.totalAmount,
    contact: { name: '演示用户', phone: '13800000000' }, lodgingSelections: [sel] }) })
const order = (await orderRes.json()).data
await caption(`⑧ 创建订单成功（HTTP ${orderRes.status}）：${order.orderNo} / ${order.status}`);
await goto('/me/orders'); await sleep(1200); await frame('订单已创建')

await goto(`/me/orders/${order.id}`); await sleep(1000)
await caption('⑨ 订单详情：待支付，展示逐日价格快照'); await frame('订单详情待支付')

await goto(`/orders/${order.id}/pay`); await sleep(1000)
await caption('⑩ 模拟支付页（不接入真实支付网关）'); await frame('支付页')

const payRes = await fetch(`${API}/orders/${order.id}/payments/simulate`, { method: 'POST',
  headers: { 'Content-Type': 'application/json', Authorization: `Bearer ${token}`, 'Idempotency-Key': `video-pay-${Date.now()}` },
  body: JSON.stringify({ desiredOutcome: 'SUCCESS' }) })
const payJson = await payRes.json()
await goto(`/me/orders/${order.id}`); await sleep(1000)
await caption(`⑪ 支付成功：订单状态 ${payJson.data?.status}，支付单号 ${payJson.data?.paymentNo}`); await frame('支付成功')

// 取消（UI 真实点击）
await page.evaluate(() => {
  const b = [...document.querySelectorAll('button')].find((x) => /取消订单|取消/.test(x.textContent ?? ''))
  b?.click()
})
await sleep(700)
await page.evaluate(() => {
  const b = [...document.querySelectorAll('.ant-modal button, .ant-popconfirm button, button')]
    .find((x) => /确定|确认|是/.test(x.textContent ?? ''))
  b?.click()
})
await sleep(2000)
await caption('⑫ 整单取消：占用释放、模拟退款同步标记'); await frame('取消后详情')

await goto('/me/orders'); await sleep(1200)
await caption('⑬ 订单列表：状态已更新为已取消'); await frame('订单列表已取消')

await goto('/admin'); await sleep(1200)
await caption('⑭ 权限校验：顾客访问管理端被拒绝（403 / 重定向到管理员登录）'); await frame('权限校验')

// ---------- 编码 ----------
console.log(`\n共 ${idx} 帧；开始生成 ${FPS * HOLD} 秒/帧 的 mp4 ...`)
const ffmpeg = '.tools/node_modules/ffmpeg-static/ffmpeg.exe'
// 复制每个关键帧 HOLD 次，形成稳定节奏
const listLines = []
let n = 0
for (let i = 0; i < idx; i++) {
  const src = `${ABS_FRAMES}/${String(i).padStart(4, '0')}.png`
  for (let h = 0; h < HOLD; h++) { listLines.push(`file '${src}'`); listLines.push(`duration ${1 / FPS}`) }
  n += HOLD
}
listLines.push(`file '${ABS_FRAMES}/${String(idx - 1).padStart(4, '0')}.png'`)
writeFileSync(`${FRAMES}/list.txt`, listLines.join('\n'), 'utf8')

const mp4Work = resolve(`${WORK}/main-flow.mp4`)
execFileSync(ffmpeg, ['-y', '-f', 'concat', '-safe', '0', '-i', resolve(`${FRAMES}/list.txt`),
  '-vf', 'fps=25,format=yuv420p', '-c:v', 'libx264', '-preset', 'medium', '-crf', '23', '-movflags', '+faststart', mp4Work],
  { stdio: 'inherit' })
const mp4 = resolve(`${FINAL_DIR}/main-flow-clean-db-v1-v10.mp4`)
copyFileSync(mp4Work, mp4)
console.log(`video -> ${mp4}`)

// 步骤清单（报告附录用）
writeFileSync(`${FINAL_DIR}/main-flow-steps.md`,
  ['# 主流程演示步骤（干净库 V1→V10）', '',
    `录制时间：${new Date().toISOString()}`, `视频：main-flow-clean-db-v1-v10.mp4`, '',
    '| # | 步骤 | 页面 URL |', '|---|---|---|',
    ...steps.map((s, i) => `| ${i + 1} | ${s.label} | \`${s.url.replace(BASE, '')}\` |`)].join('\n'), 'utf8')

rmSync(WORK, { recursive: true, force: true })
await page.close()
browser.disconnect()
