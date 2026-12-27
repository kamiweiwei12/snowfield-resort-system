import { ArrowLeftOutlined, PrinterOutlined } from '@ant-design/icons'
import { Alert, Button, Card, Divider, Modal, Space, Tag, Typography } from 'antd'
import { useEffect, useRef, useState } from 'react'
import { Link, useLocation, useParams } from 'react-router-dom'
import { cancelOrder, getOrder } from '../api/booking'
import { handleStay } from '../api/admin'
import { AppError } from '../api/client'
import { stayProgress, cancellationAvailability, equipmentFacts, validOrderId, formatOrderDate, priceExplanationLines } from '../app/orderRules'
import { PriceDisplay } from '../components/booking/PriceDisplay'
import { ErrorAlert } from '../components/feedback/ErrorAlert'
import { PageSkeleton } from '../components/feedback/PageSkeleton'
import { OrderStatusTag } from '../components/order/OrderStatusTag'
import { VerificationCodeList } from '../components/order/VerificationCodeList'
import { verificationCodeStore } from '../state/verificationCodeStore'
import { getStatusDefinition } from '../theme/statusMap'
import type { StayAction, CancelOrderResponse, OrderItemResponse, OrderResponse } from '../types/api'

import { formatCountdown, remainingSeconds } from '../app/paymentRules'
import '../styles/account.css'

function PaymentLink({ order }: { order: OrderResponse }) {
  const [seconds, setSeconds] = useState(() => remainingSeconds(order.expiresAt))
  useEffect(() => {
    if (!order.expiresAt) return
    const timer = window.setInterval(() => {
      const left = remainingSeconds(order.expiresAt)
      setSeconds(left)
      if (!left) window.clearInterval(timer)
    }, 1000)
    return () => window.clearInterval(timer)
  }, [order.expiresAt])

  return seconds ? <Link className="account-pay" to={`/orders/${order.id}/pay`}>继续模拟支付 <span role="timer">{formatCountdown(seconds)}</span></Link>
    : <Alert type="warning" title="支付时限已过，请刷新确认订单状态" />
}

function itemPeriod(item: OrderItemResponse) {
  const period = item.lodging ?? item.ski ?? item.lift ?? item.equipment?.rentalPeriod
  return period ? `${formatOrderDate(period.startAt)} — ${formatOrderDate(period.endAt)}` : null
}

export function OrderDetailPage({ admin = false }: { admin?: boolean }) {
  const { orderId = '' } = useParams()
  const page = useLocation().state?.page
  const list = Number.isSafeInteger(page) && page > 0 ? `/me/orders?page=${page}` : '/me/orders'
  const back = <Link to={admin ? '/admin/orders' : list}><ArrowLeftOutlined /> {admin ? '返回订单管理' : '返回我的订单'}</Link>
  if (!validOrderId(orderId)) return <main>{back}<Alert type="error" title="无效的订单 ID" /></main>
  return <OrderDetail key={orderId} admin={admin} orderId={orderId} back={back} />
}

