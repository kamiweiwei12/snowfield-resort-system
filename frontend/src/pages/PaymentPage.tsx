import { ArrowRightOutlined, CheckCircleOutlined, SafetyCertificateOutlined } from '@ant-design/icons'
import { Alert, Button } from 'antd'
import { useEffect, useLayoutEffect, useRef, useState } from 'react'
import { Link, useParams } from 'react-router-dom'
import { getOrder, simulatePayment } from '../api/booking'
import { AppError } from '../api/client'
import { formatCountdown, paymentAttemptFor, remainingSeconds, retainPaymentAttempt, type PaymentAttempt } from '../app/paymentRules'
import { PriceDisplay } from '../components/booking/PriceDisplay'
import { ErrorAlert } from '../components/feedback/ErrorAlert'
import { PageSkeleton } from '../components/feedback/PageSkeleton'
import { OrderStatusTag } from '../components/order/OrderStatusTag'
import { VerificationCodeList } from '../components/order/VerificationCodeList'
import { verificationCodeStore } from '../state/verificationCodeStore'
import type { OrderResponse, PaymentOutcome, PaymentResponse } from '../types/api'
import '../styles/checkout.css'

export function PaymentPage() {
  const { orderId = '' } = useParams()
  return <PaymentSession key={orderId} orderId={orderId} />
}

function PaymentSession({ orderId }: { orderId: string }) {
  const [now, setNow] = useState(Date.now)
  useLayoutEffect(() => { window.scrollTo(0, 0) }, [])
  const [order, setOrder] = useState<OrderResponse | null>(null)
  const [payment, setPayment] = useState<PaymentResponse | null>(null)
  const [loading, setLoading] = useState(true)
  const [paying, setPaying] = useState<PaymentOutcome | null>(null)
  const [error, setError] = useState<unknown>(null)
  const [retry, setRetry] = useState(0)
  const attempt = useRef<PaymentAttempt | null>(null)

  useEffect(() => {
    let active = true
    async function load() {
      setLoading(true)
      setError(null)
      try {
        const data = await getOrder(orderId)
        if (active) { setOrder(data); setNow(Date.now()) }
      } catch (caught) {
        if (active) setError(caught)
      } finally {
        if (active) setLoading(false)
      }
    }
    void load()
    return () => { active = false }
  }, [orderId, retry])

  const pending = order?.status === 'PENDING_PAYMENT'
  const seconds = remainingSeconds(order?.expiresAt, now)
  const payable = pending && seconds > 0

  useEffect(() => {
    if (!payable) return
    const timer = window.setInterval(() => setNow(Date.now()), 1000)
    return () => window.clearInterval(timer)
  }, [payable])

  async function pay(outcome: PaymentOutcome) {
    if (!pending || paying || !remainingSeconds(order?.expiresAt)) {
      setNow(Date.now())
      return
    }
    setPayment(null)
    const nextAttempt = paymentAttemptFor(attempt.current, outcome, () => crypto.randomUUID())
    attempt.current = nextAttempt
    setPaying(outcome)
    setError(null)
    try {
      const result = await simulatePayment(orderId, outcome, nextAttempt.idempotencyKey)
      setPayment(result)
      attempt.current = null
      if (result.status === 'SUCCEEDED') {
        verificationCodeStore.save(orderId, result.verificationCodes)
        setOrder((current) => current ? { ...current, status: 'CONFIRMED' } : current)
      }
    } catch (caught) {
      const appError = caught instanceof AppError ? caught : new AppError('UNKNOWN', '模拟支付失败')
      setError(appError)
      if (!retainPaymentAttempt(appError.code)) attempt.current = null
    } finally {
      setPaying(null)
    }
  }

  if (loading) return <main className="route-page"><PageSkeleton /></main>
  if (error && !order) return <main className="route-page"><ErrorAlert error={error} onRetry={() => setRetry((value) => value + 1)} /></main>
  if (!order) return null

  const succeeded = payment?.status === 'SUCCEEDED'
  const title = succeeded ? '模拟支付成功' : paying ? '模拟支付中' : pending && !payable ? '支付时间已结束' : payable ? '模拟支付' : '订单状态'
  return (
    <main className="payment-page">
      <div className="payment-layout">
        <section className="payment-scene">
          <span className="trip-label">Snowfield Resort</span>
          <h1>{title}</h1>
          <p><SafetyCertificateOutlined /> 课程演示，不产生真实扣款。</p>
        </section>
        <section className="payment-receipt">
          <div className="trip-line">
            <div><small>订单号</small><h2>{order.orderNo}</h2></div>
            <OrderStatusTag status={order.status} />
          </div>
          <div className="trip-line trip-total">
            <span>{payable ? '应付总额' : '订单金额'}</span>
            <PriceDisplay value={order.totalAmount} />
          </div>
          {pending && <div className="trip-line">
            <span>支付剩余时间</span>
            <strong className="trip-countdown" role="timer">{seconds ? formatCountdown(seconds) : '已超时'}</strong>
          </div>}
          {!!error && <ErrorAlert error={error} />}
          {payable && payment?.status === 'FAILED' &&
            <Alert showIcon type="error" title="本次模拟支付失败" description="订单仍待支付，可在倒计时结束前重新尝试。" />}
          {succeeded && (
            <div className="payment-result">
              <Alert showIcon type="success" icon={<CheckCircleOutlined />} title="模拟支付成功，订单已确认" description={`支付流水 ${payment.paymentNo}`} />
              {payment.verificationCodes.length > 0
                ? <VerificationCodeList codes={payment.verificationCodes} />
                : <p>本次未返回核销码。住宿和装备无需票务核销码，票务核销码仅在首次支付成功时展示。</p>}
            </div>
          )}
          {!payable && !succeeded && !paying && <Alert showIcon type="info"
            title={pending ? '支付时间已结束' : order.status === 'CONFIRMED' ? '订单已经确认' : '当前订单不可支付'}
            description="请查看订单详情确认最新状态。" />}
          {paying && !payable && <p role="status">正在确认模拟支付结果…</p>}
          {payable && (
            <div className="payment-actions">
              <p>选择模拟结果。成功后订单将确认，失败后仍可重试。</p>
              <Button block type="primary" size="large" loading={paying === 'SUCCESS'} disabled={Boolean(paying)} onClick={() => void pay('SUCCESS')}>模拟支付成功</Button>
              <Button block loading={paying === 'FAILURE'} disabled={Boolean(paying)} onClick={() => void pay('FAILURE')}>模拟支付失败</Button>
            </div>
          )}
          <Link className="receipt-link" to={`/me/orders/${order.id}`}>查看订单详情 <ArrowRightOutlined /></Link>
        </section>
      </div>
    </main>
  )
}
