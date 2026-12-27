import { Alert, Button, Card, Input, Tag } from 'antd'
import { useCallback, useState } from 'react'
import { Link, useLocation, useParams } from 'react-router-dom'
import { loadCalendar } from '../api/admin'
import { midnight, monthDays, onDay } from '../app/calendarRules'
import { formatOrderDate, validOrderId } from '../app/orderRules'
import { useAdminData } from '../app/useAdminData'
import { ManagementHeading } from './AdminData'

const labels = { HELD: '待支付', CONFIRMED: '已预订', IN_USE: '在住 / 在场', OPEN: '待维修', IN_PROGRESS: '维修中' }
const colors = { HELD: 'gold', CONFIRMED: 'blue', IN_USE: 'green', OPEN: 'red', IN_PROGRESS: 'red' }

export function AdminCalendarPage() {
  const { resourceUnitId = '' } = useParams()
  const location = useLocation()
  const [month, setMonth] = useState(() => new Date(Date.now() + 8 * 3600000).toISOString().slice(0, 7))
  return <main>
    <Link to="/admin/resources">← 返回资源管理</Link>
    <ManagementHeading title={`${location.state?.name || '资源 #' + resourceUnitId} · 房态日历`}>
      <Input aria-label="查询月份" type="month" value={month} min="1000-01" max="9999-12"
        onChange={event => { if (/^[1-9]\d{3}-(0[1-9]|1[0-2])$/.test(event.target.value)) setMonth(event.target.value) }} />
    </ManagementHeading>
    {validOrderId(resourceUnitId) ? <Month id={resourceUnitId} month={month} /> : <Alert type="error" title="无效资源 ID" />}
  </main>
}

function Month({ id, month }: { id: string; month: string }) {
  const days = monthDays(month)
  const start = midnight(days[0])
  const end = start + days.length * 86400000
  const startAt = new Date(start).toISOString()
  const endAt = new Date(end).toISOString()
  const { data, feedback, reload } = useAdminData(useCallback(() =>
    loadCalendar(id, startAt, endAt), [id, startAt, endAt]))
  const offset = (new Date(days[0]).getUTCDay() + 6) % 7
  return <Card title="占用与维修" extra={<Button onClick={reload}>刷新</Button>}>
    <p>北京时间 · 仅显示有效占用和维修记录。空白日期仍需核对运营状态和开放规则。</p>
    {feedback ?? <>
      <div className="calendar-scroll">
        <div className="room-month">
          {Array.from('一二三四五六日', day => <b key={day}>周{day}</b>)}
          {days.map((date, index) => <div key={date} style={index === 0 ? { gridColumnStart: offset + 1 } : undefined}>
            <strong>{index + 1}</strong>
            {data?.map((entry, i) => onDay(date, entry) && <a href={'#interval-' + i} key={i}>
              <Tag color={colors[entry.status]}>{labels[entry.status]}</Tag>
            </a>)}
          </div>)}
        </div>
      </div>
      {!data?.length && <p>本月没有占用或维修记录。</p>}
      {data?.map((entry, i) => <p key={i} id={'interval-' + i} className="calendar-event">
        <Tag color={colors[entry.status]}>{labels[entry.status]}</Tag>
        {entry.startAt ? formatOrderDate(entry.startAt) : '不限起点'} — {entry.endAt ? formatOrderDate(entry.endAt) : '不限终点'}
        {entry.orderId && <Link to={`/admin/orders/${entry.orderId}`}> 查看订单 #{entry.orderId}</Link>}
      </p>)}
    </>}
  </Card>
}