function OrderDetail({ admin, orderId, back }: { admin: boolean; orderId: string; back: React.ReactNode }) {
  const [order, setOrder] = useState<OrderResponse | null>(null)
  const [loading, setLoading] = useState(true)
  const [cancelling, setCancelling] = useState(false)
  const [cancelOpen, setCancelOpen] = useState(false)
  const [cancelResult, setCancelResult] = useState<CancelOrderResponse | null>(null)
  const [error, setError] = useState<unknown>(null)
  const [notice, setNotice] = useState('')
  const [now, setNow] = useState(Date.now)
  useEffect(() => {
    const clock = window.setInterval(() => setNow(Date.now()), 15000)
    return () => window.clearInterval(clock)
  }, [])
  const [retry, setRetry] = useState(0)
  const cancelKey = useRef<string | null>(null)
  const verificationCodes = admin ? [] : verificationCodeStore.get(orderId)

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

  async function confirmCancel() {
    cancelKey.current ??= crypto.randomUUID()
    setCancelling(true)
    setError(null)
    try {
      const result = await cancelOrder(orderId, cancelKey.current)
      cancelKey.current = null
      setOrder(null)
      setLoading(true)
      setCancelResult(result)
      setCancelOpen(false)
      setRetry((value) => value + 1)
    } catch (caught) {
      const appError = caught instanceof AppError ? caught : new AppError('UNKNOWN', '取消订单失败')
      setError(appError)
      if (appError.code !== 'NETWORK_ERROR') cancelKey.current = null
    } finally {
      setCancelling(false)
    }
  }

  if (loading && !order) return <main className="route-page"><PageSkeleton /></main>
  if (error && !order) return <main className="route-page">{back}<ErrorAlert error={error} onRetry={() => setRetry((value) => value + 1)} /></main>
  if (!order) return null

  const cancellation = cancellationAvailability(order)
  const hasTicketItems = order.items.some((item) => item.itemType === 'SKI_TICKET' || item.itemType === 'SKI_LESSON' || item.itemType === 'LIFT_SLOT')

  return (
    <main className={admin ? 'order-detail-page' : 'order-detail-page journey-detail'}>
      <section className="order-detail-main">
        <div className="order-detail-nav">{back}<Button type="text" icon={<PrinterOutlined />} onClick={() => window.print()}>打印行程</Button></div>
        <div className="order-detail-heading"><div><Typography.Text className="route-eyebrow">{admin ? '订单详情' : 'RESERVATION SUMMARY'}</Typography.Text><Typography.Title>{order.orderNo}</Typography.Title><Typography.Text type="secondary">下单于 {formatOrderDate(order.createdAt)}</Typography.Text></div><OrderStatusTag status={order.status} /></div>
        {notice && <Alert type="success" role="status" showIcon title={notice} />}
        {cancelResult ? <Alert className="order-result-alert" showIcon type="success" title={cancelResult.replayed ? '该订单此前已取消' : '订单已取消'} description={cancelResult.refunded ? '模拟支付已同步标记为退款。' : '订单未产生成功扣款。'} /> : null}
        {error ? <ErrorAlert error={error} /> : null}
        <Divider />
        <Typography.Title level={2}>行程项目</Typography.Title>
        <div className="order-item-list">
          {order.packages.map(pack => <p key={pack.id}>{pack.name} · 原价 ¥{pack.subtotalBeforeDiscount} · 套餐优惠 −¥{pack.discountAmount}</p>)}
          {order.items.map((item) => {
            const itemDefinition = getStatusDefinition(item.itemType)
            const statusDefinition = getStatusDefinition(item.status)
            const progress = item.lodging && stayProgress(item.status, item.lodging, now)
            const explanations = priceExplanationLines(item)
            return (
              <article className="order-item-card" key={item.id}>
                <div className="order-item-head"><div><Tag color={itemDefinition.color}>{itemDefinition.label}</Tag>{item.orderPackageId && <Tag>{order.packages.find(pack => pack.id === item.orderPackageId)?.name}</Tag>}<Typography.Title level={4}>{item.itemName}</Typography.Title></div><Tag color={statusDefinition.color}>{progress?.label ?? statusDefinition.label}</Tag></div>
                {itemPeriod(item) ? <Typography.Paragraph type="secondary">{itemPeriod(item)}</Typography.Paragraph> : null}
                {item.lodging ? <Typography.Text type="secondary">{item.lodging.guestCount} 人 · {getStatusDefinition(item.lodging.stayMode).label}</Typography.Text> : null}
                {item.equipment && <ul className="price-explanation">{equipmentFacts(item.equipment).map(line => <li key={line}>{line}</li>)}</ul>}
                {explanations.length ? <ul className="price-explanation">{explanations.map((line) => <li key={line}>{line}</li>)}</ul> : null}
                <div className="order-item-price"><Typography.Text type="secondary">{item.itemType === 'SKI_TICKET' && item.priceExplanation != null && typeof item.priceExplanation === 'object' && 'multiDayDiscount' in item.priceExplanation ? '折前 ' : ''}{item.quantity} × ¥{item.unitPrice}</Typography.Text><PriceDisplay value={item.subtotal} /></div>
                {admin && item.lodging && !progress?.action &&
                  <div className="stay-desk"><Link to={`/admin/resources/${item.lodging.resourceUnitId}/calendar`} state={{ name: item.itemName }}>查看房态</Link></div>}
                {admin && item.lodging && progress?.action && progress.verb &&
                  (order.status === 'CONFIRMED' || order.status === 'IN_USE') &&
                  <StayDesk item={item} order={order} action={progress.action} verb={progress.verb}
                    early={progress.early} late={progress.late} refresh={message => {
                      setNotice(message)
                      setLoading(true)
                      setOrder(null)
                      setRetry(value => value + 1)
                    }} />}
              </article>
            )
          })}
        </div>
        {!admin && <section className="verification-section">
          <Typography.Title level={2}>核销与到店</Typography.Title>
          {order.status === 'CANCELLED' || order.status === 'EXPIRED'
            ? <Alert showIcon type="info" title="订单已失效，无法核销或取件" />
            : order.status === 'PENDING_PAYMENT' ? <Alert showIcon type="info" title="请先完成模拟支付" />
            : verificationCodes.length ? <VerificationCodeList codes={verificationCodes} /> : hasTicketItems ? <Alert showIcon type="warning" title="当前无法再次显示核销码" description="核销码仅在首次模拟支付成功后显示。若已刷新或更换设备，请到现场出示订单，由工作人员核对。" /> : <Alert showIcon type="info" title="住宿和装备无需票务核销码" description="到店时出示订单号和联系人信息即可由工作人员核对。" />}
        </section>}
      </section>
      <aside className="order-summary-panel">
        <Card variant="borderless">
          <Typography.Text type="secondary">订单总额</Typography.Text><div className="order-total"><PriceDisplay value={order.totalAmount} /></div>
          <Divider />
          {order.status === 'PENDING_PAYMENT' && order.expiresAt && <p>支付截止 {formatOrderDate(order.expiresAt)}</p>}
          <dl className="order-facts"><div><dt>联系人</dt><dd>{order.contact.name}</dd></div><div><dt>联系电话</dt><dd>{order.contact.phone}</dd></div><div><dt>最后更新</dt><dd>{formatOrderDate(order.updatedAt)}</dd></div>{order.remark ? <div><dt>订单备注</dt><dd>{order.remark}</dd></div> : null}</dl>
          <Space className="order-actions" orientation="vertical" size="middle">
            {!admin && order.status === 'PENDING_PAYMENT' ? <PaymentLink order={order} /> : null}
            {(order.status === 'PENDING_PAYMENT' || order.status === 'CONFIRMED') ? <Button block danger disabled={!cancellation.allowed} title={cancellation.reason} onClick={() => setCancelOpen(true)}>取消订单</Button> : null}
            {!cancellation.allowed && cancellation.reason ? <Typography.Text type="secondary">{cancellation.reason}</Typography.Text> : null}
          </Space>
        </Card>
      </aside>
      <Modal title="确认取消整个订单？" open={cancelOpen} okText="确认取消订单" cancelText="保留订单" okButtonProps={{ danger: true, loading: cancelling }} cancelButtonProps={{ disabled: cancelling }} closable={!cancelling} mask={{ closable: !cancelling }} onOk={() => void confirmCancel()} onCancel={() => setCancelOpen(false)}>
        {error ? <ErrorAlert error={error} /> : null}
        <Typography.Paragraph>订单 {order.orderNo} 的全部未履约项目将被取消并释放占用。该操作不能在前端撤销。</Typography.Paragraph>
        <Alert showIcon type="warning" title={order.status === 'CONFIRMED' ? '已确认订单将同步标记模拟退款' : '待支付订单不会产生退款'} />
      </Modal>
    </main>
  )
}

