import { ArrowRightOutlined, ClockCircleOutlined, ReloadOutlined, ShoppingOutlined } from '@ant-design/icons'
import { Alert, Button, Empty, Input, InputNumber, Pagination, Select } from 'antd'
import { useCallback, useEffect, useLayoutEffect, useState, useSyncExternalStore } from 'react'
import { Link } from 'react-router-dom'
import { getCampgrounds } from '../api/catalog'
import { offers } from '../api/winter'
import { addDays } from '../app/staySearch'
import { formatOrderDate } from '../app/orderRules'
import { useAdminData } from '../app/useAdminData'
import { itemKey, offerSubtotal, rentalDefaults, winterWindow, type Offer, type WinterKind } from '../app/winter'
import { PriceDisplay } from '../components/booking/PriceDisplay'
import { cartCamp, cartStore } from '../state/cartStore'
import '../styles/winter.css'

const tabs = {
  ski: { title: '滑雪票与课程', path: '/ski', label: 'Ski & lessons', description: '选一场自由滑行，或跟随教练练习转弯。' },
  lift: { title: '缆车预约', path: '/ski/lifts', label: 'Mountain lifts', description: '选择上山时段，从高处看雪线。' },
  equipment: { title: '装备租赁', path: '/ski/rental', label: 'Equipment rental', description: '选好取还时间，查看可租装备。' },
}

export function WinterPage({ kind }: { kind: WinterKind }) {
  const cart = useSyncExternalStore(cartStore.subscribe, cartStore.getSnapshot, cartStore.getSnapshot)
  const camps = useAdminData(getCampgrounds)
  const [camp, setCamp] = useState<string>()
  const selected = camp ?? cartCamp(cart) ?? camps.data?.[0]?.id
  const rental = kind === 'equipment'
  const [initial] = useState(() => rentalDefaults(cart.lodgingItems.map(item => item.quote), Date.now()))
  const [date, setDate] = useState(() => rental ? initial.date : new Date(Date.now() + 8 * 3600000).toISOString().slice(0, 10))
  const [until, setUntil] = useState(initial.until)
  const [start, setStart] = useState(initial.start)
  const [end, setEnd] = useState(initial.end)
  const range = winterWindow(date, rental ? { start, until, end } : undefined)
  const conflict = cartCamp(cart) && selected !== cartCamp(cart)
  const { title, label, description } = tabs[kind]

  useLayoutEffect(() => { window.scrollTo(0, 0) }, [kind])

  return <main className="winter-page">
    <section className={`winter-hero winter-${kind}`}>
      <span>{label}</span>
      <h1>{title}</h1>
      <p>{description}</p>
    </section>
    <div className="winter-body">
      <div className="winter-panel">
        <nav aria-label="滑雪与装备租赁">
          {Object.entries(tabs).map(([key, tab]) =>
            <Link key={key} to={tab.path} aria-current={kind === key ? 'page' : undefined}>{tab.title}</Link>)}
          <Link to={`/packages?campgroundId=${selected ?? ''}&arrivalDate=${date}`}>双人住滑套餐</Link>
          <Link className="winter-cart" to="/checkout">
            <ShoppingOutlined /> 查看行程（{cart.lodgingItems.length + cart.winterItems.length + cart.packages.length}）<ArrowRightOutlined />
          </Link>
        </nav>
        <div className={rental ? 'winter-fields rental-fields' : 'winter-fields'}>
          <label>营地<Select aria-label="营地" value={selected} placeholder="选择营地" onChange={setCamp}
            options={camps.data?.map(c => ({ label: c.name, value: c.id }))} /></label>
          <label>{rental ? '取件日期' : '出行日期'}<Input type="date" value={date} onChange={e => {
            setDate(e.target.value)
            if (until === date || until < e.target.value) setUntil(e.target.value)
          }} /></label>
          {rental && <>
            <label>取件时间<Input type="time" value={start} onChange={e => setStart(e.target.value)} /></label>
            <label>归还日期<Input type="date" value={until} min={date} onChange={e => setUntil(e.target.value)} /></label>
            <label>归还时间<Input type="time" value={end} onChange={e => setEnd(e.target.value)} /></label>
            {cart.lodgingItems.length > 0 && <p>请核对租期是否覆盖需要使用装备的时间。修改取还时间不会改变住宿日期。</p>}
          </>}
          {kind === 'ski' && <p>同款日票按连续购买份数优惠，课程除外。连续 2 天九五折，3–4 天九折，5–6 天八五折，7 天起八折。
            {' '}<Button disabled={!range} onClick={() => setDate(addDays(date, 1))}>选下一天</Button>
          </p>}
          <p><ClockCircleOutlined /> 北京时间 · {rental
            ? '按件、按次计费。押金随整单收取，不单独退还。每个型号只能选择一个租期。'
            : '显示当天开始的场次，滑雪票和缆车需分别预约。'}</p>
        </div>
      </div>
      {camps.feedback ?? (!camps.data?.length ? <Empty description="暂无开放营地" />
        : !range ? <Alert type="warning" title={rental ? '请填写完整的取还日期和时间，归还须晚于取件。' : '请选择出行日期。'} />
        : conflict ? <Alert type="warning" title="行程已有其他营地的项目，请切回原营地或先处理已有行程。" description={<Link to="/checkout">查看现有行程</Link>} />
        : selected && <OfferList key={[selected, kind, range.from, range.to].join('/')} kind={kind} camp={selected} {...range} />)}
    </div>
  </main>
}

