import { Alert, Button, Card, Empty, Input, InputNumber, Pagination, Select, Space, Tag, Typography } from 'antd'
import { useCallback, useEffect, useState, useSyncExternalStore } from 'react'
import { Link } from 'react-router-dom'
import { getCampgrounds } from '../api/catalog'
import { offers } from '../api/winter'
import { addDays } from '../app/staySearch'
import { formatOrderDate } from '../app/orderRules'
import { useAdminData } from '../app/useAdminData'
import { itemKey, type Offer, type WinterKind } from '../app/winter'
import { PriceDisplay } from '../components/booking/PriceDisplay'
import { cartCamp, cartStore } from '../state/cartStore'

const tabs = {
  ski: ['滑雪票与课程', '/ski'],
  lift: ['缆车预约', '/ski/lifts'],
  equipment: ['装备租赁', '/ski/rental'],
}

export function WinterPage({ kind }: { kind: WinterKind }) {
  const cart = useSyncExternalStore(cartStore.subscribe, cartStore.getSnapshot, cartStore.getSnapshot)
  const camps = useAdminData(getCampgrounds)
  const [camp, setCamp] = useState<string>()
  const selected = camp ?? cartCamp(cart) ?? camps.data?.[0]?.id
  const [date, setDate] = useState(() => new Date(Date.now() + 8 * 3600000).toISOString().slice(0, 10))
  const [until, setUntil] = useState(date)
  const [start, setStart] = useState('09:00')
  const [end, setEnd] = useState('17:00')
  const rental = kind === 'equipment'
  const from = date + 'T' + (rental ? start : '00:00') + ':00+08:00'
  const to = rental ? until + 'T' + end + ':00+08:00'
    : Number.isFinite(Date.parse(from)) ? new Date(Date.parse(from) + 86400000).toISOString() : ''
  const valid = Date.parse(to) > Date.parse(from)
  const conflict = cartCamp(cart) && selected !== cartCamp(cart)
  return <main className="route-page winter-page">
    <Typography.Text className="route-eyebrow">SNOWFIELD · WINTER</Typography.Text>
    <Typography.Title>{tabs[kind][0]}</Typography.Title>
    <Space wrap>{Object.entries(tabs).map(([key, [name, url]]) =>
      <Link key={key} to={url}><Button type={kind === key ? 'primary' : 'default'}>{name}</Button></Link>)}
      <Link to={`/packages?campgroundId=${selected ?? ''}&arrivalDate=${date}`}>双人住滑套餐</Link>
      <Link to="/checkout">查看行程（{cart.lodgingItems.length + cart.winterItems.length + cart.packages.length}）</Link>
    </Space>
    <Card>
      <Space wrap align="end">
        <label>营地<Select style={{ minWidth: 200 }} value={selected} onChange={setCamp}
          options={camps.data?.map(c => ({ label: c.name, value: c.id }))} /></label>
        <label>{rental ? '取件日期' : '出行日期'}<Input type="date" value={date} onChange={e => {
          setDate(e.target.value)
          if (until === date || until < e.target.value) setUntil(e.target.value)
        }} /></label>
        {rental && <>
          <label>取件时间<Input type="time" value={start} onChange={e => setStart(e.target.value)} /></label>
          <label>归还日期<Input type="date" value={until} min={date} onChange={e => setUntil(e.target.value)} /></label>
          <label>归还时间<Input type="time" value={end} onChange={e => setEnd(e.target.value)} /></label>
        </>}
      </Space>
      <p>北京时间 · {rental ? '按件、按次计费，押金计入订单总额。每个型号只能选择一个租期。' : '显示当日开始的场次。滑雪票与缆车需分别预约。'}</p>
      {kind === 'ski' && <>
        <p>同款日票连续 2 天九五折，3–4 天九折，5–6 天八五折，7 天起八折。按连续购买的份数计算，课程除外。</p>
        <Space wrap>
          <Button disabled={!valid} onClick={() => setDate(addDays(date, 1))}>选下一天</Button>
          <Link to="/checkout">查看行程与实付金额</Link>
        </Space>
      </>}
    </Card>
    {camps.feedback ?? (!camps.data?.length ? <Empty description="暂无开放营地" />
      : !valid ? <Alert type="warning" title="请选择有效日期，归还时间须晚于取件时间。" />
      : conflict ? <Alert type="warning" title="行程内已有其他营地的项目，请切回原营地或先处理已有行程。" />
      : selected && <OfferList key={[selected, kind, from, to].join('/')} kind={kind} camp={selected} from={from} to={to} />)}
  </main>
}

function OfferList({ kind, camp, from, to }: { kind: WinterKind; camp: string; from: string; to: string }) {
  const [page, setPage] = useState(0)
  const { data, feedback, reload } = useAdminData(useCallback(() => offers(kind, camp, from, to, page), [kind, camp, from, to, page]))
  return feedback ?? <section>
    <Space><Typography.Title level={3}>可选项目</Typography.Title><Button onClick={reload}>刷新余量</Button></Space>
    {!data?.rows.length && <Empty description="当前时段暂无项目，请尝试其他日期。" />}
    <div className="winter-list">{data?.rows.map(offer => <Choice key={itemKey(offer)} offer={offer} />)}</div>
    {data && data.pages > 1 && <Pagination simple current={page + 1} pageSize={1} total={data.pages} showSizeChanger={false} onChange={p => setPage(p - 1)} />}
  </section>
}

function Choice({ offer }: { offer: Offer }) {
  const cart = useSyncExternalStore(cartStore.subscribe, cartStore.getSnapshot, cartStore.getSnapshot)
  const existing = cart.winterItems.find(item => itemKey(item) === itemKey(offer))
  const [quantity, setQuantity] = useState<number | null>(existing?.quantity ?? 1)
  const [notice, setNotice] = useState('')
  const [now, setNow] = useState(Date.now)
  useEffect(() => {
    const timer = window.setInterval(() => setNow(Date.now()), 30000)
    return () => window.clearInterval(timer)
  }, [])
  const past = Date.parse(offer.startAt) <= now
  return <Card>
    <Tag color="cyan">{offer.category}</Tag>
    <Typography.Title level={4}>{offer.name}</Typography.Title>
    <p>{formatOrderDate(offer.startAt)} — {formatOrderDate(offer.endAt)}</p>
    <PriceDisplay value={offer.price} /> {offer.kind === 'equipment' ? ' / 件' : ' / 人'}
    {offer.kind === 'equipment' && <p>每件另计押金 ¥{offer.deposit}</p>}
    <p>{past ? '开始时间已过' : '剩余 ' + offer.available}</p>
    <Space wrap>
      <InputNumber aria-label={offer.name + '数量'} min={1} max={offer.available} precision={0} value={quantity}
        disabled={past || !offer.available} onChange={value => { setQuantity(value); setNotice('') }} />
      <Button type="primary" disabled={past || !quantity || quantity < 1 || quantity > offer.available}
        onClick={() => {
          if (!quantity) return
          if (Date.parse(offer.startAt) <= Date.now()) return setNow(Date.now())
          const added = cartStore.addWinter({ ...offer, quantity })
          setNotice(added ? '行程已更新' : '请核对营地，或检查套餐中是否已有该场次或装备')
        }}>{existing ? '更新行程' : '加入行程'}</Button>
    </Space>
    {notice && <p role="status">{notice} · <Link to="/checkout">去结算</Link></p>}
  </Card>
}