function StayDesk({ order, item, action, verb, early, late, refresh }: {
  order: OrderResponse; item: OrderItemResponse; action: StayAction; verb: string
  early?: boolean; late?: boolean; refresh: (message: string) => void
}) {
  const [open, setOpen] = useState(false)
  const [pending, setPending] = useState(false)
  const [error, setError] = useState<unknown>()
  const stay = item.lodging
  if (!stay) return null
  const arrival = action === 'check-in'
  const gear = order.items.some(row => row.equipment &&
    ['PICKED_UP', 'OVERDUE'].includes(row.equipment.rentalStatus))

  async function confirm() {
    if (pending || early) return
    setPending(true)
    try {
      const result = await handleStay(item.id, action)
      refresh(arrival && result.occupancyStatus === 'RELEASED'
        ? '该项目已离店，状态已更新' : item.itemName + ' · 已' + verb)
    } catch (caught) {
      setError(caught)
      setPending(false)
    }
  }

  return <div className="stay-desk">
    <Link to={`/admin/resources/${stay.resourceUnitId}/calendar`} state={{ name: item.itemName }}>查看房态</Link>
    {early && <span>未到{verb}时间</span>}
    {late && <span>已过预订结束时间</span>}
    <Button type="primary" disabled={early} onClick={() => setOpen(true)}>办理{verb}</Button>
    <Modal open={open} title={'确认办理' + verb} okText={error ? '刷新状态' : '确认' + verb}
      cancelText="取消" confirmLoading={pending} closable={!pending} cancelButtonProps={{ disabled: pending }}
      onCancel={() => { if (!pending) setOpen(false) }}
      onOk={() => error ? refresh('') : void confirm()}>
      <p><strong>{item.itemName}</strong> · {stay.guestCount} 人</p>
      <p>{order.orderNo} · {order.contact.name}</p>
      <p>{itemPeriod(item)}（北京时间）</p>
      {arrival ? <Alert showIcon type="warning" title={'请核对预订信息，' + verb + '后无法整单退款。'} />
        : <Alert showIcon type={gear ? 'warning' : 'info'} title={'确认' + verb + '后释放该资源，原订单金额不变。'}
          description={gear ? '尚有装备未归还，请提醒顾客归还。' : undefined} />}
      {error ? <><ErrorAlert error={error} /><p>请刷新状态后再操作。{arrival && '若房间仍被占用，请先核对上一位顾客的离店记录。'}</p></> : null}
    </Modal>
  </div>
}
