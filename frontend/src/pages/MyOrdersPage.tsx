import { ArrowRightOutlined, SearchOutlined } from '@ant-design/icons'
import { Button, Card, Input, Pagination, Select, Space, Typography } from 'antd'
import { useEffect, useMemo, useState } from 'react'
import { Link, useSearchParams } from 'react-router-dom'
import { getMyOrders } from '../api/booking'
import { filterOrders, formatOrderDate, type OrderStatusFilter } from '../app/orderRules'
import { PriceDisplay } from '../components/booking/PriceDisplay'
import { AsyncStatePanel } from '../components/feedback/AsyncStatePanel'
import { OrderStatusTag } from '../components/order/OrderStatusTag'
import type { OrderSummaryResponse, PageResponse } from '../types/api'

const pageSize = 8
const statusOptions = [
  { value: 'ALL', label: '全部状态' },
  { value: 'PENDING_PAYMENT', label: '待支付' },
  { value: 'CONFIRMED', label: '已确认' },
  { value: 'IN_USE', label: '使用中' },
  { value: 'COMPLETED', label: '已完成' },
  { value: 'CANCELLED', label: '已取消' },
  { value: 'EXPIRED', label: '已过期' },
]

export function MyOrdersPage() {
  const [searchParams, setSearchParams] = useSearchParams()
  const page = Math.max(0, Number(searchParams.get('page')) || 0)
  const [result, setResult] = useState<PageResponse<OrderSummaryResponse> | null>(null)
  const [query, setQuery] = useState('')
  const [status, setStatus] = useState<OrderStatusFilter>('ALL')
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState<unknown>(null)
  const [retry, setRetry] = useState(0)
  const visibleOrders = useMemo(() => filterOrders(result?.content ?? [], query, status), [query, result, status])

  useEffect(() => {
    let active = true
    async function load() {
      setLoading(true)
      setError(null)
      try {
        const data = await getMyOrders(page, pageSize)
        if (active) setResult(data)
      } catch (caught) {
        if (active) setError(caught)
      } finally {
        if (active) setLoading(false)
      }
    }
    void load()
    return () => { active = false }
  }, [page, retry])

  return (
    <main className="orders-page">
      <section className="orders-hero">
        <Typography.Text className="route-eyebrow">MY JOURNEYS</Typography.Text>
        <Typography.Title>你的每一程，<br />都有清晰回声。</Typography.Title>
        <Typography.Paragraph>查看订单状态、行程金额与后续操作。支付、取消和核销信息始终以服务端事实为准。</Typography.Paragraph>
      </section>
      <section className="orders-content">
        <div className="orders-toolbar">
          <Input allowClear prefix={<SearchOutlined />} placeholder="搜索当前页订单号" value={query} onChange={(event) => setQuery(event.target.value)} />
          <Select value={status} options={statusOptions} onChange={(value) => setStatus(value as OrderStatusFilter)} />
          <Typography.Text type="secondary">筛选仅作用于当前页 · 共 {result?.totalElements ?? 0} 笔</Typography.Text>
        </div>
        <AsyncStatePanel loading={loading} error={error} itemCount={visibleOrders.length} onRetry={() => setRetry((value) => value + 1)} emptyTitle={result?.content.length ? '当前页没有匹配订单' : '还没有订单'} emptyDescription={result?.content.length ? '清除搜索或切换状态后再试。' : '从住宿搜索开始创建第一段山野行程。'}>
          <div className="order-list">
            {visibleOrders.map((order) => (
              <Card className="order-card" variant="borderless" key={order.id}>
                <div className="order-card-head"><div><Typography.Text type="secondary">确认号</Typography.Text><Typography.Title level={3}>{order.orderNo}</Typography.Title></div><OrderStatusTag status={order.status} /></div>
                <div className="order-card-meta"><span>下单时间 {formatOrderDate(order.createdAt)}</span>{order.expiresAt && order.status === 'PENDING_PAYMENT' ? <span>支付截止 {formatOrderDate(order.expiresAt)}</span> : null}</div>
                <div className="order-card-foot"><PriceDisplay value={order.totalAmount} /><Space>{order.status === 'PENDING_PAYMENT' ? <Link to={`/orders/${order.id}/pay`}><Button>继续支付</Button></Link> : null}<Link to={`/me/orders/${order.id}`}><Button type="link" icon={<ArrowRightOutlined />} iconPlacement="end">查看行程</Button></Link></Space></div>
              </Card>
            ))}
          </div>
          {(result?.totalPages ?? 0) > 1 ? <Pagination current={page + 1} pageSize={pageSize} total={result?.totalElements} showSizeChanger={false} onChange={(current) => setSearchParams(current === 1 ? {} : { page: String(current - 1) })} /> : null}
        </AsyncStatePanel>
      </section>
    </main>
  )
}
