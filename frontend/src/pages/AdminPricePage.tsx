import { Alert, Button, Card, Form, Input, InputNumber, Modal, Select, Switch, Tabs, Table, Tag } from 'antd'
import { useCallback, useState } from 'react'
import { listPrices, resourceTypes, savePrice } from '../api/admin'
import { ErrorAlert } from '../components/feedback/ErrorAlert'
import type { PriceRule, PriceRuleInput, ResourceTypeResponse } from '../types/api'
import { useAdminData } from '../app/useAdminData'
import { AdminPackages } from './AdminPackages'
import { CampgroundPanel } from './AdminData'

const kinds = { WEEKEND: '周末', SEASON: '季节', HOLIDAY: '节假日', SPECIAL_DATE: '指定日期', MANUAL_OVERRIDE: '手动调整' }
const operations = { FIXED: '固定价', ADDITION: '加价', MULTIPLIER: '倍数' }
const modes = { OVERNIGHT: '过夜', DAY_PASS: '日营' }
const options = (names: Record<string, string>) => Object.entries(names).map(([value, label]) => ({ value, label }))
const weekdayOptions = Array.from('一二三四五六日', (label, i) => ({ label: '周' + label, value: i + 1 }))
const required = [{ required: true, message: '请填写此项' }]

export function AdminPricePage() {
  return <CampgroundPanel title="价格规则">{id => <Tabs items={[
    { key: 'lodging', label: '住宿日期价', children: <Prices camp={id} /> },
    { key: 'packages', label: '住滑套餐', children: <AdminPackages camp={id} /> },
  ]} />}</CampgroundPanel>
}

