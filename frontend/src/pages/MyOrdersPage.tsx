import { ArrowRightOutlined, SearchOutlined } from '@ant-design/icons'
import { Button, Input, Pagination, Select } from 'antd'
import { useEffect, useMemo, useState } from 'react'
import { Link, useSearchParams } from 'react-router-dom'
import { getMyOrders } from '../api/booking'
import { filterOrders, formatOrderDate, type OrderStatusFilter } from '../app/orderRules'
import { PriceDisplay } from '../components/booking/PriceDisplay'
import { AsyncStatePanel } from '../components/feedback/AsyncStatePanel'
import { OrderStatusTag } from '../components/order/OrderStatusTag'
import type { OrderSummaryResponse, PageResponse } from '../types/api'

import '../styles/account.css'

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

  const ready = !loading && !error && result
  const filtered = Boolean(query || status !== 'ALL')

  return (
    <main className="orders-page">
      <header className="orders-hero">
        <span className="account-kicker">MY JOURNEYS</span>
        <h1>我的订单</h1>
      </header>
      <section className="orders-content" aria-label="订单列表">
        <div className="orders-toolbar">
          <Input allowClear prefix={<SearchOutlined />} aria-label="搜索当前页订单号" placeholder="搜索订单号" value={query} onChange={(event) => setQuery(event.target.value)} />
          <Select aria-label="筛选当前页订单状态" value={status} options={statusOptions} onChange={setStatus} />
          <span role="status">仅筛选当前页{ready && ` · 本页显示 ${visibleOrders.length} 笔，共 ${result.totalElements} 笔`}</span>
          {filtered && <Button onClick={() => { setQuery(''); setStatus('ALL') }}>清除筛选</Button>}
        </div>
        <AsyncStatePanel loading={loading} error={error} itemCount={visibleOrders.length} onRetry={() => setRetry((value) => value + 1)}
          emptyTitle={result?.totalElements ? '当前页没有匹配订单' : '还没有订单'}
          emptyDescription={result?.totalElements ? '请清除筛选或切换页码。' : '探索夏季营地和冬季滑雪，安排你的第一段行程。'}>
          <div className="order-list">
            {visibleOrders.map((order) => (
              <article className="journey" key={order.id}>
                <div>
                  <h2>{order.orderNo}</h2>
                  <span>下单于 {formatOrderDate(order.createdAt)}</span>
                </div>
                <div>
                  <OrderStatusTag status={order.status} />
                  {order.expiresAt && order.status === 'PENDING_PAYMENT' && <small>支付截止 {formatOrderDate(order.expiresAt)}</small>}
                </div>
                <PriceDisplay value={order.totalAmount} />
                <div className="journey-links">
                  {order.status === 'PENDING_PAYMENT' && <Link className="account-pay" to={`/orders/${order.id}/pay`}>模拟支付</Link>}
                  <Link to={`/me/orders/${order.id}`} state={{ page }}>查看详情 <ArrowRightOutlined /></Link>
                </div>
              </article>
            ))}
          </div>
        </AsyncStatePanel>
        {ready && !result.totalElements && <div className="journey-links"><Link to="/stay">夏季营地</Link><Link to="/ski">冬季滑雪</Link></div>}
        {ready && result.totalPages > 1 && <Pagination responsive current={page + 1} pageSize={pageSize} total={result.totalElements} showSizeChanger={false} onChange={(current) => setSearchParams(current === 1 ? {} : { page: String(current - 1) })} />}
        {ready && page >= result.totalPages && page > 0 && <Link to="/me/orders">返回第一页</Link>}
      </section>
    </main>
  )
}
