import { ArrowRightOutlined, SafetyCertificateOutlined } from '@ant-design/icons'
import { Alert, Button, Form, Input } from 'antd'
import { useEffect, useLayoutEffect, useRef, useState, useSyncExternalStore } from 'react'
import { Link, useLocation, useNavigate } from 'react-router-dom'
import { createOrder, getQuote } from '../api/booking'
import { refreshItem } from '../api/winter'
import { savingsSummary, originalPriceChanged, estimatedTotal, itemKey, winterSelections, type WinterItem } from '../app/winter'
import { contactPhonePattern, formatOrderDate } from '../app/orderRules'
import { AppError } from '../api/client'
import { PriceDisplay } from '../components/booking/PriceDisplay'
import { lodgingPhoto } from '../app/staySearch'
import '../styles/checkout.css'
import { ErrorAlert } from '../components/feedback/ErrorAlert'
import { PageSkeleton } from '../components/feedback/PageSkeleton'
import { authStore } from '../state/authStore'
import { cartStore, type CartState } from '../state/cartStore'
import type { QuoteRequest, QuoteResponse } from '../types/api'

interface ContactValues { name: string; phone: string; remark?: string }
const emptySelections: Omit<QuoteRequest, 'lodgingSelections'> = { packageSelections: [], skiSelections: [], liftSelections: [], equipmentSelections: [] }

interface Review {
  cart: CartState
  lodging?: QuoteResponse
  winter: ((WinterItem & { subtotal?: string; saving?: string }) | null)[]
  winterTotal?: string
  total?: string
  changed: boolean
}

function lodgingSelections(cart: CartState) {
  return cart.lodgingItems.map(({ quote: item }) => ({
    resourceUnitId: item.resourceUnitId, stayMode: item.stayMode,
    startAt: item.startAt, endAt: item.endAt, guestCount: item.guestCount,
  }))
}

async function reviewCart(cart: CartState): Promise<Review> {
  if (cart.packages.length || cart.winterItems.some(item => item.kind === 'ski')) {
    const refreshed = await Promise.all(cart.winterItems.map(refreshItem))
    if (refreshed.some(item => !item)) return { cart, winter: refreshed, changed: false }
    const lodging = await getQuote({
      lodgingSelections: lodgingSelections(cart), ...winterSelections(cart.winterItems),
      packageSelections: cart.packages.map(item => item.selection),
    })
    const winter = cart.winterItems.map(item => {
      const current = lodging.winterItems.find(line => line.packageIndex == null && line.targetId === item.id &&
        (item.kind === 'ski' ? line.itemType.startsWith('SKI_') : line.itemType === (item.kind === 'lift' ? 'LIFT_SLOT' : 'EQUIPMENT_RENTAL')))
      if (!current) throw new Error('请重新选择' + item.name)
      return { ...item, subtotal: current.subtotal, saving: current.multiDayDiscount }
    })
    const changed = cart.packages.some((item, i) => lodging.packages[i]?.payableAmount !== item.quote.payableAmount)
      || winter.some(item => originalPriceChanged(item, item.subtotal, item.saving))
      || cart.lodgingItems.some(({ quote }) => lodging.items.find(i => i.resourceUnitId === quote.resourceUnitId)?.subtotal !== quote.subtotal)
    return { cart, lodging, winter, total: lodging.totalAmount, changed }
  }
  const [lodging, winter] = await Promise.all([
    cart.lodgingItems.length ? getQuote({ lodgingSelections: lodgingSelections(cart), ...emptySelections }) : undefined,
    Promise.all(cart.winterItems.map(refreshItem)),
  ])
  const valid = winter.filter((item): item is WinterItem => item !== null)
  const winterTotal = valid.length === winter.length ? estimatedTotal('0.00', valid) : undefined
  const total = winterTotal ? estimatedTotal(lodging?.totalAmount ?? '0.00', valid) : undefined
  const changed = winter.some((item, index) => item && (item.price !== cart.winterItems[index].price
    || item.deposit !== cart.winterItems[index].deposit))
    || cart.lodgingItems.some(({ quote }) => lodging?.items.find(i => i.resourceUnitId === quote.resourceUnitId)?.subtotal !== quote.subtotal)
  return { cart, lodging, winter, winterTotal, total, changed }
}

