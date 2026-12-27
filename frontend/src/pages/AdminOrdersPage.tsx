import { SearchOutlined } from '@ant-design/icons'
import { Button, Card, Form, Input, Radio, Select, Table, Typography } from 'antd'
import { useCallback, useState } from 'react'
import { Link, useNavigate } from 'react-router-dom'
import { searchOrders } from '../api/admin'
import { OrderStatusTag } from '../components/order/OrderStatusTag'
import type { StayFilter, OrderStatus, OrderSummaryResponse } from '../types/api'
import { useAdminData } from '../app/useAdminData'
import { formatOrderDate, validOrderId } from '../app/orderRules'

export function AdminOrdersPage() {
  const [form] = Form.useForm()
  const navigate = useNavigate()
  const [filter, setFilter] = useState<{ orderNo?: string; status?: OrderStatus }>({})
  const [stay, setStay] = useState<StayFilter | 'ALL'>('ALL')
  const [page, setPage] = useState(0)
  const { data, feedback, reload } = useAdminData(useCallback(() => searchOrders(page, filter.orderNo, filter.status, stay === 'ALL' ? undefined : stay), [filter, page, stay]))
  const statuses: OrderStatus[] = ['PENDING_PAYMENT', 'CONFIRMED', 'IN_USE', 'COMPLETED', 'CANCELLED', 'EXPIRED']
  return (
    <main className="route-page route-page-admin">
      <div className="management-heading">
        <Typography.Title level={2}>订单管理</Typography.Title>
        <Button onClick={reload}>刷新订单</Button>
      </div>
      <Card className="route-card">
        <Radio.Group className="stay-queues" aria-label="住宿筛选" value={stay}
          onChange={event => { setStay(event.target.value); setPage(0) }}>
          <Radio.Button value="ALL">全部订单</Radio.Button>
          <Radio.Button value="ARRIVALS">今日待入住</Radio.Button>
          <Radio.Button value="IN_HOUSE">当前在住</Radio.Button>
          <Radio.Button value="DEPARTURES">今日待退房</Radio.Button>
        </Radio.Group>
        <Form form={form} layout="inline" className="admin-filters" onFinish={values => {
          setFilter({ orderNo: values.orderNo?.trim() || undefined, status: values.status })
          setPage(0)
        }}>
          <Form.Item name="orderNo" label="订单号"><Input allowClear maxLength={64} placeholder="完整订单号" /></Form.Item>
          <Form.Item name="status" label="状态">
            <Select className="ops-status" allowClear placeholder="全部状态"
              options={statuses.map(status => ({ value: status, label: <OrderStatusTag status={status} /> }))} />
          </Form.Item>
          <Button type="primary" htmlType="submit" icon={<SearchOutlined />}>查询</Button>
          <Button onClick={() => { form.resetFields(); setFilter({}); setStay('ALL'); setPage(0) }}>重置</Button>
        </Form>
        {!!data?.content.length && <p className="ops-scroll-tip">左右滑动查看金额、时间和操作</p>}
        {feedback ?? <Table<OrderSummaryResponse> rowKey="id" scroll={{ x: 720 }} dataSource={data?.content}
          locale={{ emptyText: '没有匹配的订单' }}
          pagination={{ responsive: true, showTotal: count => `共 ${count} 笔`, current: page + 1, total: data?.totalElements, pageSize: 20, showSizeChanger: false, onChange: next => setPage(next - 1) }}
          columns={[
            { title: '订单号', render: (_, row) => <Link to={`/admin/orders/${row.id}`}>{row.orderNo}</Link> },
            { title: '状态', render: (_, row) => <OrderStatusTag status={row.status} /> },
            { title: '金额', align: 'right', render: (_, row) => '¥' + row.totalAmount },
            { title: '下单时间', render: (_, row) => formatOrderDate(row.createdAt) },
            { title: '操作', render: (_, row) => <Link to={`/admin/orders/${row.id}`}>{stay === 'ALL' ? '查看详情' : '查看并办理'}</Link> },
          ]} />}
      </Card>
      <details className="ops-lookup"><summary>按订单 ID 查询</summary>
        <Form layout="vertical" onFinish={({ orderId }) => navigate(`/admin/orders/${orderId.trim()}`)}>
          <Form.Item name="orderId" label="订单 ID" extra="输入订单详情链接末尾的数字，与订单号不同。"
            rules={[{ validator: (_, value) => validOrderId(value?.trim() ?? '') ? Promise.resolve() : Promise.reject(new Error('请输入有效的正整数订单 ID')) }]}>
            <Input inputMode="numeric" allowClear placeholder="例如 123" />
          </Form.Item>
          <Button type="primary" icon={<SearchOutlined />} htmlType="submit">查看订单</Button>
        </Form>
      </details>
    </main>
  )
}
