import { SearchOutlined } from '@ant-design/icons'
import { Button, Card, Form, Input, Select, Table, Typography } from 'antd'
import { useCallback, useState } from 'react'
import { Link, useNavigate } from 'react-router-dom'
import { searchOrders } from '../api/admin'
import { OrderStatusTag } from '../components/order/OrderStatusTag'
import type { OrderStatus, OrderSummaryResponse } from '../types/api'
import { useAdminData } from '../app/useAdminData'
import { formatOrderDate, validOrderId } from '../app/orderRules'

export function AdminOrdersPage() {
  const navigate = useNavigate()
  const [filter, setFilter] = useState<{ orderNo?: string; status?: OrderStatus }>({})
  const [page, setPage] = useState(0)
  const { data, feedback } = useAdminData(useCallback(() => searchOrders(page, filter.orderNo, filter.status), [filter, page]))
  const statuses: OrderStatus[] = ['PENDING_PAYMENT', 'CONFIRMED', 'IN_USE', 'COMPLETED', 'CANCELLED', 'EXPIRED']
  return (
    <main className="route-page route-page-admin">
      <Typography.Title level={2}>订单管理</Typography.Title>
      <Card className="route-card">
        <Form layout="inline" className="admin-filters" onFinish={values => {
          setFilter({ orderNo: values.orderNo?.trim() || undefined, status: values.status })
          setPage(0)
        }}>
          <Form.Item name="orderNo" label="订单号"><Input allowClear maxLength={64} placeholder="完整订单号" /></Form.Item>
          <Form.Item name="status" label="状态">
            <Select style={{ width: 156 }} allowClear placeholder="全部状态"
              options={statuses.map(status => ({ value: status, label: <OrderStatusTag status={status} /> }))} />
          </Form.Item>
          <Button type="primary" htmlType="submit" icon={<SearchOutlined />}>查询</Button>
        </Form>
        {feedback ?? <Table<OrderSummaryResponse> rowKey="id" scroll={{ x: 720 }} dataSource={data?.content}
          locale={{ emptyText: '没有匹配的订单' }}
          pagination={{ current: page + 1, total: data?.totalElements, pageSize: 20, showSizeChanger: false, onChange: next => setPage(next - 1) }}
          columns={[
            { title: '订单号', render: (_, row) => <Link to={`/admin/orders/${row.id}`}>{row.orderNo}</Link> },
            { title: '状态', render: (_, row) => <OrderStatusTag status={row.status} /> },
            { title: '金额', align: 'right', render: (_, row) => '¥' + row.totalAmount },
            { title: '下单时间', render: (_, row) => formatOrderDate(row.createdAt) },
            { title: '操作', render: (_, row) => <Link to={`/admin/orders/${row.id}`}>查看详情</Link> },
          ]} />}
      </Card>
      <Card className="route-card" style={{ marginTop: 20 }} title="按订单 ID 查询">
        <Form layout="vertical" onFinish={({ orderId }) => navigate(`/admin/orders/${orderId.trim()}`)}>
          <Form.Item name="orderId" label="订单 ID" extra="输入订单详情链接末尾的数字，与订单号不同。"
            rules={[{ validator: (_, value) => validOrderId(value?.trim() ?? '') ? Promise.resolve() : Promise.reject(new Error('请输入有效的正整数订单 ID')) }]}>
            <Input inputMode="numeric" allowClear placeholder="例如 123" />
          </Form.Item>
          <Button type="primary" icon={<SearchOutlined />} htmlType="submit">查看订单</Button>
        </Form>
      </Card>
    </main>
  )
}
