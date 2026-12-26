import { DeleteOutlined, SafetyCertificateOutlined } from '@ant-design/icons'
import { Alert, Button, Card, Form, Input, Space, Typography } from 'antd'
import { useEffect, useRef, useState, useSyncExternalStore } from 'react'
import { Link, useLocation, useNavigate } from 'react-router-dom'
import { createOrder, getQuote } from '../api/booking'
import { refreshItem } from '../api/winter'
import { savingsSummary, originalPriceChanged, estimatedTotal, itemKey, winterSelections, type WinterItem } from '../app/winter'
import { formatOrderDate } from '../app/orderRules'
import { AppError } from '../api/client'
import { PriceDisplay } from '../components/booking/PriceDisplay'
import { EmptyState } from '../components/feedback/EmptyState'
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
      if (!current) throw new Error('请重新选择冬季项目')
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
  const total = valid.length === winter.length ? estimatedTotal(lodging?.totalAmount ?? '0.00', valid) : undefined
  const changed = winter.some((item, index) => item && (item.price !== cart.winterItems[index].price
    || item.deposit !== cart.winterItems[index].deposit))
    || cart.lodgingItems.some(({ quote }) => lodging?.items.find(i => i.resourceUnitId === quote.resourceUnitId)?.subtotal !== quote.subtotal)
  return { cart, lodging, winter, total, changed }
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
        setPriceChanged(true)
        setRetry(value => value + 1)
      }
    } finally {
      setSubmitting(false)
    }
  }

  if (empty) return <main className="route-page"><Link to="/ski">去选冬季项目</Link><EmptyState title="行程中还没有项目" description="可单独预订住宿或冬季项目，也可选择同一营地组合结算。" actionLabel="去选住宿" onAction={() => navigate('/stay')} /></main>

  return (
    <main className="checkout-page">
      <section>
        <Typography.Text className="route-eyebrow">CHECKOUT</Typography.Text>
        <Typography.Title>确认山野行程</Typography.Title>
        <Typography.Paragraph type="secondary">{serverTotal ? '已按所选日期合并报价，押金不参与折扣。下单时重新核对库存和价格。' : '住宿按最新报价，冬季项目按最新目录价预估，含装备押金。下单时由服务端确认金额与库存。'}</Typography.Paragraph>
        {loading && <PageSkeleton />}
        {error ? <ErrorAlert error={error} onRetry={() => setRetry((value) => value + 1)} /> : null}
        <Space wrap><Link to="/packages">双人住滑套餐</Link><Link to="/stay">继续选住宿</Link><Link to="/ski">继续选冬季项目</Link></Space>
        {!loading && (
          <div className="checkout-items">
            {cart.packages.map((item, i) => {
              const summary = quote?.lodging?.packages[i] ?? item.quote
              return <article key={i} className="checkout-item">
                <div><Typography.Title level={4}>{summary.name}</Typography.Title>
                  <p>{item.description}</p>
                  <span>{summary.discountSource === 'MULTI_DAY' ? '已选更省的多日优惠 · ' : ''}原价 ¥{summary.subtotalBeforeDiscount} · 已省 ¥{summary.discountAmount} · 含押金 ¥{summary.depositAmount}</span>
                </div>
                <PriceDisplay value={summary.payableAmount} />
                <Button type="text" danger disabled={submitting} onClick={() => cartStore.removePackage(i)}>移除套餐</Button>
              </article>
            })}
            {cart.lodgingItems.map(({ resource, quote: item }) => (
              <article className="checkout-item" key={resource.id}>
                <div>
                  <Typography.Title level={4}>{resource.name}</Typography.Title>
                  {quote?.lodging?.items.filter(r => r.resourceUnitId === resource.id && Number(r.multiDayDiscount) > 0)
                    .map(r => <p key={r.resourceUnitId}>连住 {r.dailyPrices.length} 晚 · 已省 ¥{r.multiDayDiscount}</p>)}
                  <Typography.Text type="secondary">{`${item.startAt.slice(0, 10)} → ${item.endAt.slice(0, 10)} · ${item.guestCount} 人 · ${item.stayMode === 'OVERNIGHT' ? '过夜' : '日间'}`}</Typography.Text>
                </div>
                <PriceDisplay value={quote?.lodging?.items.find((quoted) => quoted.resourceUnitId === resource.id)?.subtotal ?? item.subtotal} />
                <Button type="text" danger disabled={submitting} icon={<DeleteOutlined />} onClick={() => cartStore.removeLodging(resource.id)}>移除</Button>
              </article>
            ))}
            {cart.winterItems.map((item, index) => {
              const current = quote?.winter[index]
              return <article className="checkout-item" key={itemKey(item)}>
                <div>
                  <Typography.Title level={4}>{item.name} × {item.quantity}</Typography.Title>
                  <p>{formatOrderDate(item.startAt)} — {formatOrderDate(item.endAt)}</p>
                  {current?.saving && Number(current.saving) > 0 && <p>连续滑雪 · 本场已省 ¥{current.saving}</p>}
                  {current === null && <Alert type="warning" title="时段已变化、已开始或余量不足，请移除后重新选择。" />}
                  {current && !current.subtotal && <span>单价 ¥{current.price}{item.kind === 'equipment' && ' · 每件押金 ¥' + current.deposit}</span>}
                </div>
                {current ? <PriceDisplay value={current.subtotal ?? estimatedTotal('0.00', [current])} /> : <span>—</span>}
                <Button type="text" danger disabled={submitting} onClick={() => cartStore.removeWinter(itemKey(item))}>移除</Button>
              </article>
            })}
          </div>
        )}
      </section>
      <Card className="checkout-summary" variant="borderless">
        <Typography.Title level={2}>联系人与金额</Typography.Title>
        <Form<ContactValues> layout="vertical" requiredMark={false} initialValues={{ name: auth.user?.displayName, phone: auth.user?.phone }} onFinish={submit}>
          <Form.Item name="name" label="联系人" rules={[{ required: true, whitespace: true, message: '请输入联系人' }, { max: 64 }]}><Input autoComplete="name" /></Form.Item>
          <Form.Item name="phone" label="联系电话" rules={[{ required: true, whitespace: true, message: '请输入联系电话' }, { max: 32 }]}><Input autoComplete="tel" /></Form.Item>
          <Form.Item name="remark" label="备注（选填）" rules={[{ max: 500 }]}><Input.TextArea rows={3} /></Form.Item>
          {savings && <div className="checkout-savings" role="status">
            <span>优惠前 ¥{savings.original}</span><strong>共省 ¥{savings.saved}</strong>
          </div>}
          <div className="checkout-total"><Typography.Text>{!serverTotal && cart.winterItems.length ? '预估总额' : '服务端最新报价'}</Typography.Text>{quote?.total ? <PriceDisplay value={quote.total} /> : <Typography.Text>—</Typography.Text>}</div>
          {needsConfirmation && quote?.total && <Alert type="warning" title="价格已变化，请核对最新金额"
            action={<Button onClick={() => setAccepted(quote)}>确认新价格</Button>} />}
          <Alert showIcon type="warning" icon={<SafetyCertificateOutlined />} title="模拟预订环境" description="下一步仅进行模拟支付，不会产生真实扣款。网络超时时请先到订单列表确认，重试会复用同一幂等键。" />
          <Space orientation="vertical" style={{ width: '100%', marginTop: 24 }}>
            <Button block type="primary" size="large" htmlType="submit" loading={submitting} disabled={loading || !quote?.total || needsConfirmation}>{auth.user ? '创建订单并前往模拟支付' : '登录后创建订单'}</Button>
          </Space>
        </Form>
      </Card>
    </main>
  )
}
