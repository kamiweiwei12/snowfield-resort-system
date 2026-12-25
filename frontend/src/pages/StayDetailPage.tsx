import { ArrowLeftOutlined, ShoppingOutlined, TeamOutlined } from '@ant-design/icons'
import { Alert, Button } from 'antd'
import { useEffect, useLayoutEffect, useMemo, useRef, useState } from 'react'
import { Link, useNavigate, useParams, useSearchParams } from 'react-router-dom'
import { getQuote } from '../api/booking'
import { getResource } from '../api/catalog'
import { buildLodgingSelection, lodgingPhoto, stayDetailParams, staySearchFromParams, type StaySearchValues } from '../app/staySearch'
import { BookingSearch } from '../components/booking/BookingSearch'
import { StayCalendar } from '../components/booking/StayCalendar'
import { PriceDisplay } from '../components/booking/PriceDisplay'
import { ErrorAlert } from '../components/feedback/ErrorAlert'
import { PageSkeleton } from '../components/feedback/PageSkeleton'
import { cartStore } from '../state/cartStore'
import type { QuoteRequest, QuoteResponse, ResourceResponse } from '../types/api'
import '../styles/stays.css'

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
  const focusTotal = useRef(false)
  const total = useRef<HTMLDivElement>(null)
  const navigate = useNavigate()


  const [edited, setEdited] = useState(false)
  const page = Number(searchParams.get('page')) || 0

  useLayoutEffect(() => { window.scrollTo(0, 0) }, [resourceUnitId])

  useEffect(() => {
    let active = true
    async function load() {
      setLoading(true)
      setEdited(false)
      setCampConflict(false)
      setError(null)
      setQuote(null)
      try {
        const resourceData = await getResource(resourceUnitId)
        if (!active) return
        setResource(resourceData)
        const selection = buildLodgingSelection(resourceUnitId, search)
        const price = await getQuote({ lodgingSelections: [selection], ...emptySelections })
        if (active) setQuote(price)
      } catch (caught) {
        if (active) setError(caught)
      } finally {
        if (active) setLoading(false)
      }
    }
    void load()
    return () => { active = false }
  }, [resourceUnitId, retry, search])

  useLayoutEffect(() => {
    if (loading || !focusTotal.current) return
    focusTotal.current = false
    total.current?.focus()
  }, [loading])

  function updateSearch(values: StaySearchValues) {
    if (!resource) return
    const next = stayDetailParams({ ...search, ...values }, resource.campgroundId, 0)
    setLoading(true)
    if (next.toString() === queryKey) setRetry(value => value + 1)
    else setSearchParams(next)
  }

  function addToCart() {
    if (edited || loading || !resource || !quote?.items[0]) return
    if (!cartStore.addLodging({ resource, quote: quote.items[0] })) return setCampConflict(true)
    navigate('/checkout')
  }

  const back = <Link className="stay-back" to={`/stay?${resource ? stayDetailParams(search, resource.campgroundId, page) : queryKey}`}>
    <ArrowLeftOutlined /> 返回住宿列表
  </Link>
  const failure = <ErrorAlert error={error} onRetry={() => { setLoading(true); setRetry(value => value + 1) }} />
  if (loading) return <main className="route-page"><PageSkeleton /></main>
  if (!resource || resource.id !== resourceUnitId) return <main className="route-page">{back}{failure}</main>

  return (
    <main className="stay-detail-page">
      {back}
      <div className="stay-split">
        <div className="stay-photo">
          <img src={lodgingPhoto(resource.kind)} alt="" />
          <span>风光示意 · 非房型实拍</span>
        </div>
        <section className="stay-offer">
          <span className="stay-label">{resource.resourceTypeName} · {resource.code}</span>
          <h1>{resource.name}</h1>
          <p><TeamOutlined /> 最多 {resource.capacity} 人　·　{resource.stayModes.map(mode => mode === 'OVERNIGHT' ? '过夜' : '日间').join(' / ')}</p>
          <BookingSearch key={queryKey} compact values={search} onSubmit={updateSearch}
            onEdit={() => { setEdited(true); setCampConflict(false) }} />
          {edited ? <p role="status">条件已修改，请更新报价后再加入行程。</p>
            : error || !quote?.items[0] ? failure : <>
              <div className="stay-total" ref={total} tabIndex={-1}>
                <div>本次住宿合计<PriceDisplay value={quote.totalAmount} /></div>
                <Button type="primary" size="large" icon={<ShoppingOutlined />} onClick={addToCart}>加入行程</Button>
              </div>
              <p>加入行程不会锁定房源。下单前会再次核对价格和余量。</p>
              {campConflict && <Alert type="warning" title="一张订单只能选择同一营地" description={<Link to="/checkout">查看现有行程</Link>} />}
              {search.stayMode === 'OVERNIGHT' && <StayCalendar resourceId={resource.id} search={search} onSelect={values => {
                focusTotal.current = true
                updateSearch(values)
              }} />}
              <details className="stay-breakdown" open>
                <summary>逐日价格明细</summary>
                {quote.items[0].dailyPrices.map(day => <div key={day.serviceDate}>
                  <div><time>{day.serviceDate}</time><p>{day.explanation.replace('（MULTIPLIER）：', ' × ')}</p></div>
                  <PriceDisplay value={day.amount} />
                </div>)}
              </details>
            </>}
        </section>
      </div>
    </main>
  )
}
