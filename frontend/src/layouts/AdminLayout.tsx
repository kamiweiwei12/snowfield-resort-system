import {
  AppstoreOutlined,
  BarChartOutlined,
  CalendarOutlined,
  DashboardOutlined,
  DollarOutlined,
  SafetyCertificateOutlined,
  ShoppingOutlined,
  ToolOutlined,
} from '@ant-design/icons'
import { Breadcrumb, Button, Layout, Menu, Space, Tag, Typography } from 'antd'
import { useSyncExternalStore } from 'react'
import { Link, Outlet, useLocation, useNavigate } from 'react-router-dom'
import { authStore } from '../state/authStore'

const { Header, Sider, Content } = Layout

const adminItems = [
  { key: '/admin', icon: <DashboardOutlined />, label: <Link to="/admin">仪表盘</Link> },
  { key: '/admin/orders', icon: <ShoppingOutlined />, label: <Link to="/admin/orders">订单管理</Link> },
  { key: '/admin/resources', icon: <AppstoreOutlined />, label: <Link to="/admin/resources">资源管理</Link> },
  { key: '/admin/price-rules', icon: <DollarOutlined />, label: <Link to="/admin/price-rules">价格管理</Link> },
  { key: '/admin/ski-sessions', icon: <CalendarOutlined />, label: <Link to="/admin/ski-sessions">冬季容量</Link> },
  { key: '/admin/equipment', icon: <ToolOutlined />, label: <Link to="/admin/equipment/rentals">装备管理</Link> },
  { key: '/admin/verify', icon: <SafetyCertificateOutlined />, label: <Link to="/admin/verify">核销工作台</Link> },
  { key: '/admin/statistics', icon: <BarChartOutlined />, label: <Link to="/admin/statistics">统计分析</Link> },
]

function selectedAdminPath(pathname: string) {
  return adminItems.findLast((item) => pathname.startsWith(item.key))?.key ?? '/admin'
}

export function AdminLayout() {
  const location = useLocation()
  const navigate = useNavigate()
  const auth = useSyncExternalStore(authStore.subscribe, authStore.getSnapshot, authStore.getSnapshot)

  function logout() {
    authStore.logout()
    navigate('/admin/login', { replace: true })
  }

  return (
    <Layout className="admin-shell">
      <Sider className="admin-sidebar" breakpoint="lg" collapsedWidth={72} width={232}>
        <Link className="admin-brand" to="/admin">SNOWFIELD</Link>
        <Menu theme="dark" mode="inline" selectedKeys={[selectedAdminPath(location.pathname)]} items={adminItems} />
      </Sider>
      <Layout>
        <Header className="admin-header">
          <div>
            <Breadcrumb items={[{ title: '管理端' }, { title: '运营工作台' }]} />
            <Typography.Title level={4}>Snowfield Resort 运营管理</Typography.Title>
          </div>
          <Space>
            <Typography.Text>{auth.user?.displayName}</Typography.Text>
            <Tag color="blue">ADMIN</Tag>
            <Button type="text" onClick={logout}>退出</Button>
          </Space>
        </Header>
        <Content className="admin-content"><Outlet /></Content>
      </Layout>
    </Layout>
  )
}