function OfferList({ kind, camp, from, to }: { kind: WinterKind; camp: string; from: string; to: string }) {
  const [page, setPage] = useState(0)
  const [now, setNow] = useState(Date.now)
  useEffect(() => {
    const timer = window.setInterval(() => setNow(Date.now()), 30000)
    return () => window.clearInterval(timer)
  }, [])
  const { data, feedback, reload } = useAdminData(useCallback(() => offers(kind, camp, from, to, page), [kind, camp, from, to, page]))
  return feedback ?? <section aria-label="可选项目">
    <div className="winter-heading">
      <h2>{kind === 'equipment' ? '装备目录' : kind === 'lift' ? '缆车时段' : '当日场次'}</h2>
      <Button icon={<ReloadOutlined />} onClick={reload}>刷新余量</Button>
    </div>
    {!data?.rows.length && <Empty description="当前时段暂无项目，请尝试其他日期。" />}
    <div className="winter-list">{data?.rows.map(offer =>
      <Choice key={itemKey(offer)} offer={offer} now={now} refreshTime={() => setNow(Date.now())} />)}</div>
    {data && data.pages > 1 && <Pagination simple current={page + 1} pageSize={1} total={data.pages} showSizeChanger={false} onChange={p => setPage(p - 1)} />}
  </section>
}

function Choice({ offer, now, refreshTime }: { offer: Offer; now: number; refreshTime: () => void }) {
  const cart = useSyncExternalStore(cartStore.subscribe, cartStore.getSnapshot, cartStore.getSnapshot)
  const existing = cart.winterItems.find(item => itemKey(item) === itemKey(offer))
  const [quantity, setQuantity] = useState<number | null>(existing?.quantity ?? 1)
  const [notice, setNotice] = useState('')
  const rental = offer.kind === 'equipment'
  const past = Date.parse(offer.startAt) <= now
  const closed = past || offer.available <= 0
  const subtotal = offerSubtotal(offer, quantity)
  const unit = rental ? '件' : '人'
  const availability = past ? '开始时间已过' : closed ? (rental ? '暂无库存' : '已售罄') : `剩余 ${offer.available} ${rental ? '件' : '位'}`
  const replacing = rental && existing && (existing.startAt !== offer.startAt || existing.endAt !== offer.endAt)

  function add() {
    if (!quantity || !subtotal) return
    if (Date.parse(offer.startAt) <= Date.now()) return refreshTime()
    const added = cartStore.addWinter({ ...offer, quantity })
    setNotice(added ? '行程已更新' : '请核对营地，或检查套餐中是否已有该场次或装备')
  }

  return <article className="winter-choice">
    <div className="winter-info">
      <div>{offer.category}<span className={closed ? 'closed' : ''}>{availability}</span></div>
      <h3>{offer.name}</h3>
      <p><time dateTime={offer.startAt}>{formatOrderDate(offer.startAt)}</time> — <time dateTime={offer.endAt}>{formatOrderDate(offer.endAt)}</time></p>
    </div>
    <div className="winter-price">
      <PriceDisplay value={offer.price} /> / {unit}
      {rental && <p>每件押金 <PriceDisplay value={offer.deposit} /></p>}
    </div>
    <div className="winter-action">
      <div>
        <InputNumber aria-label={offer.name + '数量'} min={1} max={closed ? undefined : offer.available} precision={0}
          value={closed ? null : quantity} disabled={closed} onChange={value => { setQuantity(value); setNotice('') }} />
        <Button type="primary" disabled={closed || !subtotal} onClick={add}>
          {replacing ? '替换租期' : existing ? '更新行程' : '加入行程'}
        </Button>
      </div>
      {!closed && <p>{subtotal ? <>预估小计{rental && '（含押金）'} <PriceDisplay value={subtotal} /></> : '请输入有效数量'}</p>}
      {notice && <p role="status">{notice} · <Link to="/checkout">去结算</Link></p>}
    </div>
  </article>
}
