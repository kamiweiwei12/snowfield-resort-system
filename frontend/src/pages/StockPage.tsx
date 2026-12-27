import { Button, Card, Form, Input, Table } from 'antd'
import { useCallback, useState } from 'react'
import { offers } from '../api/winter'
import { useAdminData } from '../app/useAdminData'
import { winterWindow } from '../app/winter'
import { CampgroundPanel } from './AdminData'

export function StockPage() {
  return <CampgroundPanel title="装备库存">{id => <Stock campground={id} />}</CampgroundPanel>
}

type Period = { start: string; end: string }
type Range = NonNullable<ReturnType<typeof winterWindow>>

function Stock({ campground }: { campground: string }) {
  const [form] = Form.useForm<Period>()
  const [range, setRange] = useState<Range>()
  function search(values: Period) {
    const [date, start] = values.start.split('T')
    const [until, end] = values.end.split('T')
    const period = winterWindow(date, { start, until, end })
    if (period) setRange(period)
    else form.setFields([{ name: 'end', errors: ['归还时间须晚于取件时间'] }])
  }

  return <Card title="按租赁时段查询" extra="北京时间">
    <Form layout="inline" className="admin-filters" form={form} onValuesChange={() => setRange(undefined)} onFinish={search}>
      <Form.Item name="start" label="取件" rules={[{ required: true, message: '请选择取件时间' }]}><Input type="datetime-local" /></Form.Item>
      <Form.Item name="end" label="归还" rules={[{ required: true, message: '请选择归还时间' }]}><Input type="datetime-local" /></Form.Item>
      <Button type="primary" htmlType="submit">查询可用量</Button>
    </Form>
    {range ? <StockResults campground={campground} range={range} /> : <p>选择取还时间，查看当前营地已启用型号的可租数量、租金和押金。</p>}
  </Card>
}

function StockResults({ campground, range }: { campground: string; range: Range }) {
  const { feedback, data } = useAdminData(useCallback(() =>
    offers('equipment', campground, range.from, range.to), [campground, range]))
  if (feedback) return feedback
  return <>
    {!!data?.rows.length && <p className="ops-scroll-tip">左右滑动查看租金和押金</p>}
    <Table rowKey="id" dataSource={data?.rows} scroll={{ x: 580 }} pagination={{ responsive: true, showSizeChanger: false }}
    locale={{ emptyText: '暂无启用的装备型号' }} columns={[
      { title: '型号', dataIndex: 'name' }, { title: '可租数量', dataIndex: 'available' },
      { title: '追踪方式', dataIndex: 'category' }, { title: '租金（元）', dataIndex: 'price', align: 'right' },
      { title: '押金（元）', dataIndex: 'deposit', align: 'right' },
    ]} />
  </>
}