function Prices({ camp }: { camp: string }) {
  const [page, setPage] = useState(0)
  const [editing, setEditing] = useState<PriceRule | 'new'>()
  const { data, feedback, reload } = useAdminData(useCallback(() => listPrices(camp, page), [camp, page]))
  const types = useAdminData(useCallback(() => resourceTypes(camp), [camp]))
  function typeName(id?: string | null) {
    return id ? types.data?.find(type => type.id === id)?.name ?? '类型 #' + id : '全部类型'
  }
  return <Card title="住宿定价" extra={<Button type="primary" disabled={!types.data} onClick={() => setEditing('new')}>新增规则</Button>}>
    <p>符合条件的规则中，优先级数值最大的生效。调价只影响后续报价和下单，历史成交价不变。</p>
    {types.feedback}
    {feedback ?? <Table<PriceRule> rowKey="id" dataSource={data?.content} scroll={{ x: 910 }}
      locale={{ emptyText: '尚无规则，按基础价报价' }}
      pagination={{ current: page + 1, pageSize: 20, total: data?.totalElements, showSizeChanger: false, onChange: next => setPage(next - 1) }}
      columns={[
        { title: '规则', render: (_, r) => <>{kinds[r.ruleType]} · #{r.id}<br />{r.description}</> },
        { title: '适用范围', render: (_, r) => <>{typeName(r.resourceTypeId)}<br />{r.stayMode ? modes[r.stayMode] : '全部模式'}</> },
        { title: '有效期', render: (_, r) => <>{r.validFrom} 至 {r.validTo}<br />{r.weekdays.map(day => weekdayOptions[day - 1].label).join(' ')} {r.dates.length ? '指定 ' + r.dates.length + ' 天' : ''}</> },
        { title: '计价', render: (_, r) => operations[r.operation] + ' ' + (r.operation === 'MULTIPLIER' ? '×' : '¥') + r.value },
        { title: '优先级', dataIndex: 'priority' },
        { title: '状态', render: (_, r) => r.enabled ? <Tag color="green">启用</Tag> : <Tag>停用</Tag> },
        { title: '操作', render: (_, r) => <Button disabled={!types.data} onClick={() => setEditing(r)}>编辑</Button> },
      ]} />}
    {editing && types.data && <RuleEditor camp={camp} types={types.data} rule={editing === 'new' ? undefined : editing}
      close={() => setEditing(undefined)} saved={() => { setEditing(undefined); reload() }} />}
  </Card>
}

function RuleEditor({ camp, types, rule, close, saved }: {
  camp: string; types: ResourceTypeResponse[]; rule?: PriceRule; close: () => void; saved: () => void
}) {
  const [form] = Form.useForm<PriceRuleInput>()
  const [saving, setSaving] = useState(false)
  const [error, setError] = useState<unknown>()
  const selected = Form.useWatch('resourceTypeId', form)
  const supported = types.find(type => type.id === selected)?.stayModes
  async function submit(values: PriceRuleInput) {
    if (saving) return
    setSaving(true)
    setError(undefined)
    try {
      await savePrice({ ...values, campgroundId: camp, dates: values.dates ?? [], weekdays: values.weekdays ?? [] }, rule?.id)
      saved()
    } catch (err) {
      setError(err)
    } finally {
      setSaving(false)
    }
  }
  return <Modal open width={720} title={rule ? '编辑价格规则 #' + rule.id : '新增价格规则'}
    okText="保存规则" cancelText="取消" onCancel={() => !saving && close()} confirmLoading={saving} onOk={() => form.submit()}>
    <Form form={form} layout="vertical" onFinish={submit} initialValues={rule ?? {
      enabled: true, operation: 'FIXED', ruleType: 'MANUAL_OVERRIDE', priority: 10, weekdays: [], dates: [],
    }}>
      <div className="price-fields">
        <Form.Item name="resourceTypeId" label="资源类型">
          <Select allowClear placeholder="全部类型" options={types.map(t => ({ value: t.id, label: t.name }))}
            onChange={() => form.setFieldValue('stayMode', undefined)} />
        </Form.Item>
        <Form.Item name="stayMode" label="住宿模式">
          <Select allowClear placeholder="全部支持的模式" options={options(modes).filter(o => !supported || supported.some(mode => mode === o.value))} />
        </Form.Item>
        <Form.Item name="ruleType" label="规则分类" rules={required}><Select options={options(kinds)} /></Form.Item>
        <Form.Item name="operation" label="计价方式" rules={required}><Select options={options(operations)} /></Form.Item>
        <Form.Item name="value" label="金额（元）或倍数" rules={[...required, { pattern: /^[0-9]{1,10}([.][0-9]{1,2})?$/, message: '非负数，最多两位小数' }]}>
          <Input inputMode="decimal" placeholder="例如 1280.00 或 1.20" />
        </Form.Item>
        <Form.Item name="priority" label="优先级" rules={required}><InputNumber min={-2147483648} max={2147483647} precision={0} /></Form.Item>
        <Form.Item name="validFrom" label="开始日期" rules={required}><Input type="date" /></Form.Item>
        <Form.Item name="validTo" label="结束日期（含）" dependencies={['validFrom']} rules={[...required, {
          validator: (_, date) => date < form.getFieldValue('validFrom') ? Promise.reject(new Error('结束日期早于开始日期')) : Promise.resolve(),
        }]}><Input type="date" /></Form.Item>
      </div>
      <Form.Item name="weekdays" label="限制星期"><Select mode="multiple" allowClear placeholder="不限星期" options={weekdayOptions} /></Form.Item>
      <Form.Item name="dates" label="指定日期" extra="输入 YYYY-MM-DD 后回车，可添加多个。日期与星期同时填写时须同时满足。"
        rules={[{ type: 'array', defaultField: { type: 'string', pattern: /^\d{4}-\d{2}-\d{2}$/, message: '日期格式应为 YYYY-MM-DD' } }]}>
        <Select mode="tags" allowClear placeholder="不限指定日期" tokenSeparators={[',', '，']} />
      </Form.Item>
      <Form.Item name="description" label="说明"><Input maxLength={255} /></Form.Item>
      <Form.Item name="enabled" label="启用" valuePropName="checked"><Switch /></Form.Item>
      <Alert showIcon type="info" title="分类仅用于标识。周末规则请明确选择星期，留空将匹配有效期内的每一天。" />
      {error ? <ErrorAlert error={error} /> : null}
    </Form>
  </Modal>
}
