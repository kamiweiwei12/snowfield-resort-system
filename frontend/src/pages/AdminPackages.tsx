import { Alert, Button, Card, Form, Grid, Input, InputNumber, Modal, Switch, Table, Tag } from 'antd'
import { useCallback, useState } from 'react'
import { listPackages, updatePackage } from '../api/admin'
import { AppError } from '../api/client'
import { useAdminData } from '../app/useAdminData'
import { ErrorAlert } from '../components/feedback/ErrorAlert'
import type { AdminPackage } from '../types/api'

const percent = (row: AdminPackage) => Math.round(Number(row.pricingValue) * 100)

export function AdminPackages({ camp }: { camp: string }) {
  const compact = !Grid.useBreakpoint().md
  const [page, setPage] = useState(0)
  const [editing, setEditing] = useState<AdminPackage>()
  const [notice, setNotice] = useState('')
  const { data, feedback, reload } = useAdminData(useCallback(() => listPackages(camp, page), [camp, page]))
  function refresh() {
    setEditing(undefined)
    reload()
  }
  return <Card title="双人住滑套餐" extra={<Button onClick={() => { setNotice(''); reload() }}>刷新</Button>}>
    <p>上架后，顾客只能选择有效期内的住宿日期。修改不影响已成交订单。</p>
    {notice && <Alert type="success" showIcon title={notice} />}
    {feedback ?? <Table<AdminPackage> rowKey="id" dataSource={data?.content} scroll={compact ? undefined : { x: 640 }}
      locale={{ emptyText: '该营地暂无住滑套餐' }}
      pagination={{ current: page + 1, pageSize: 20, total: data?.totalElements, showSizeChanger: false,
        onChange: next => { setPage(next - 1); setNotice('') } }}
      columns={[
        { title: '套餐', width: compact ? undefined : 178, render: (_, r) => <>{r.name} · {r.stayNights} 晚<br />
          {r.enabled ? <Tag color="green">已上架</Tag> : <Tag>已下架</Tag>}{r.code}
          {compact && <><br />省 {percent(r)}%<br />{r.validFrom} 至 {r.validTo}</>}</> },
        { title: '优惠', hidden: compact, render: (_, r) => '省 ' + percent(r) + '%' },
        { title: '有效期', hidden: compact, render: (_, r) => r.validFrom + ' 至 ' + r.validTo },
        { title: '操作', fixed: 'right', width: 86, render: (_, r) =>
          <Button aria-label={'编辑' + r.name} onClick={() => { setNotice(''); setEditing(r) }}>编辑</Button> },
      ]} />}
    <h3>多日优惠 · 只读</h3>
    <p>同一房间连住或同款日票连续购买，2 天九五折，3–4 天九折，5–6 天八五折，7 天起八折。</p>
    <p>套餐与多日优惠取更省的一项，押金不参与优惠。</p>
    {editing && <PackageEditor row={editing} close={() => setEditing(undefined)} refresh={refresh}
      saved={() => { setNotice(editing.name + '已保存'); refresh() }} />}
  </Card>
}

type Values = { discount: number; validFrom: string; validTo: string; enabled: boolean }

function PackageEditor({ row, close, refresh, saved }: {
  row: AdminPackage; close: () => void; refresh: () => void; saved: () => void
}) {
  const [form] = Form.useForm<Values>()
  const [saving, setSaving] = useState(false)
  const [error, setError] = useState<unknown>()
  const stale = error instanceof AppError && error.code === 'PRICE_CHANGED'
  async function submit({ discount, validFrom, validTo, enabled }: Values) {
    if (saving || stale) return
    setSaving(true)
    setError(undefined)
    try {
      await updatePackage(row.id, { campgroundId: row.campgroundId, updatedAt: row.updatedAt,
        pricingValue: (discount / 100).toFixed(2), validFrom, validTo, enabled })
      saved()
    } catch (err) {
      setError(err)
    } finally {
      setSaving(false)
    }
  }
  return <Modal open title={'编辑 · ' + row.name} okText="保存套餐" cancelText="取消" confirmLoading={saving}
    okButtonProps={{ disabled: stale }} onCancel={() => !saving && close()} onOk={() => form.submit()}>
    <Form form={form} layout="vertical" onFinish={submit} initialValues={{ discount: percent(row),
      validFrom: row.validFrom, validTo: row.validTo, enabled: row.enabled }}>
      <Form.Item name="discount" label="减免比例（%）" extra="输入 10 表示省 10%，即九折。"
        rules={[{ required: true, type: 'integer', min: 0, max: 100, message: '请输入 0 到 100 的整数' }]}>
        <InputNumber />
      </Form.Item>
      <div className="price-fields">
        <Form.Item name="validFrom" label="生效日期" rules={[{ required: true, message: '请选择生效日期' }]}>
          <Input type="date" />
        </Form.Item>
        <Form.Item name="validTo" label="截止日期（含）" dependencies={['validFrom']}
          rules={[{ required: true, message: '请选择截止日期' }, ({ getFieldValue }) => ({
            async validator(_, end) {
              const start = getFieldValue('validFrom')
              if (start && end && Date.parse(end) - Date.parse(start) < (row.stayNights - 1) * 86400000) {
                throw new Error('有效期至少覆盖 ' + row.stayNights + ' 晚')
              }
            },
          })]}>
          <Input type="date" />
        </Form.Item>
      </div>
      <Form.Item name="enabled" label="上架销售" valuePropName="checked"><Switch /></Form.Item>
    </Form>
    {stale ? <Alert type="warning" title="套餐已被修改，请刷新列表后重新编辑。"
      action={<Button onClick={refresh}>刷新列表</Button>} /> : error ? <ErrorAlert error={error} /> : null}
  </Modal>
}
