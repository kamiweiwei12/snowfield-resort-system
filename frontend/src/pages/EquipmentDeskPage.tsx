import { Alert, Button, Form, Grid, Input, Modal, Space, Table, Tag } from 'antd'
import { useCallback, useEffect, useState } from 'react'
import { Link } from 'react-router-dom'
import { AppError } from '../api/client'
import { assets, perform, rentals, repairs, type Action } from '../api/fulfillment'
import { StockPage } from './StockPage'
import { pickupBlock, repairWindow, returnActions } from '../app/fulfillmentRules'
import { formatOrderDate } from '../app/orderRules'
import { useAdminData } from '../app/useAdminData'
import { ErrorAlert } from '../components/feedback/ErrorAlert'
import type { DamageRequest, DeskAsset, DeskRental, DeskRepair, PageResponse } from '../types/api'
import { ManagementHeading } from './AdminData'

const views = { rentals: '租赁取还', assets: '单件资产', maintenance: '维修记录', models: '型号库存' }
type View = keyof typeof views
type Row = DeskRental | DeskAsset | DeskRepair
const labels = { pickup: '取件', return: '正常归还', damage: '报损归还', maintenance: '登记维修', complete: '完成维修' }
const statuses = {
  RESERVED: '已预订', PICKED_UP: '已取件', OVERDUE: '已逾期', RETURNED: '已归还', CANCELLED: '已取消',
  AVAILABLE: '可用', RENTED: '出租中', MAINTENANCE: '维修中', RETIRED: '已退役',
  OPEN: '待维修', IN_PROGRESS: '维修中', COMPLETED: '已完成',
}

export function EquipmentDeskPage({ view }: { view: View }) {
  return <>
    <nav className="capacity-controls" aria-label="装备管理">{Object.entries(views).map(([key, label]) =>
      <Link key={key} to={'/admin/equipment/' + key} aria-current={view === key ? 'page' : undefined}>{label}</Link>)}</nav>
    {view === 'models' ? <StockPage />
      : <Desk key={view} view={view} />}
  </>
}

