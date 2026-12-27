import { Alert, Button, Card, Modal, Space, Table, Tag } from 'antd'
import { useCallback, useState } from 'react'
import { Link } from 'react-router-dom'
import { changeUnitStatus, listUnits } from '../api/admin'
import { AppError } from '../api/client'
import { ErrorAlert } from '../components/feedback/ErrorAlert'
import type { AdminUnit } from '../types/api'
import { useAdminData } from '../app/useAdminData'
import { CampgroundPanel } from './AdminData'

const labels = { ACTIVE: '启用', INACTIVE: '停用', MAINTENANCE: '维修', RETIRED: '已退役' }
const actions = ['ACTIVE', 'INACTIVE', 'MAINTENANCE'] as const

export function AdminResourcesPage() {
  return <CampgroundPanel title="住宿资源">{id => <Units camp={id} />}</CampgroundPanel>
}

function Units({ camp }: { camp: string }) {
  const [page, setPage] = useState(0)
  const { data, feedback, reload } = useAdminData(useCallback(() => listUnits(camp, page), [camp, page]))
  const [change, setChange] = useState<{ unit: AdminUnit; status: typeof actions[number] }>()
  const [error, setError] = useState<unknown>()
  const [saving, setSaving] = useState(false)
  async function save() {
    if (!change || saving) return
    setSaving(true)
    try {
      await changeUnitStatus(change.unit.id, change.status)
      setChange(undefined)
      reload()
    } catch (err) {
      setError(err)
    } finally {
      setSaving(false)
    }
  }

  return <Card title="资源清单" extra={<Button onClick={reload}>刷新资源</Button>}>
    {!!data?.content.length && <p className="ops-scroll-tip">左右滑动查看状态和房态日历</p>}
    {feedback ?? <Table<AdminUnit> dataSource={data?.content} rowKey="id" scroll={{ x: 820 }}
      pagination={{ responsive: true, showTotal: count => `共 ${count} 项`, current: page + 1, pageSize: 20, total: data?.totalElements, showSizeChanger: false, onChange: next => setPage(next - 1) }}
      columns={[
        { title: '资源', render: (_, row) => <strong>{row.name} · {row.code}</strong> },
        { title: '类型', dataIndex: 'typeName' },
        { title: '容量', render: (_, row) => row.capacity + ' 人' },
        { title: '运营状态', render: (_, row) => <Tag color={row.status === 'ACTIVE' ? 'green' : 'orange'}>{labels[row.status]}</Tag> },
        { title: '操作', render: (_, row) => <Space>
          <Link to={`/admin/resources/${row.id}/calendar`} state={{ name: row.name, status: labels[row.status] }}>房态日历</Link>
          {row.status !== 'RETIRED' && actions.filter(status => status !== row.status).map(status =>
            <Button size="small" key={status} onClick={() => { setChange({ unit: row, status }); setError(undefined) }}>{labels[status]}</Button>)}
        </Space> },
      ]} />}
    <Modal title="确认变更运营状态" open={!!change} onOk={save} okText="确认变更" cancelText="返回"
      confirmLoading={saving} onCancel={() => !saving && setChange(undefined)}>
      {change && <p>{change.unit.name}（{change.unit.code}）从{labels[change.unit.status]}改为{labels[change.status]}。</p>}
      <p>维修和停用将停止新预订。启用后仍受开放规则和维修区间限制。</p>
      {error instanceof AppError && error.code === 'BOOKING_CONFLICT'
        ? <Alert type="warning" title="已有当前或未来预订，请先查看房态日历。" />
        : error ? <ErrorAlert error={error} /> : null}
    </Modal>
  </Card>
}
