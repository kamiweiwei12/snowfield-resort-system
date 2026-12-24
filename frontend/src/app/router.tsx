import { createBrowserRouter } from 'react-router-dom'
import { RequireAdmin, RequireAuth } from './guards'
import { VerificationPage, EquipmentDeskPage, WinterPage, OverviewPage, AdminLayout, AdminOrdersPage, AdminResourcesPage, AdminCalendarPage, AdminPricePage, AdminLoginPage, CheckoutPage, ForbiddenPage, FoundationPage, LoginPage, MyOrdersPage, NotFoundPage, OrderDetailPage, PaymentPage, RegisterPage, RoutePlaceholderPage, SiteLayout, StayDetailPage, StayListPage } from './lazyComponents'

function routePage(eyebrow: string, title: string, description: string, nextTask: string, admin = false) {
  return <RoutePlaceholderPage {...{ eyebrow, title, description, nextTask, admin }} />
}

export const appRouter = createBrowserRouter([
  {
    element: <SiteLayout />,
    children: [
      { path: '/', element: <FoundationPage /> },
      { path: '/stay', element: <StayListPage /> },
      { path: '/stay/:resourceUnitId', element: <StayDetailPage /> },
      { path: '/ski', element: <WinterPage kind="ski" /> },
      { path: '/ski/lifts', element: <WinterPage kind="lift" /> },
      { path: '/ski/rental', element: <WinterPage kind="equipment" /> },
      { path: '/checkout', element: <CheckoutPage /> },
      { path: '/about', element: routePage('C-11 · ABOUT', '关于 Snowfield Resort', '课程项目说明、模拟支付边界与服务信息将在静态内容任务中补齐。', 'UI-03') },
      {
        element: <RequireAuth />,
        children: [
          { path: '/orders/:orderId/pay', element: <PaymentPage /> },
          { path: '/me/orders', element: <MyOrdersPage /> },
          { path: '/me/orders/:orderId', element: <OrderDetailPage /> },
          { path: '/me/profile', element: routePage('A-03 · PROFILE', '个人资料', '个人资料页将在身份功能稳定后实现。', 'UI-01') },
        ],
      },
    ],
  },
  { path: '/login', element: <LoginPage /> },
  { path: '/register', element: <RegisterPage /> },
  { path: '/admin/login', element: <AdminLoginPage /> },
  { path: '/admin/forbidden', element: <ForbiddenPage /> },
  {
    element: <RequireAdmin />,
    children: [
      {
        element: <AdminLayout />,
        children: [
          { path: '/admin', element: <OverviewPage /> },
          { path: '/admin/orders', element: <AdminOrdersPage /> },
          { path: '/admin/orders/:orderId', element: <OrderDetailPage admin /> },
          { path: '/admin/resources', element: <AdminResourcesPage /> },
          { path: '/admin/resources/:resourceUnitId/calendar', element: <AdminCalendarPage /> },
          { path: '/admin/price-rules', element: <AdminPricePage /> },
          { path: '/admin/ski-sessions', element: routePage('B-08 · SKI CAPACITY', '滑雪场次容量', '只建立管理入口，不提供任意目标状态提交。', 'F-04 待裁定', true) },
          { path: '/admin/lift-slots', element: routePage('B-09 · LIFT CAPACITY', '缆车时段容量', '容量修改接口待契约补足。', 'F-04 待裁定', true) },
          { path: '/admin/equipment/rentals', element: <EquipmentDeskPage view="rentals" /> },
          { path: '/admin/equipment/assets', element: <EquipmentDeskPage view="assets" /> },
          { path: '/admin/equipment/maintenance', element: <EquipmentDeskPage view="maintenance" /> },
          { path: '/admin/equipment/models', element: <EquipmentDeskPage view="models" /> },
          { path: '/admin/verify', element: <VerificationPage /> },
          { path: '/admin/statistics', element: <OverviewPage /> },
        ],
      },
    ],
  },
  { path: '*', element: <NotFoundPage /> },
])
