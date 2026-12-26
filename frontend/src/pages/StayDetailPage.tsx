import { CheckCircleOutlined, ShoppingOutlined, TeamOutlined } from '@ant-design/icons'
import { Alert, Button, Card, Descriptions, Divider, Space, Tag, Typography } from 'antd'
import { useEffect, useMemo, useState } from 'react'
import { Link, useNavigate, useParams, useSearchParams } from 'react-router-dom'
import { getQuote } from '../api/booking'
import { getResource } from '../api/catalog'
import { buildLodgingSelection, staySearchFromParams, staySearchParams, type StaySearchValues } from '../app/staySearch'
import { BookingSearch } from '../components/booking/BookingSearch'
import { PriceDisplay } from '../components/booking/PriceDisplay'
import { ErrorAlert } from '../components/feedback/ErrorAlert'
import { PageSkeleton } from '../components/feedback/PageSkeleton'
import { cartStore } from '../state/cartStore'
import type { QuoteRequest, QuoteResponse, ResourceResponse } from '../types/api'

const emptySelections: Omit<QuoteRequest, 'lodgingSelections'> = { packageSelections: [], skiSelections: [], liftSelections: [], equipmentSelections: [] }

export function StayDetailPage() {
  const { resourceUnitId = '' } = useParams()
  const [searchParams, setSearchParams] = useSearchParams()
  const queryKey = searchParams.toString()
  const search = useMemo(() => staySearchFromParams(new URLSearchParams(queryKey)), [queryKey])
  const [resource, setResource] = useState<ResourceResponse | null>(null)
  const [quote, setQuote] = useState<QuoteResponse | null>(null)
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState<unknown>(null)
  const [retry, setRetry] = useState(0)
  const [campConflict, setCampConflict] = useState(false)
  const navigate = useNavigate()

  useEffect(() => {
    let active = true
    async function load() {
      setLoading(true)
      setError(null)
      try {
        const selection = buildLodgingSelection(resourceUnitId, search)
        const [resourceData, quoteData] = await Promise.all([
          getResource(resourceUnitId),
          getQuote({ lodgingSelections: [selection], ...emptySelections }),
        ])
        if (active) { setResource(resourceData); setQuote(quoteData) }
      } catch (caught) {
        if (active) setError(caught)
      } finally {
        if (active) setLoading(false)
      }
    }
    void load()
    return () => { active = false }
  }, [queryKey, resourceUnitId, retry, search])

  function updateSearch(values: StaySearchValues) {
    setLoading(true)
    setSearchParams(staySearchParams(values))
  }

  function addToCart() {
    if (!resource || !quote?.items[0]) return
    if (!cartStore.addLodging({ resource, quote: quote.items[0] })) return setCampConflict(true)
    navigate('/checkout')
  }

  if (loading) return <main className="route-page"><PageSkeleton /></main>
  if (error) return <main className="route-page"><ErrorAlert error={error} onRetry={() => { setLoading(true); setRetry((value) => value + 1) }} /></main>
  if (!resource || !quote) return null

  return (
    <main className="stay-detail-page">
      <section className="stay-detail-art">
        <Link to={`/stay?${staySearchParams(search)}`}>← 返回可用资源</Link>
        <div className={`detail-mountain resource-art-${resource.kind.toLowerCase()}`}><span>分类示意图 · 非实拍</span></div>
      </section>
      <section className="stay-detail-content">
        <Typography.Text className="route-eyebrow">{resource.resourceTypeName} · {resource.code}</Typography.Text>
        <Typography.Title>{resource.name}</Typography.Title>
        <Link to={`/packages?campgroundId=${resource.campgroundId}&arrivalDate=${search.arrivalDate}&room=${resource.id}`}>查看双人住滑套餐 →</Link>
        <Space wrap><Tag icon={<TeamOutlined />}>最多 {resource.capacity} 人</Tag><Tag color="success" icon={<CheckCircleOutlined />}>服务端报价可用</Tag></Space>
        <Typography.Paragraph className="route-description">真实库存会在创建订单时重新确认；查询与报价不建立占用。</Typography.Paragraph>
        <BookingSearch key={queryKey} compact values={search} onSubmit={updateSearch} />
        <Divider />
        {campConflict && <Alert type="warning" title="请核对营地，或检查套餐中是否已有这间房" description={<Link to="/checkout">查看现有行程</Link>} />}
        <div className="quote-heading"><div><Typography.Text type="secondary">本次住宿报价</Typography.Text><Typography.Title level={2}><PriceDisplay value={quote.totalAmount} /></Typography.Title></div><Button type="primary" size="large" icon={<ShoppingOutlined />} onClick={addToCart}>加入订单</Button></div>
        {Number(quote.items[0]?.multiDayDiscount) > 0 && <Alert type="success" showIcon
          title={`连住 ${quote.items[0].dailyPrices.length} 晚 · 已省 ¥${quote.items[0].multiDayDiscount}`} />}
        {search.stayMode === 'OVERNIGHT' && <p>同一间房连住 2 晚九五折，3–4 晚九折，5–6 晚八五折，7 晚起八折。</p>}
        <p>下单时会再次核对价格和余量。</p>
        <Card className="price-breakdown" title="逐日应付金额">
          <Descriptions column={1} items={quote.items[0]?.dailyPrices.map((day) => ({ key: day.serviceDate, label: day.serviceDate, children: <><PriceDisplay value={day.amount} /><Typography.Text type="secondary"> · {day.explanation}</Typography.Text></> }))} />
        </Card>
      </section>
    </main>
  )
}
