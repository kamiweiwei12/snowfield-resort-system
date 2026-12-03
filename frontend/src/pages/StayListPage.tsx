import { ArrowRightOutlined, TeamOutlined } from '@ant-design/icons'
import { Button, Card, Pagination, Space, Tag, Typography } from 'antd'
import { useEffect, useMemo, useState } from 'react'
import { Link, useSearchParams } from 'react-router-dom'
import { getAvailableResources, getCampgrounds } from '../api/catalog'
import { buildLodgingSelection, staySearchFromParams, staySearchParams, type StaySearchValues } from '../app/staySearch'
import { BookingSearch } from '../components/booking/BookingSearch'
import { PriceDisplay } from '../components/booking/PriceDisplay'
import { AsyncStatePanel } from '../components/feedback/AsyncStatePanel'
import type { CampgroundResponse, PageResponse, ResourceResponse } from '../types/api'

export function StayListPage() {
  const [searchParams, setSearchParams] = useSearchParams()
  const queryKey = searchParams.toString()
  const search = useMemo(() => staySearchFromParams(new URLSearchParams(queryKey)), [queryKey])
  const page = Math.max(0, Number(searchParams.get('page')) || 0)
  const [result, setResult] = useState<PageResponse<ResourceResponse> | null>(null)
  const [campgrounds, setCampgrounds] = useState<CampgroundResponse[]>([])
  const [campgroundName, setCampgroundName] = useState('Snowfield Resort')
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState<unknown>(null)
  const [retry, setRetry] = useState(0)

  useEffect(() => {
    let active = true
    async function load() {
      setLoading(true)
      setError(null)
      try {
        const campgrounds = await getCampgrounds()
        if (active) setCampgrounds(campgrounds)
        if (!campgrounds.length) {
          if (active) setResult({ content: [], page: 0, size: 12, totalElements: 0, totalPages: 0 })
          return
        }
        const campground = campgrounds.find((candidate) => candidate.id === search.campgroundId) ?? campgrounds[0]
        const selection = buildLodgingSelection('1', search)
        if (active) setCampgroundName(campground.name)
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
        if (active) setResult(data)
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
    setSearchParams(staySearchParams(values))
  }

  return (
    <main className="stay-page">
      <section className="stay-hero">
        <Typography.Text className="route-eyebrow">SUMMER STAYS · {campgroundName}</Typography.Text>
        <Typography.Title>把山野留给清晨，<br />把选择交给真实可用性。</Typography.Title>
        <Typography.Paragraph>按日期、人数和住宿模式查询。页面展示的是服务端实时快照，最终库存将在下单事务中再次确认。</Typography.Paragraph>
        <BookingSearch
          key={`${queryKey}:${campgrounds.map((campground) => campground.id).join(',')}`}
          values={{ ...search, campgroundId: search.campgroundId ?? campgrounds[0]?.id }}
          campgrounds={campgrounds}
          onSubmit={searchResources}
        />
      </section>

      <section className="resource-results" aria-live="polite">
        <div className="results-heading">
          <div><Typography.Text type="secondary">AVAILABLE STAYS</Typography.Text><Typography.Title level={2}>可预订住宿</Typography.Title></div>
          {result && <Typography.Text type="secondary">共 {result.totalElements} 个资源</Typography.Text>}
        </div>
        <AsyncStatePanel loading={loading} error={error} itemCount={result?.content.length ?? 0} onRetry={() => { setLoading(true); setRetry((value) => value + 1) }} emptyTitle="该日期暂无可售营位" emptyDescription="请调整日期、人数或资源类型后重新查询。">
          <div className="resource-grid">
            {result?.content.map((resource) => (
              <Card key={resource.id} className="resource-card" variant="borderless">
                <div className={`resource-art resource-art-${resource.kind.toLowerCase()}`} aria-label={`${resource.kind} 示意图`}><span>SNOWFIELD</span></div>
                <Space orientation="vertical" size="middle">
                  <div><Typography.Text type="secondary">{resource.resourceTypeName}</Typography.Text><Typography.Title level={3}>{resource.name}</Typography.Title></div>
                  <Space wrap><Tag icon={<TeamOutlined />}>最多 {resource.capacity} 人</Tag>{resource.stayModes.map((mode) => <Tag key={mode}>{mode === 'OVERNIGHT' ? '过夜' : '日间'}</Tag>)}</Space>
                  <div className="resource-card-footer"><PriceDisplay prefix="起 " value={resource.basePrice} /><Link to={`/stay/${resource.id}?${staySearchParams({ ...search, campgroundId: search.campgroundId ?? resource.campgroundId })}`}><Button type="link" icon={<ArrowRightOutlined />} iconPlacement="end">查看报价</Button></Link></div>
                </Space>
              </Card>
            ))}
          </div>
          {(result?.totalPages ?? 0) > 1 && <Pagination current={page + 1} pageSize={12} total={result?.totalElements} showSizeChanger={false} onChange={(current) => { const next = staySearchParams(search); next.set('page', String(current - 1)); setSearchParams(next) }} />}
        </AsyncStatePanel>
      </section>
    </main>
  )
}
