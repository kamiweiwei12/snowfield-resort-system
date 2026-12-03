import { DeleteOutlined, SafetyCertificateOutlined } from '@ant-design/icons'
import { Alert, Button, Card, Form, Input, Space, Typography } from 'antd'
import { useEffect, useRef, useState, useSyncExternalStore } from 'react'
import { useLocation, useNavigate } from 'react-router-dom'
import { createOrder, getQuote } from '../api/booking'
import { AppError } from '../api/client'
import { PriceDisplay } from '../components/booking/PriceDisplay'
import { EmptyState } from '../components/feedback/EmptyState'
import { ErrorAlert } from '../components/feedback/ErrorAlert'
import { PageSkeleton } from '../components/feedback/PageSkeleton'
import { authStore } from '../state/authStore'
import { cartStore } from '../state/cartStore'
import type { QuoteRequest, QuoteResponse } from '../types/api'

interface ContactValues { name: string; phone: string; remark?: string }
const emptySelections: Omit<QuoteRequest, 'lodgingSelections'> = { packageSelections: [], skiSelections: [], liftSelections: [], equipmentSelections: [] }

export function CheckoutPage() {
  const cart = useSyncExternalStore(cartStore.subscribe, cartStore.getSnapshot, cartStore.getSnapshot)
  const auth = useSyncExternalStore(authStore.subscribe, authStore.getSnapshot, authStore.getSnapshot)
  const [quote, setQuote] = useState<QuoteResponse | null>(null)
  const [loading, setLoading] = useState(false)
  const [submitting, setSubmitting] = useState(false)
  const [error, setError] = useState<unknown>(null)
  const [retry, setRetry] = useState(0)
  const idempotencyKey = useRef<string | null>(null)
  const navigate = useNavigate()
  const location = useLocation()

  useEffect(() => {
    if (!cart.lodgingItems.length) return
    let active = true
    async function load() {
      setLoading(true)
      setError(null)
      try {
        const data = await getQuote({ lodgingSelections: cart.lodgingItems.map(({ quote: item }) => ({ resourceUnitId: item.resourceUnitId, stayMode: item.stayMode, startAt: item.startAt, endAt: item.endAt, guestCount: item.guestCount })), ...emptySelections })
        if (active) setQuote(data)
      } catch (caught) {
        if (active) setError(caught)
      } finally {
        if (active) setLoading(false)
      }
    }
    void load()
    return () => { active = false }
  }, [cart.lodgingItems, retry])

  async function submit(values: ContactValues) {
    if (!auth.user) {
      navigate(`/login?returnTo=${encodeURIComponent(location.pathname)}`)
      return
    }
    if (!quote) return
    setSubmitting(true)
    setError(null)
    idempotencyKey.current ??= crypto.randomUUID()
    try {
      const order = await createOrder({
        expectedTotal: quote.totalAmount,
        contact: { name: values.name.trim(), phone: values.phone.trim() },
        ...(values.remark?.trim() ? { remark: values.remark.trim() } : {}),
        lodgingSelections: cart.lodgingItems.map(({ quote: item }) => ({ resourceUnitId: item.resourceUnitId, stayMode: item.stayMode, startAt: item.startAt, endAt: item.endAt, guestCount: item.guestCount })),
        ...emptySelections,
      }, idempotencyKey.current)
      idempotencyKey.current = null
      cartStore.clear()
      navigate(`/orders/${order.id}/pay`, { replace: true })
    } catch (caught) {
      const appError = caught instanceof AppError ? caught : new AppError('UNKNOWN', '订单提交失败')
      setError(appError)
      if (appError.code !== 'NETWORK_ERROR') idempotencyKey.current = null
      if (appError.code === 'PRICE_CHANGED') setRetry((value) => value + 1)
    } finally {
      setSubmitting(false)
    }
  }

  if (!cart.lodgingItems.length) return <main className="route-page"><EmptyState title="订单中还没有住宿" description="先查询真实可用资源并获取报价。" actionLabel="去选住宿" onAction={() => navigate('/stay')} /></main>

  return (
    <main className="checkout-page">
      <section>
        <Typography.Text className="route-eyebrow">CHECKOUT</Typography.Text>
        <Typography.Title>确认山野行程</Typography.Title>
        <Typography.Paragraph type="secondary">提交前会重新获取住宿报价；创建订单仍由服务端事务确认最终库存。</Typography.Paragraph>
        {loading && <PageSkeleton />}
        {error ? <ErrorAlert error={error} onRetry={() => setRetry((value) => value + 1)} /> : null}
        {!loading && quote && (
          <div className="checkout-items">
            {cart.lodgingItems.map(({ resource, quote: item }) => (
              <article className="checkout-item" key={resource.id}>
                <div>
                  <Typography.Title level={4}>{resource.name}</Typography.Title>
                  <Typography.Text type="secondary">{`${item.startAt.slice(0, 10)} → ${item.endAt.slice(0, 10)} · ${item.guestCount} 人 · ${item.stayMode === 'OVERNIGHT' ? '过夜' : '日间'}`}</Typography.Text>
                </div>
                <PriceDisplay value={quote.items.find((quoted) => quoted.resourceUnitId === resource.id)?.subtotal ?? item.subtotal} />
                <Button type="text" danger icon={<DeleteOutlined />} onClick={() => cartStore.removeLodging(resource.id)}>移除</Button>
              </article>
            ))}
          </div>
        )}
      </section>
      <Card className="checkout-summary" variant="borderless">
        <Typography.Title level={2}>联系人与金额</Typography.Title>
        <Form<ContactValues> layout="vertical" requiredMark={false} initialValues={{ name: auth.user?.displayName, phone: auth.user?.phone }} onFinish={submit}>
          <Form.Item name="name" label="联系人" rules={[{ required: true, whitespace: true, message: '请输入联系人' }, { max: 64 }]}><Input autoComplete="name" /></Form.Item>
          <Form.Item name="phone" label="联系电话" rules={[{ required: true, whitespace: true, message: '请输入联系电话' }, { max: 32 }]}><Input autoComplete="tel" /></Form.Item>
          <Form.Item name="remark" label="备注（选填）" rules={[{ max: 500 }]}><Input.TextArea rows={3} /></Form.Item>
          <div className="checkout-total"><Typography.Text>服务端最新报价</Typography.Text>{quote ? <PriceDisplay value={quote.totalAmount} /> : <Typography.Text>—</Typography.Text>}</div>
          <Alert showIcon type="warning" icon={<SafetyCertificateOutlined />} title="模拟预订环境" description="下一步仅进行模拟支付，不会产生真实扣款。网络超时时请先到订单列表确认，重试会复用同一幂等键。" />
          <Space orientation="vertical" style={{ width: '100%', marginTop: 24 }}>
            <Button block type="primary" size="large" htmlType="submit" loading={submitting} disabled={loading || !quote}>{auth.user ? '创建订单并前往模拟支付' : '登录后创建订单'}</Button>
          </Space>
        </Form>
      </Card>
    </main>
  )
}
