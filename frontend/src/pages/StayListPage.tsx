import { ArrowRightOutlined, TeamOutlined } from '@ant-design/icons'
import { Pagination } from 'antd'
import { useEffect, useLayoutEffect, useMemo, useState } from 'react'
import { Link, useSearchParams } from 'react-router-dom'
import { getQuote } from '../api/booking'
import { getAvailableResources, getCampgrounds } from '../api/catalog'
import { buildLodgingSelection, lodgingPhoto, stayDetailParams, staySearchFromParams, staySearchParams, type StaySearchValues } from '../app/staySearch'
import { BookingSearch } from '../components/booking/BookingSearch'
import { PriceDisplay } from '../components/booking/PriceDisplay'
import { AsyncStatePanel } from '../components/feedback/AsyncStatePanel'
import type { CampgroundResponse, PageResponse, ResourceResponse } from '../types/api'
import '../styles/stays.css'

export function StayListPage() {
  const [searchParams, setSearchParams] = useSearchParams()
  const queryKey = searchParams.toString()
  const search = useMemo(() => staySearchFromParams(new URLSearchParams(queryKey)), [queryKey])
  const page = Math.max(0, Number.parseInt(searchParams.get('page') ?? '0', 10) || 0)
  const [prices, setPrices] = useState(new Map<string, string>())
  const [result, setResult] = useState<PageResponse<ResourceResponse> | null>(null)
  const [campgrounds, setCampgrounds] = useState<CampgroundResponse[]>([])
  const current = campgrounds.find(ground => ground.id === search.campgroundId) ?? campgrounds[0]
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState<unknown>(null)
  const [retry, setRetry] = useState(0)

  useLayoutEffect(() => { window.scrollTo(0, 0) }, [page])

  useEffect(() => {
    let active = true
    async function load() {
      setLoading(true)
      setError(null)
      setResult(null)
      setPrices(new Map())
      try {
        const campgrounds = await getCampgrounds()
        if (active) setCampgrounds(campgrounds)
        if (!campgrounds.length) {
          if (active) setResult({ content: [], page: 0, size: 12, totalElements: 0, totalPages: 0 })
          return
        }
        const campground = campgrounds.find((candidate) => candidate.id === search.campgroundId) ?? campgrounds[0]
        const selection = buildLodgingSelection('1', search)
        const data = await getAvailableResources({
          campgroundId: campground.id,
          stayMode: search.stayMode,
          startAt: selection.startAt,
          endAt: selection.endAt,
          guestCount: search.guestCount,
          ...(search.resourceKind ? { resourceKind: search.resourceKind } : {}),
          page,
          size: 12,
        })
        if (!active) return
        setResult(data)
        if (data.content.length) {
          try {
            const quote = await getQuote({
              lodgingSelections: data.content.map(unit => buildLodgingSelection(unit.id, search)),
              packageSelections: [], skiSelections: [], liftSelections: [], equipmentSelections: [],
            })
            if (active) setPrices(new Map(quote.items.map(item => [item.resourceUnitId, item.subtotal])))
          } catch {
            // A single unavailable room can invalidate the batch. Keep the search usable.
            if (active) setPrices(new Map())
          }
        }
      } catch (caught) {
        if (active) setError(caught)
      } finally {
        if (active) setLoading(false)
      }
    }
    void load()
    return () => { active = false }
  }, [page, queryKey, retry, search])

  function searchResources(values: StaySearchValues) {
    setLoading(true)
    const next = staySearchParams(values)
    if (next.toString() === queryKey) setRetry(value => value + 1)
    else setSearchParams(next)
  }

  return (
    <main className="stay-page">
      <section className="stay-hero">
        <span className="stay-label">Summer stays</span>
        <h1>在山野间，安顿下来。</h1>
        <p>选一处营地，住一晚，或只留一个白天。</p>
      </section>
      <div className="stay-filter">
        <BookingSearch
          key={`${queryKey}:${campgrounds.map(ground => ground.id).join(',')}`}
          values={{ ...search, campgroundId: current?.id }}
          campgrounds={campgrounds}
          onSubmit={searchResources}
        />
      </div>
      <section className="stay-results" aria-live="polite" aria-busy={loading}>
        <div className="stay-heading">
          <div>
            <span className="stay-label">{current?.name ?? 'Snowfield Resort'}</span>
            <h2>可预订住宿</h2>
          </div>
          {!loading && !error && result && <p>{search.arrivalDate}{search.stayMode === 'OVERNIGHT' ? ' 至 ' + search.departureDate : ' · 日间'} · {search.guestCount} 人 · 共 {result.totalElements} 处</p>}
        </div>
        <AsyncStatePanel loading={loading} error={error} itemCount={result?.content.length ?? 0}
          onRetry={() => { setLoading(true); setRetry(value => value + 1) }}
          emptyTitle={current ? '没有符合条件的住宿' : '营地暂未开放'}
          emptyDescription={current ? '试试其他日期、人数或住宿类型。' : '请稍后再来。'}>
          {result?.content.some(unit => !prices.has(unit.id)) &&
            <p role="status">部分合计暂不可用，基础价仅供参考。请进入详情重新报价。</p>}
          <div className="stay-grid">
            {result?.content.map(resource => (
              <Link key={resource.id} className="stay-option" to={`/stay/${resource.id}?${stayDetailParams(search, resource.campgroundId, page)}`}>
                <div className="stay-photo">
                  <img src={lodgingPhoto(resource.kind)} alt="" loading="lazy" />
                  <span>风光示意</span>
                </div>
                <span>{resource.resourceTypeName}　·　{resource.stayModes.map(mode => mode === 'OVERNIGHT' ? '过夜' : '日间').join(' / ')}</span>
                <h3>{resource.name}</h3>
                <span><TeamOutlined /> 最多 {resource.capacity} 人</span>
                <div className="stay-price">
                  <PriceDisplay prefix={prices.has(resource.id) ? '合计 ' : '基础价 '} value={prices.get(resource.id) ?? resource.basePrice} />
                  <strong>查看报价 <ArrowRightOutlined /></strong>
                </div>
              </Link>
            ))}
          </div>
          {result && result.totalPages > 1 && current && <Pagination current={page + 1} pageSize={12} total={result.totalElements}
            showSizeChanger={false} responsive onChange={number => setSearchParams(stayDetailParams(search, current.id, number - 1))} />}
        </AsyncStatePanel>
        {!loading && !error && current && (search.resourceKind || page > 0) && (
          <Link className="stay-reset" to={`/stay?${staySearchParams({ ...search, campgroundId: current.id, resourceKind: undefined })}`}>查看该日期全部类型</Link>
        )}
      </section>
    </main>
  )
}
