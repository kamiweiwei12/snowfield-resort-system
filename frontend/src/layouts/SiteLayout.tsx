import { ShoppingCartOutlined, UserOutlined } from '@ant-design/icons'
import { Badge, Button, Layout, Menu, Space, Typography } from 'antd'
import { useSyncExternalStore } from 'react'
import { Link, Outlet, useLocation } from 'react-router-dom'
import { authStore } from '../state/authStore'
import { cartStore } from '../state/cartStore'

const { Header, Content, Footer } = Layout

function currentSection(pathname: string) {
  if (pathname.startsWith('/stay')) return '/stay'
  if (pathname.startsWith('/ski')) return '/ski'
  if (pathname.startsWith('/me') || pathname.startsWith('/orders')) return '/me/orders'
  return pathname === '/' ? '/' : ''
}

export function SiteLayout() {
  const location = useLocation()
  const selected = currentSection(location.pathname)
  const auth = useSyncExternalStore(authStore.subscribe, authStore.getSnapshot, authStore.getSnapshot)
  const cart = useSyncExternalStore(cartStore.subscribe, cartStore.getSnapshot, cartStore.getSnapshot)

  return (
    <Layout className="site-shell">
      <Header className="site-header">
        <Link className="brand-link" to="/" aria-label="Snowfield Resort 首页">
          <span className="brand-mark" aria-hidden="true">S</span>
          <span>Snowfield Resort</span>
        </Link>
        <Menu
          mode="horizontal"
          selectedKeys={selected ? [selected] : []}
          items={[
            { key: '/', label: <Link to="/">首页</Link> },
            { key: '/stay', label: <Link to="/stay">夏季营地</Link> },
            { key: '/ski', label: <Link to="/ski">冬季滑雪</Link> },
            { key: '/me/orders', label: <Link to="/me/orders">我的订单</Link> },
          ]}
        />
        <Space>
          <Link to="/checkout"><Badge size="small" count={cart.lodgingItems.length + cart.winterItems.length + cart.packages.length}><Button type="text" aria-label="订单确认" icon={<ShoppingCartOutlined />} /></Badge></Link>
          {auth.user ? (
            <>
              {auth.user.roles.includes('ADMIN') && <Link to="/admin"><Button type="text">管理端</Button></Link>}
              <Link to="/me/profile"><Button icon={<UserOutlined />}>{auth.user.displayName}</Button></Link>
              <Button type="text" onClick={() => authStore.logout()}>退出</Button>
            </>
          ) : <Link to="/login"><Button icon={<UserOutlined />}>登录</Button></Link>}
        </Space>
      </Header>
      <Content className="site-content"><Outlet /></Content>
      <Footer className="site-footer">
        <Space orientation="vertical" size={4}>
          <Typography.Text strong>Snowfield Resort 雪野营地</Typography.Text>
          <Typography.Text type="secondary">季节性山地度假预订与运营平台 · 模拟支付</Typography.Text>
        </Space>
        <Link to="/about">关于项目</Link>
      </Footer>
    </Layout>
  )
}
