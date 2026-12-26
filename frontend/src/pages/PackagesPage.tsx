import { Alert, Button, Select } from 'antd'
import { useEffect, useState } from 'react'
import { Link, useNavigate, useSearchParams } from 'react-router-dom'
import { apiRequest } from '../api/client'
import { getAvailableResources, getCampgrounds } from '../api/catalog'
import { getQuote } from '../api/booking'
import { addDays, buildLodgingSelection, defaultStaySearch } from '../app/staySearch'
import { formatOrderDate } from '../app/orderRules'
import { cartStore } from '../state/cartStore'
import { ErrorAlert } from '../components/feedback/ErrorAlert'
import { PriceDisplay } from '../components/booking/PriceDisplay'
import type { PackageOffer, PackageSelection, PageResponse, ResourceResponse, SkiSessionResponse } from '../types/api'
import '../styles/packages.css'

async function pages<T>(fetchPage: (page: number) => Promise<PageResponse<T>>) {
  const first = await fetchPage(0)
  const result = [...first.content]
  for (let page = 1; page < first.totalPages; page++) result.push(...(await fetchPage(page)).content)
  return result
}

// Parent keys reset the entire dependent selection when dates, rooms or sessions change.
function Load<T>({ run, children }: { run: () => Promise<T>; children: (data: T) => React.ReactNode }) {
  const [data, setData] = useState<T>()
  const [error, setError] = useState<unknown>()
  const [retry, setRetry] = useState(0)
  const [fetchData] = useState(() => run)
  useEffect(() => {
    let active = true
    fetchData().then(result => { if (active) setData(result) })
      .catch(caught => { if (active) setError(caught) })
    return () => { active = false }
  }, [fetchData, retry])
  if (error) return <ErrorAlert error={error} onRetry={() => { setError(undefined); setRetry(retry + 1) }} />
  return data === undefined ? <p role="status">正在查询…</p> : children(data)
}

export default function PackagesPage() {
  const [params] = useSearchParams()
  const [camp, setCamp] = useState(params.get('campgroundId'))
  const initial = params.get('arrivalDate') ?? ''
  const [date, setDate] = useState(/^\d{4}-\d{2}-\d{2}$/.test(initial) && Number.isFinite(Date.parse(initial))
    ? initial : defaultStaySearch().arrivalDate)
  return <main className="route-page packages">
    <span className="route-eyebrow">WINTER · STAY & SKI</span>
    <h1>双人住滑套餐</h1>
    <p>一间木屋，两个人。选好到店日，再挑滑雪或上课的时间。</p>
    <Load run={getCampgrounds}>{camps => {
      const campgroundId = camps.find(c => c.id === camp)?.id ?? camps[0]?.id
      if (!campgroundId) return <p role="status">暂无开放营地</p>
      return <>
        <div className="package-fields">
          <label>营地<Select aria-label="营地" value={campgroundId} onChange={setCamp}
            options={camps.map(c => ({ value: c.id, label: c.name }))} /></label>
          <label>到店日期<input type="date" value={date} onChange={event => setDate(event.target.value)} /></label>
        </div>
        {date && <Load key={campgroundId + date} run={() => pages(page => apiRequest<PageResponse<PackageOffer>>({
          url: '/packages', params: { campgroundId, arrivalDate: date, page, size: 100 },
        }))}>{offers => offers.length ? <Picker offers={offers} date={date} preferred={params.get('room')} />
            : <p role="status">所选日期暂无套餐，请切换日期或营地。</p>}</Load>}
      </>
    }}</Load>
    <Link to="/ski">单独选购冬季项目</Link>
  </main>
}