export function CheckoutPage() {
  const cart = useSyncExternalStore(cartStore.subscribe, cartStore.getSnapshot, cartStore.getSnapshot)
  const auth = useSyncExternalStore(authStore.subscribe, authStore.getSnapshot, authStore.getSnapshot)
  const [review, setReview] = useState<Review>()
  const quote = review?.cart === cart ? review : undefined
  const savings = quote?.lodging && quote.total ? savingsSummary({ ...quote.lodging, totalAmount: quote.total }) : null
  const serverTotal = !!cart.packages.length || cart.winterItems.some(item => item.kind === 'ski')
  const [accepted, setAccepted] = useState<Review>()
  const [priceChanged, setPriceChanged] = useState(false)
  const needsConfirmation = (priceChanged || quote?.changed) && accepted !== quote
  const empty = !cart.packages.length && !cart.lodgingItems.length && !cart.winterItems.length
  const [loading, setLoading] = useState(false)
  const [submitting, setSubmitting] = useState(false)
  const [error, setError] = useState<unknown>(null)
  const [retry, setRetry] = useState(0)
  const attempt = useRef<{ cart: CartState; key: string } | null>(null)
  const navigate = useNavigate()
  const location = useLocation()
  useLayoutEffect(() => { window.scrollTo(0, 0) }, [empty])

  useEffect(() => {
    if (empty) return
    let active = true
    async function load() {
      setReview(undefined)
      setLoading(true)
      setError(null)
      try {
        const data = await reviewCart(cart)
        if (active) setReview(data)
      } catch (caught) {
        if (active) setError(caught)
      } finally {
        if (active) setLoading(false)
      }
    }
    void load()
    return () => { active = false }
  }, [cart, empty, retry])

  async function submit(values: ContactValues) {
    if (!auth.user) {
      navigate(`/login?returnTo=${encodeURIComponent(location.pathname)}`)
      return
    }
    if (!quote?.total || loading || submitting || needsConfirmation) return
    setSubmitting(true)
    setError(null)
    if (attempt.current?.cart !== cart) attempt.current = { cart, key: crypto.randomUUID() }
    try {
      const order = await createOrder({
        expectedTotal: quote.total,
        contact: { name: values.name.trim(), phone: values.phone.trim() },
        ...(values.remark?.trim() ? { remark: values.remark.trim() } : {}),
        lodgingSelections: lodgingSelections(cart),
        packageSelections: cart.packages.map(item => item.selection),
        ...winterSelections(cart.winterItems),
      }, attempt.current.key)
      attempt.current = null
      if (cartStore.getSnapshot() === cart) cartStore.clear()
      navigate(`/orders/${order.id}/pay`, { replace: true })
    } catch (caught) {
      const appError = caught instanceof AppError ? caught : new AppError('UNKNOWN', '订单提交失败')
      setError(appError)
      if (appError.code !== 'NETWORK_ERROR') attempt.current = null
      if (appError.code === 'PRICE_CHANGED') {
        setReview(undefined)
        setPriceChanged(true)
        setRetry(value => value + 1)
      }
    } finally {
      setSubmitting(false)
    }
  }

  const browse = <nav aria-label="继续探索" className="trip-browse">
    <Link to="/stay">选择住宿 <ArrowRightOutlined /></Link>
    <Link to="/ski/rental">租用装备 <ArrowRightOutlined /></Link>
    <Link to="/packages">双人住滑套餐 <ArrowRightOutlined /></Link>
    <Link to="/ski">选择冬季项目 <ArrowRightOutlined /></Link>
  </nav>

  if (empty) return <main className="trip-empty">
    <div>
      <span className="trip-label">Your trip</span>
      <h1>行程还是空的</h1>
      <p>从一晚住宿或一场滑雪开始。同一营地的项目可以一起结算。</p>
      {browse}
    </div>
  </main>

  return (
    <main className="checkout-page">
      <header className="trip-banner">
        <span className="trip-label">Your trip</span>
        <h1>确认行程</h1>
        <p>核对日期、人数和金额。提交订单时会再次确认价格与余量。</p>
      </header>
      <div className="checkout-layout">
        <section>
          <div className="trip-heading">
            <h2>行程清单</h2>
            <span>共 {cart.lodgingItems.length + cart.winterItems.length + cart.packages.length} 项</span>
          </div>
          {loading && <PageSkeleton />}
          {error ? <ErrorAlert error={error} onRetry={quote ? undefined : () => setRetry(value => value + 1)} /> : null}
          {!loading && <>
            {cart.packages.map((item, i) => {
              const summary = quote?.lodging?.packages[i] ?? item.quote
              return <article key={i} className="trip-item">
                <img src="/alpine/peak.jpg" alt="" />
                <div><small>双人住滑套餐</small><h3>{summary.name}</h3>
                  <p>{item.description}</p>
                  <p>{summary.discountSource === 'MULTI_DAY' ? '已选更省的多日优惠 · ' : ''}原价 ¥{summary.subtotalBeforeDiscount} · 已省 ¥{summary.discountAmount} · 含押金 ¥{summary.depositAmount}</p>
                </div>
                <div className="trip-cost">
                  <PriceDisplay value={summary.payableAmount} />
                  <Button type="text" disabled={submitting} onClick={() => cartStore.removePackage(i)}>移除套餐</Button>
                </div>
              </article>
            })}
            {cart.lodgingItems.map(({ resource, quote: item }) => {
              const updated = quote?.lodging?.items.find(row => row.resourceUnitId === resource.id)
              return <article className="trip-item" key={resource.id}>
                <img src={lodgingPhoto(resource.kind)} alt="" />
                <div>
                  <small>{resource.resourceTypeName} · {item.stayMode === 'OVERNIGHT' ? '过夜' : '日间'}</small>
                  <h3>{resource.name}</h3>
                  <p>{formatOrderDate(item.startAt)} — {formatOrderDate(item.endAt)}</p>
                  <p>{item.guestCount} 人</p>
                  {updated && Number(updated.multiDayDiscount) > 0 && <p>连住已省 ¥{updated.multiDayDiscount}</p>}
                </div>
                <div className="trip-cost">
                  {updated && updated.subtotal !== item.subtotal && <del>原价 ¥{item.subtotal}</del>}
                  {updated ? <PriceDisplay value={updated.subtotal} /> : '报价待确认'}
                  <Button type="text" disabled={submitting} aria-label={'移除' + resource.name} onClick={() => cartStore.removeLodging(resource.id)}>移除</Button>
                </div>
              </article>
            })}
            {cart.winterItems.map((item, index) => {
              const current = quote?.winter[index]
              const original = estimatedTotal('0.00', [item])
              const subtotal = current?.subtotal ?? (current && estimatedTotal('0.00', [current]))
              const photo = { ski: 'ski', lift: 'peak', equipment: 'valley' }[item.kind]
              return <article className="trip-item" key={itemKey(item)}>
                <img src={`/alpine/${photo}.jpg`} alt="" />
                <div>
                  <small>{item.category} · {item.quantity} {item.kind === 'equipment' ? '件' : '人'}</small>
                  <h3>{item.name}</h3>
                  <p>{formatOrderDate(item.startAt)} — {formatOrderDate(item.endAt)}</p>
                  {current === null && <Alert type="warning" title="已开始、时段有变或余量不足，请移除后重新选择。" />}
                  {current?.saving && Number(current.saving) > 0 && <p>连续滑雪 · 本场已省 ¥{current.saving}</p>}
                  {current && !current.subtotal && <p>单价 ¥{current.price}{item.kind === 'equipment' && ' · 每件押金 ¥' + current.deposit}</p>}
                </div>
                <div className="trip-cost">
                  {subtotal && original !== subtotal && <del>原价 ¥{original}</del>}
                  {subtotal ? <PriceDisplay value={subtotal} /> : '—'}
                  <Button type="text" disabled={submitting} aria-label={'移除' + item.name} onClick={() => cartStore.removeWinter(itemKey(item))}>移除</Button>
                </div>
              </article>
            })}
          </>}
          {browse}
          <p className="trip-note">时间均为北京时间 · 图片为风光示意</p>
        </section>
        <section className="trip-summary">
          <h2>{auth.user ? '联系人与结算' : '订单金额'}</h2>
          <Form<ContactValues> layout="vertical" requiredMark={false} disabled={submitting}
            initialValues={{ name: auth.user?.displayName, phone: auth.user?.phone }} onFinish={submit}>
            {auth.user && <>
              <Form.Item name="name" label="联系人" rules={[{ required: true, whitespace: true, message: '请输入联系人' }, { max: 64 }]}>
                <Input autoComplete="name" />
              </Form.Item>
              <Form.Item name="phone" label="联系电话" rules={[
                { required: true, whitespace: true, message: '请输入联系电话' },
                { pattern: contactPhonePattern, transform: (value: string) => value?.trim(),
                  message: '请输入 7 至 15 位数字，可带前缀 +，数字间可用空格或短横线分隔' },
              ]}>
                <Input type="tel" autoComplete="tel" />
              </Form.Item>
              <Form.Item name="remark" label="备注（选填）" rules={[{ max: 500 }]}><Input.TextArea rows={2} /></Form.Item>
            </>}
            {!serverTotal && quote?.lodging && <div className="trip-line"><span>住宿</span><PriceDisplay value={quote.lodging.totalAmount} /></div>}
            {quote?.winterTotal && quote.winter.length > 0 && <div className="trip-line">
              <span>{cart.winterItems.every(item => item.kind === 'equipment') ? '装备租赁（含押金）'
                : cart.winterItems.some(item => item.kind === 'equipment') ? '缆车与装备（含押金）' : '缆车'}</span>
              <PriceDisplay value={quote.winterTotal} />
            </div>}
            {savings && <div className="checkout-savings" role="status">
              <span>优惠前 ¥{savings.original}</span><strong>共省 ¥{savings.saved}</strong>
            </div>}
            <div className="trip-line trip-total">
              <span>{serverTotal ? '应付合计' : cart.winterItems.length ? '预估总额' : '住宿合计'}</span>
              {quote?.total ? <PriceDisplay value={quote.total} /> : '—'}
            </div>
            {auth.user && needsConfirmation && quote?.total && <Alert type="warning" title="价格已变化，请核对最新金额"
              action={<Button onClick={() => setAccepted(quote)}>确认新价格</Button>} />}
            <p className="trip-note"><SafetyCertificateOutlined /> 仅模拟支付，不产生真实扣款。</p>
            {auth.user
              ? <Button block type="primary" size="large" htmlType="submit" loading={submitting}
                  disabled={loading || !quote?.total || needsConfirmation}>创建订单并前往模拟支付</Button>
              : <Link className="trip-login" to="/login?returnTo=%2Fcheckout">登录后继续结算 <ArrowRightOutlined /></Link>}
            {error instanceof AppError && error.code === 'NETWORK_ERROR' && quote &&
              <p role="alert">提交结果尚未确认，请先查看<Link to="/me/orders">我的订单</Link>，避免重复下单。</p>}
          </Form>
        </section>
      </div>
    </main>
  )
}
