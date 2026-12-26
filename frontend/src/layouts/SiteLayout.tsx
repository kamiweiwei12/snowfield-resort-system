import { MenuOutlined, ShoppingCartOutlined, UserOutlined } from '@ant-design/icons'
import { Badge, Drawer, Layout } from 'antd'
import { useState, useSyncExternalStore } from 'react'
import { Link, NavLink, Outlet, useLocation } from 'react-router-dom'
import { authStore } from '../state/authStore'
import { cartStore } from '../state/cartStore'
import '../styles/site.css'

export function Brand() {
  return <Link className="snow-brand" to="/" aria-label="Snowfield Resort 首页">
    <svg aria-hidden="true" viewBox="0 0 52 40" fill="none" stroke="currentColor" strokeWidth="1.8" strokeLinejoin="round">
      <path d="M2 30 19 8l8 11L36 5l14 25H2zm11 0 8-10 8 10m-9 0L36 5m-7 12 5 4 5-3 6 12M5 35h42" />
      <circle cx="7" cy="10" r="3" />
    </svg>
    <span>SNOWFIELD<small>雪野营地</small></span>
  </Link>
}

export function SiteLayout() {
  const { pathname } = useLocation()
  const [open, setOpen] = useState(false)
  const { user } = useSyncExternalStore(authStore.subscribe, authStore.getSnapshot, authStore.getSnapshot)
  const cart = useSyncExternalStore(cartStore.subscribe, cartStore.getSnapshot, cartStore.getSnapshot)
  const count = cart.lodgingItems.length + cart.winterItems.length + cart.packages.length
  const links = <>
    <NavLink to="/stay">夏季营地</NavLink>
    <NavLink to="/ski">冬季滑雪</NavLink>
    <NavLink to="/packages">住滑套餐</NavLink>
    {pathname === '/' ? <a href="#experiences">山野体验</a> : <Link to="/">首页</Link>}
    <NavLink to="/me/orders">我的订单</NavLink>
    {user?.roles.includes('ADMIN') && <Link to="/admin">管理端</Link>}
  </>
  const logout = user && <button type="button" onClick={() => authStore.logout()}>退出</button>

  return (
    <Layout className="site-shell">
      <header className={pathname === '/' ? 'snow-header over-lake' : 'snow-header'}>
        <Brand />
        <nav aria-label="主导航">{links}</nav>
        <div className="snow-account">
          <Link to="/checkout" aria-label={`确认行程，购物车 ${count} 项`}>
            <Badge size="small" count={count}><ShoppingCartOutlined /></Badge>
          </Link>
          <Link to={user ? '/me/profile' : '/login'} aria-label={user ? '个人资料' : '登录'}>
            <UserOutlined /><span className="account-name">{user?.displayName ?? '登录'}</span>
          </Link>
          {logout}
          <button type="button" className="snow-menu" aria-label="打开菜单" aria-expanded={open} onClick={() => setOpen(true)}><MenuOutlined /></button>
        </div>
      </header>
      <Drawer title="探索雪野" open={open} onClose={() => setOpen(false)} size="min(340px, 92vw)">
        <nav className="snow-drawer" aria-label="移动导航" onClick={() => setOpen(false)}>
          {links}
          <Link to="/ski/lifts">缆车预约</Link>
          <Link to="/ski/rental">装备租赁</Link>
          {logout}
        </nav>
      </Drawer>
      <div className="site-content"><Outlet /></div>
      <footer className="snow-footer">
        <Brand />
        <span>Snowfield Resort · 课程项目 · 模拟支付</span>
        <Link to="/about">关于项目</Link>
      </footer>
    </Layout>
  )
}
