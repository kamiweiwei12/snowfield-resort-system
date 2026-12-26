import {
  AppstoreOutlined,
  BarChartOutlined,
  CalendarOutlined,
  DashboardOutlined,
  DollarOutlined,
  SafetyCertificateOutlined,
  ShoppingOutlined,
  ToolOutlined,
  MenuOutlined,
  LogoutOutlined,
} from '@ant-design/icons'
import { Button, Drawer, Layout } from 'antd'
import { useState, useSyncExternalStore } from 'react'
import { Link, NavLink, Outlet, useLocation, useNavigate } from 'react-router-dom'
import { authStore } from '../state/authStore'

import { Brand } from './SiteLayout'
import '../styles/admin.css'

const { Header, Sider, Content } = Layout

const adminItems = [
  { key: '/admin', icon: <DashboardOutlined />, label: '仪表盘' },
  { key: '/admin/orders', icon: <ShoppingOutlined />, label: '订单管理' },
  { key: '/admin/resources', icon: <AppstoreOutlined />, label: '住宿资源' },
  { key: '/admin/price-rules', icon: <DollarOutlined />, label: '价格管理' },
  { key: '/admin/ski-sessions', icon: <CalendarOutlined />, label: '冬季余量' },
  { key: '/admin/equipment/rentals', icon: <ToolOutlined />, label: '装备管理' },
  { key: '/admin/verify', icon: <SafetyCertificateOutlined />, label: '核销工作台' },
  { key: '/admin/statistics', icon: <BarChartOutlined />, label: '统计分析' },
]

export function AdminLayout() {
  const [open, setOpen] = useState(false)
  const { pathname } = useLocation()
  const navigation = <nav className="ops-nav" aria-label="运营导航">
    {adminItems.map(item => <NavLink key={item.key} to={(item.key === '/admin/ski-sessions' && pathname === '/admin/lift-slots') ||
      (item.key === '/admin/equipment/rentals' && pathname.startsWith('/admin/equipment/')) ? pathname : item.key} end={item.key === '/admin'} onClick={() => setOpen(false)}>
      {item.icon}{item.label}
    </NavLink>)}
  </nav>
  const navigate = useNavigate()
  const auth = useSyncExternalStore(authStore.subscribe, authStore.getSnapshot, authStore.getSnapshot)

  function logout() {
    authStore.logout()
    navigate('/admin/login', { replace: true })
  }

  return (
    <Layout className="admin-shell">
      <Sider className="admin-sidebar" width={224}>
        <Brand />
        {navigation}
        <div className="ops-landscape" aria-hidden="true" />
      </Sider>
      <Drawer title="运营导航" placement="left" size={280} open={open} onClose={() => setOpen(false)}
        styles={{ body: { padding: 0, background: '#17313b' } }}>{navigation}</Drawer>
      <Layout>
        <Header className="admin-header">
          <Button type="text" className="ops-toggle" aria-label="打开运营导航" aria-expanded={open} icon={<MenuOutlined />} onClick={() => setOpen(true)} />
          <strong>雪野营地 <span> / 运营管理</span></strong>
          <Link to="/">用户端</Link>
          <span className="ops-user">{auth.user?.displayName}</span>
          <Button type="text" icon={<LogoutOutlined />} onClick={logout}>退出</Button>
        </Header>
        <Content className="admin-content"><Outlet /></Content>
      </Layout>
    </Layout>
  )
}
