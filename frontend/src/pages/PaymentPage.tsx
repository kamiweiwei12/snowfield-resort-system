import { CheckCircleOutlined, CopyOutlined, PrinterOutlined, SafetyCertificateOutlined } from '@ant-design/icons'
import { Alert, Button, Card, Divider, Space, Typography } from 'antd'
import { useEffect, useRef, useState } from 'react'
import { Link, useParams } from 'react-router-dom'
import { getOrder, simulatePayment } from '../api/booking'
import { AppError } from '../api/client'
import { formatCountdown, paymentAttemptFor, remainingSeconds, retainPaymentAttempt, type PaymentAttempt } from '../app/paymentRules'
import { PriceDisplay } from '../components/booking/PriceDisplay'
import { ErrorAlert } from '../components/feedback/ErrorAlert'
import { PageSkeleton } from '../components/feedback/PageSkeleton'
import { OrderStatusTag } from '../components/order/OrderStatusTag'
import type { OrderResponse, PaymentOutcome, PaymentResponse } from '../types/api'

function Countdown({ expiresAt }: { expiresAt?: string }) {
  const [now, setNow] = useState<number | null>(null)
  useEffect(() => {
    const tick = () => setNow(Date.now())
    const firstTick = window.setTimeout(tick, 0)
    const timer = window.setInterval(tick, 1000)
    return () => { window.clearTimeout(firstTick); window.clearInterval(timer) }
  }, [])
  if (now === null) return <Typography.Text className="payment-countdown">计算中…</Typography.Text>
  const seconds = remainingSeconds(expiresAt, now)
  return <Typography.Text className={seconds === 0 ? 'payment-countdown payment-countdown-expired' : 'payment-countdown'}>{seconds ? formatCountdown(seconds) : '已超时'}</Typography.Text>
}

export function PaymentPage() {
  const { orderId = '' } = useParams()
  const [order, setOrder] = useState<OrderResponse | null>(null)
  const [payment, setPayment] = useState<PaymentResponse | null>(null)
  const [loading, setLoading] = useState(true)
  const [paying, setPaying] = useState<PaymentOutcome | null>(null)
  const [error, setError] = useState<unknown>(null)
  const [retry, setRetry] = useState(0)
  const [copied, setCopied] = useState(false)
  const attempt = useRef<PaymentAttempt | null>(null)

  useEffect(() => {
    let active = true
    async function load() {
      setLoading(true)
      setError(null)
      try {
        const data = await getOrder(orderId)
        if (active) setOrder(data)
      } catch (caught) {
        if (active) setError(caught)
      } finally {
        if (active) setLoading(false)
      }
    }
    void load()
    return () => { active = false }
  }, [orderId, retry])

  async function pay(outcome: PaymentOutcome) {
    const nextAttempt = paymentAttemptFor(attempt.current, outcome, () => crypto.randomUUID())
    attempt.current = nextAttempt
    setPaying(outcome)
    setError(null)
    try {
      const result = await simulatePayment(orderId, outcome, nextAttempt.idempotencyKey)
      setPayment(result)
      attempt.current = null
      if (result.status === 'SUCCEEDED') setOrder((current) => current ? { ...current, status: 'CONFIRMED' } : current)
    } catch (caught) {
      const appError = caught instanceof AppError ? caught : new AppError('UNKNOWN', '模拟支付失败')
      setError(appError)
      if (!retainPaymentAttempt(appError.code)) attempt.current = null
    } finally {
      setPaying(null)
    }
  }

  async function copyCodes() {
    if (!payment?.verificationCodes.length) return
    await navigator.clipboard.writeText(payment.verificationCodes.map((code) => code.tokenCode).join('\n'))
    setCopied(true)
  }

  if (loading) return <main className="route-page"><PageSkeleton /></main>
  if (error && !order) return <main className="route-page"><ErrorAlert error={error} onRetry={() => setRetry((value) => value + 1)} /></main>
  if (!order) return null

  const expired = order.status === 'PENDING_PAYMENT' && remainingSeconds(order.expiresAt) === 0
  const payable = order.status === 'PENDING_PAYMENT' && !expired && payment?.status !== 'SUCCEEDED'

  return (
    <main className="payment-page">
      <section className="payment-intro">
        <Typography.Text className="route-eyebrow">SIMULATED PAYMENT</Typography.Text>
        <Typography.Title>完成这一程，<br />不产生真实扣款。</Typography.Title>
        <Typography.Paragraph>这是课程项目的模拟支付流程。成功会确认订单与占用，失败不会改变订单状态。</Typography.Paragraph>
        <Alert showIcon type="warning" icon={<SafetyCertificateOutlined />} title="仅模拟支付" description="不会连接真实支付机构，也不会收集银行卡或其他金融信息。" />
      </section>

      <Card className="payment-card" variant="borderless">
        <div className="payment-order-heading">
          <div><Typography.Text type="secondary">订单号</Typography.Text><Typography.Title level={3}>{order.orderNo}</Typography.Title></div>
          <OrderStatusTag status={order.status} />
        </div>
        <div className="payment-amount"><Typography.Text>应付总额</Typography.Text><PriceDisplay value={order.totalAmount} /></div>
        {order.status === 'PENDING_PAYMENT' && <div className="payment-expiry"><Typography.Text type="secondary">支付剩余时间</Typography.Text><Countdown expiresAt={order.expiresAt} /></div>}
        <Divider />

        {error ? <ErrorAlert error={error} /> : null}
        {payment?.status === 'FAILED' && <Alert showIcon type="error" title="本次模拟支付失败" description="订单仍为待支付状态。再次尝试会使用新的幂等键，不会覆盖失败记录。" />}
        {payment?.status === 'SUCCEEDED' && (
          <Space className="payment-success" orientation="vertical" size="large">
            <Alert showIcon type="success" icon={<CheckCircleOutlined />} title="模拟支付成功，订单已确认" description={`支付流水 ${payment.paymentNo}`} />
            {payment.verificationCodes.length > 0 ? (
              <section className="verification-codes">
                <Alert showIcon type="warning" title="请立即保存核销码" description="明文只在首次成功响应中显示；离开或刷新后无法再次获取。" />
                {payment.verificationCodes.map((code) => <code key={code.tokenId}>{code.tokenCode}</code>)}
                <Space wrap><Button icon={<CopyOutlined />} onClick={() => void copyCodes()}>{copied ? '已复制' : '复制全部'}</Button><Button icon={<PrinterOutlined />} onClick={() => window.print()}>打印</Button></Space>
              </section>
            ) : <Alert type="info" showIcon title="本订单没有核销码" description="住宿订单确认后无需票务核销码；可前往订单详情查看状态。" />}
          </Space>
        )}
        {!payable && !payment && <Alert showIcon type={order.status === 'CONFIRMED' ? 'success' : 'info'} title={order.status === 'CONFIRMED' ? '订单已经确认' : expired ? '支付时间已结束' : '当前订单不可支付'} description="请返回订单详情查看服务端最新状态。" />}

        {payable && (
          <Space className="payment-actions" orientation="vertical" size="middle">
            <Button block type="primary" size="large" loading={paying === 'SUCCESS'} disabled={Boolean(paying)} onClick={() => void pay('SUCCESS')}>模拟支付成功</Button>
            <Button block danger loading={paying === 'FAILURE'} disabled={Boolean(paying)} onClick={() => void pay('FAILURE')}>模拟支付失败</Button>
          </Space>
        )}
        <Divider />
        <Link to={`/me/orders/${order.id}`}><Button type="link">查看订单详情</Button></Link>
      </Card>
    </main>
  )
}