function Desk({ view }: { view: Exclude<View, 'models'> }) {
  const compact = !Grid.useBreakpoint().lg
  const [filter, setFilter] = useState('')
  const [query, setQuery] = useState('')
  const [page, setPage] = useState(0)
  const [action, setAction] = useState<Action>()
  const [notice, setNotice] = useState('')
  const [now, setNow] = useState(Date.now)
  useEffect(() => {
    const timer = window.setInterval(() => setNow(Date.now()), 10000)
    return () => window.clearInterval(timer)
  }, [])
  const load = useCallback((): Promise<PageResponse<Row>> => {
    const value = query || undefined
    if (view === 'rentals') return rentals(page, value)
    return view === 'assets' ? assets(page, value) : repairs(page, value)
  }, [page, query, view])
  const { data, feedback, reload } = useAdminData(load)
  const placeholder = view === 'rentals' ? '完整订单号' : '完整资产编码'

  function controls(row: Row) {
    if ('orderNo' in row) {
      if (row.status === 'RESERVED') {
        const reason = pickupBlock(row, now)
        return reason || <Button type="primary" onClick={() => setAction({ type: 'pickup', row })}>取件</Button>
      }
      return <Space wrap>{returnActions(row).map(type =>
        <Button key={type} danger={type === 'damage'} onClick={() => setAction({ type, row })}>{labels[type]}</Button>)}</Space>
    }
    if ('startAt' in row) return (row.status === 'OPEN' || row.status === 'IN_PROGRESS') &&
      <Button onClick={() => setAction({ type: 'complete', row })}>完成维修</Button>
    return row.status !== 'RETIRED' && <Button onClick={() => setAction({ type: 'maintenance', row })}>登记维修</Button>
  }

  return <main>
    <ManagementHeading title={views[view]}>
      <form onSubmit={event => {
        event.preventDefault()
        setQuery(filter.trim())
        setPage(0)
        setNotice('')
        reload()
      }}>
        <Space wrap>
          <Input allowClear maxLength={64} aria-label={placeholder} placeholder={placeholder} value={filter}
            onChange={event => setFilter(event.target.value)} />
          <Button htmlType="submit" type="primary">查询</Button>
          <Button onClick={() => { setFilter(''); setQuery(''); setPage(0); setNotice(''); reload() }}>显示全部</Button>
        </Space>
      </form>
    </ManagementHeading>
    {notice && <Alert type="success" showIcon title={notice} />}
    {feedback ?? <Table<Row> rowKey="id" scroll={compact ? undefined : { x: 830 }} dataSource={data?.content}
      locale={{ emptyText: '没有符合条件的记录' }}
      pagination={{ current: page + 1, total: data?.totalElements, pageSize: 20, showSizeChanger: false, onChange: current => setPage(current - 1) }}
      columns={compact ? [{
        title: views[view] + '明细',
        render: (_, row) => <div className="desk-record">
          <div><strong>{row.modelName} · #{row.id}</strong> <Tag>{statuses[row.status]}</Tag></div>
          {'orderNo' in row ? <>
            <Link to={'/admin/orders/' + row.orderId}>{row.orderNo}</Link>
            <div>{row.quantity} 件 · {row.assetLabels || (row.trackingMode === 'BULK' ? '批量' : '待分配')}</div>
          </> : <div>资产编码 {row.assetCode}</div>}
          {'startAt' in row && <div>{formatOrderDate(row.startAt)} 至 {formatOrderDate(row.endAt)}</div>}
          {'description' in row && <div>{row.description} {row.cost && ' · ¥' + row.cost}</div>}
          {controls(row)}
        </div>,
      }] : [
        { title: '型号 / 记录编号', render: (_, row) => <>{row.modelName}<br />#{row.id}</> },
        { title: view === 'rentals' ? '订单 / 装备' : '资产编码', render: (_, row) => 'orderNo' in row ?
          <><Link to={'/admin/orders/' + row.orderId}>{row.orderNo}</Link><br />{row.quantity} 件 · {row.assetLabels || (row.trackingMode === 'BULK' ? '批量' : '待分配')}</> : row.assetCode },
        { title: '状态', render: (_, row) => <Tag color={row.status === 'OVERDUE' ? 'red' : 'blue'}>{statuses[row.status]}</Tag> },
        { title: '时段与说明', hidden: view === 'assets', render: (_, row) => 'startAt' in row &&
          <>{formatOrderDate(row.startAt)} 至 {formatOrderDate(row.endAt)}
            {'assetCode' in row && <p>{row.description} {row.cost && ' · ¥' + row.cost}</p>}</> },
        { title: '操作', render: (_, row) => controls(row) },
      ]} />}
    {action && <ActionDialog action={action} now={now} close={() => setAction(undefined)} done={() => {
      setNotice(action.row.modelName + ' #' + action.row.id + ' · ' + labels[action.type] + '成功')
      setAction(undefined)
      reload()
    }} />}
  </main>
}

type Period = { start: string; end: string }
function PeriodFields() {
  return <>
    <Form.Item label="开始（北京时间）" name="start" rules={[{ required: true, message: '请选择开始时间' }]}><Input type="datetime-local" /></Form.Item>
    <Form.Item label="结束（北京时间）" name="end" rules={[{ required: true, message: '请选择结束时间' }]}><Input type="datetime-local" /></Form.Item>
  </>
}

function ActionDialog({ action, now, close, done }: { action: Action; now: number; close: () => void; done: () => void }) {
  const [form] = Form.useForm<Period & DamageRequest>()
  const [pending, setPending] = useState(false)
  const [error, setError] = useState<unknown>()
  const { row, type } = action
  const blocked = action.type === 'pickup' ? pickupBlock(action.row, now) : ''
  const shortage = type === 'pickup' && error instanceof AppError && error.code === 'INVENTORY_INSUFFICIENT'
  const detail = type === 'maintenance' || type === 'damage'
  async function submit(values: Period & DamageRequest) {
    if (pending || shortage || (action.type === 'pickup' && pickupBlock(action.row, Date.now()))) return
    const period = type === 'maintenance' ? repairWindow(values.start, values.end) : undefined
    if (period === null) return form.setFields([{ name: 'end', errors: ['结束时间须晚于开始时间'] }])
    setPending(true)
    setError(undefined)
    try {
      await perform(action, detail ? { ...period, description: values.description.trim(), cost: values.cost || undefined } : undefined)
      done()
    } catch (caught) {
      setError(caught)
      setPending(false)
    }
  }
  return <Modal open title={'确认' + labels[type]} okText={labels[type]} cancelText="取消" confirmLoading={pending}
    okButtonProps={{ danger: type === 'damage', disabled: !!blocked || shortage }} onOk={form.submit} onCancel={() => { if (!pending) close() }}>
    <p>{row.modelName} · #{row.id} · {'assetCode' in row ? row.assetCode : row.orderNo + ' · ' + row.quantity + ' 件 ' + (row.assetLabels ?? '')}</p>
    {type === 'damage' && <Alert type="warning" showIcon title="本次归还的全部资产将分别登记 7 天维修，费用按每件记录。" />}
    <Form form={form} layout="vertical" onFinish={submit} disabled={pending}>
      {type === 'maintenance' && <PeriodFields />}
      {detail && <>
        <Form.Item label="维修说明" name="description" rules={[{ required: true, whitespace: true, message: '请填写说明' }]}>
          <Input.TextArea maxLength={500} showCount />
        </Form.Item>
        <Form.Item label="单件费用（元，选填）" name="cost" rules={[{ pattern: /^\d{1,10}(\.\d{1,2})?$/, message: '请输入非负金额，最多两位小数' }]}>
          <Input inputMode="decimal" />
        </Form.Item>
      </>}
    </Form>
    {blocked && <Alert type="warning" showIcon title={blocked} />}
    {shortage ? <Alert type="warning" showIcon title="可发装备不足，预订已保留"
      description="请核对未归还的装备和维修记录。待装备可用后，在租期内重新查询并取件。" />
      : error ? <><ErrorAlert error={error} /><p>如网络中断，请关闭弹窗并重新查询状态后再操作。</p></> : null}
  </Modal>
}