function Picker({ offers, date, preferred }: { offers: PackageOffer[]; date: string; preferred: string | null }) {
  const [offer, select] = useState(offers[0])
  const departure = addDays(date, offer.stayNights)
  const stay = { arrivalDate: date, departureDate: departure, guestCount: 2, stayMode: 'OVERNIGHT' as const }
  const { startAt, endAt } = buildLodgingSelection('1', stay)
  const room = offer.components.find(c => c.resourceTypeId)
  const ski = offer.components.find(c => c.skiProductId)
  const from = date + 'T00:00:00+08:00'
  const to = addDays(departure, 1) + 'T00:00:00+08:00'
  return <>
    <div className="package-options">{offers.map(o =>
      <button key={o.id} aria-pressed={offer.id === o.id} onClick={() => select(o)}>
        <strong>{o.name}</strong>
        <span>木屋 {o.stayNights} 晚 · {o.components.some(c => c.itemType === 'SKI_LESSON') ? '双人课程（不含日票）' : '日票 2 张'}
          {o.components.some(c => c.equipmentModelId) && ' · 双板 2 套'}</span>
        <b>省 {Math.round(Number(o.pricingValue) * 100)}%</b>
      </button>)}</div>
    <p>离店日 {departure} · 到店日至离店日任选一天参加活动。{offer.components.some(c => c.equipmentModelId) && '装备租期与场次一致。'}</p>
    <Load key={offer.id} run={async () => {
      const [rooms, sessions] = await Promise.all([
        pages(page => getAvailableResources({ campgroundId: offer.campgroundId, startAt, endAt, guestCount: 2,
          stayMode: 'OVERNIGHT', resourceKind: 'CABIN', page, size: 100 })),
        pages(page => apiRequest<PageResponse<SkiSessionResponse>>({ url: '/ski/sessions',
          params: { campgroundId: offer.campgroundId, from, to, page, size: 100 } })),
      ])
      return { rooms: rooms.filter(r => r.resourceTypeId === room?.resourceTypeId),
        sessions: sessions.filter(s => s.productId === ski?.skiProductId && s.remainingCapacity >= 2
          && Date.parse(s.startAt) > Date.now() && Date.parse(s.startAt) < Date.parse(to)
          && Date.parse(s.startAt) < Date.parse(addDays(offer.validTo, 1) + 'T00:00:00+08:00')) }
    }}>{({ rooms, sessions }) => !rooms.length || !sessions.length
        ? <p role="status">{!rooms.length ? '木屋暂不可订' : '暂无满足双人的场次'}，请调整日期或套餐。</p>
        : <Options {...{ rooms, sessions, offer, preferred, stay }} />}</Load>
  </>
}

function Options({ rooms, sessions, offer, preferred, stay }: {
  rooms: ResourceResponse[]; sessions: SkiSessionResponse[]; offer: PackageOffer
  preferred: string | null; stay: Parameters<typeof buildLodgingSelection>[1]
}) {
  const [room, setRoom] = useState(rooms.find(r => r.id === preferred) ?? rooms[0])
  const [session, setSession] = useState(sessions[0])
  const [conflict, setConflict] = useState(false)
  const navigate = useNavigate()
  const selection: PackageSelection = {
    packageOfferId: offer.id,
    components: offer.components.map(c => {
      const base = { packageComponentId: c.id, itemType: c.itemType, quantity: c.quantity }
      if (c.resourceTypeId) return { ...base, ...buildLodgingSelection(room.id, stay) }
      if (c.skiProductId) return { ...base, skiSessionId: session.id }
      return { ...base, equipmentModelId: c.equipmentModelId, startAt: session.startAt, endAt: session.endAt }
    }),
  }
  return <>
    <div className="package-fields">
      <label>木屋<Select aria-label="木屋" value={room.id} onChange={id => setRoom(rooms.find(r => r.id === id)!)}
        options={rooms.map(r => ({ value: r.id, label: r.name }))} /></label>
      <label>活动场次<Select aria-label="活动场次" value={session.id}
        onChange={id => setSession(sessions.find(s => s.id === id)!)}
        options={sessions.map(s => ({ value: s.id, label: formatOrderDate(s.startAt) + ' 至 ' + formatOrderDate(s.endAt).slice(-5) }))} /></label>
    </div>
    <Load key={room.id + '-' + session.id} run={() => getQuote({
      packageSelections: [selection], lodgingSelections: [], skiSelections: [], liftSelections: [], equipmentSelections: [],
    })}>{quote => {
      const summary = quote.packages[0]
      const description = [room.name, stay.arrivalDate + ' 至 ' + stay.departureDate, formatOrderDate(session.startAt),
        ...quote.winterItems.map(w => w.name + ' × ' + w.quantity)].join(' · ')
      return <section className="package-bill" aria-live="polite">
        {quote.items[0].dailyPrices.map(d => <div key={d.serviceDate}>{d.serviceDate} · {d.explanation.replace('（MULTIPLIER）：', ' × ')}<PriceDisplay value={d.amount} /></div>)}
        {quote.winterItems.map(w => <div key={w.itemType}>{w.name} × {w.quantity}<PriceDisplay value={w.subtotal} /></div>)}
        <div>原价（含押金 ¥{summary.depositAmount}）<PriceDisplay value={summary.subtotalBeforeDiscount} /></div>
        <div>{summary.discountSource === 'MULTI_DAY' ? '多日优惠更省' : '套餐优惠'} · 押金不参与折扣<PriceDisplay prefix="−" value={summary.discountAmount} /></div>
        <div><strong>双人合计 <PriceDisplay value={quote.totalAmount} /></strong>
          <Button type="primary" size="large" onClick={() => {
            if (cartStore.addPackage({ campgroundId: offer.campgroundId, selection, quote: summary, description })) navigate('/checkout')
            else setConflict(true)
          }}>加入行程</Button>
        </div>
      </section>
    }}</Load>
    {conflict && <Alert type="warning" title="请核对营地与重复项目" description={<Link to="/checkout">查看行程，移除重复的房间、场次或装备</Link>} />}
  </>
}
