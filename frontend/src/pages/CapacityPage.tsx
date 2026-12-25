import { Button, Card, Empty, Input, Pagination } from 'antd'
import { useCallback, useState } from 'react'
import { Link, NavLink } from 'react-router-dom'
import { availableSessions } from '../api/winter'
import { formatOrderDate } from '../app/orderRules'
import { useAdminData } from '../app/useAdminData'
import { winterWindow } from '../app/winter'
import { CampgroundPanel } from './AdminData'

type Kind = 'ski' | 'lift'

export function CapacityPage({ kind }: { kind: Kind }) {
  const [date, setDate] = useState(() => new Date(Date.now() + 8 * 3600000).toISOString().slice(0, 10))
  const range = winterWindow(date)
  return <CampgroundPanel title="冬季余量">{campground =>
    <Card>
      <nav className="capacity-controls" aria-label="余量查询">
        <NavLink to="/admin/ski-sessions">滑雪票与课程</NavLink>
        <NavLink to="/admin/lift-slots">缆车时段</NavLink>
        <label>出行日期<Input type="date" value={date} onChange={event => setDate(event.target.value)} /></label>
      </nav>
      <p>仅显示北京时间当天开始、已开放且有余量的场次。数据为查询时的快照，最终名额以下单结果为准。</p>
      {range ? <Sessions key={kind + date} kind={kind} campground={campground} {...range} /> : <p role="status">请选择出行日期。</p>}
    </Card>}
  </CampgroundPanel>
}

function Sessions({ kind, campground, from, to }: { kind: Kind; campground: string; from: string; to: string }) {
  const [page, setPage] = useState(0)
  const { data, feedback, reload } = useAdminData(useCallback(() =>
    availableSessions(kind, campground, from, to, page), [kind, campground, from, to, page]))
  return feedback ?? <>
    <Button onClick={reload}>刷新余量</Button>
    {data?.content.length ? data.content.map(row => <article className="capacity-row" key={row.id}>
      <div><strong>{'liftName' in row ? row.liftName : row.productName}</strong>
        <div>{formatOrderDate(row.startAt)} 至 {formatOrderDate(row.endAt)}</div></div>
      <div>剩余 <strong>{row.remainingCapacity}</strong> / {row.capacity} 人</div>
    </article>) : <Empty description="当前页没有可售场次" />}
    {data && data.totalPages > 1 && <Pagination responsive current={page + 1} pageSize={12} total={data.totalElements}
      showSizeChanger={false} onChange={value => setPage(value - 1)} />}
    {page > 0 && !data?.content.length && <Button onClick={() => setPage(0)}>返回第一页</Button>}
  </>
}

export function AssetNoticePage() {
  return <main>
    <div className="management-heading"><h1>装备资产与维修</h1></div>
    <Card title="资产管理暂未开放">
      <p>当前版本可按租赁时段查询装备型号、可租数量、租金与押金。单件资产、取还和维修登记暂不可用。</p>
      <Link to="/admin/equipment/models">查询装备库存</Link>
    </Card>
  </main>
}
