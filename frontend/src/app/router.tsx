import { PageFrame } from './PageFrame'
import { createBrowserRouter } from 'react-router-dom'
import { RequireAdmin, RequireAuth } from './guards'
import { PackagesPage, VerificationPage, WinterPage, OverviewPage, AdminLayout, AdminOrdersPage, AdminResourcesPage, AdminCalendarPage, AdminPricePage, AdminLoginPage, CheckoutPage, ForbiddenPage, FoundationPage, LoginPage, MyOrdersPage, NotFoundPage, OrderDetailPage, PaymentPage, RegisterPage, GuidePage, ProfilePage, CapacityPage, EquipmentDeskPage, SiteLayout, StayDetailPage, StayListPage } from './lazyComponents'

const routes = [
  {
    element: <SiteLayout />,
    children: [
      { path: '/', handle: '雪野营地', element: <FoundationPage /> },
      { path: '/stay', handle: '夏季营地', element: <StayListPage /> },
      { path: '/stay/:resourceUnitId', handle: '住宿详情', element: <StayDetailPage /> },
      { path: '/packages', handle: '双人住滑套餐', element: <PackagesPage /> },
      { path: '/ski', handle: '滑雪票与课程', element: <WinterPage kind="ski" /> },
      { path: '/ski/lifts', handle: '缆车预约', element: <WinterPage kind="lift" /> },
      { path: '/ski/rental', handle: '装备租赁', element: <WinterPage key="rental" kind="equipment" /> },
      { path: '/checkout', handle: '确认行程', element: <CheckoutPage /> },
      { path: '/about', handle: '关于雪野营地', element: <GuidePage /> },
      {
        element: <RequireAuth />,
        children: [
          { path: '/orders/:orderId/pay', handle: '模拟支付', element: <PaymentPage /> },
          { path: '/me/orders', handle: '我的订单', element: <MyOrdersPage /> },
          { path: '/me/orders/:orderId', handle: '订单详情', element: <OrderDetailPage /> },
          { path: '/me/profile', handle: '个人资料', element: <ProfilePage /> },
        ],
      },
    ],
  },
  { path: '/login', handle: '登录', element: <LoginPage /> },
  { path: '/register', handle: '注册', element: <RegisterPage /> },
  { path: '/admin/login', handle: '运营登录', element: <AdminLoginPage /> },
  { path: '/admin/forbidden', handle: '无管理权限', element: <ForbiddenPage /> },
  {
    element: <RequireAdmin />,
    children: [
      {
        element: <AdminLayout />,
        children: [
          { path: '/admin', handle: '运营概览', element: <OverviewPage /> },
          { path: '/admin/orders', handle: '订单管理', element: <AdminOrdersPage /> },
          { path: '/admin/orders/:orderId', handle: '订单管理详情', element: <OrderDetailPage admin /> },
          { path: '/admin/resources', handle: '住宿资源', element: <AdminResourcesPage /> },
          { path: '/admin/resources/:resourceUnitId/calendar', handle: '房态日历', element: <AdminCalendarPage /> },
          { path: '/admin/price-rules', handle: '价格管理', element: <AdminPricePage /> },
          { path: '/admin/ski-sessions', handle: '滑雪余量', element: <CapacityPage kind="ski" /> },
          { path: '/admin/lift-slots', handle: '缆车余量', element: <CapacityPage kind="lift" /> },
          { path: '/admin/equipment/rentals', handle: '租赁取还', element: <EquipmentDeskPage view="rentals" /> },
          { path: '/admin/equipment/assets', handle: '单件资产', element: <EquipmentDeskPage view="assets" /> },
          { path: '/admin/equipment/maintenance', handle: '维修记录', element: <EquipmentDeskPage view="maintenance" /> },
          { path: '/admin/equipment/models', handle: '装备库存', element: <EquipmentDeskPage view="models" /> },
          { path: '/admin/verify', handle: '核销工作台', element: <VerificationPage /> },
          { path: '/admin/statistics', handle: '统计分析', element: <OverviewPage /> },
        ],
      },
    ],
  },
  { path: '*', handle: '页面不存在', element: <NotFoundPage /> },
]

export const appRouter = createBrowserRouter([{ element: <PageFrame />, children: routes }])
