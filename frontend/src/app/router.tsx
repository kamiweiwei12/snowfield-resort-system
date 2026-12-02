import { createBrowserRouter } from 'react-router-dom'
import { RequireAdmin, RequireAuth } from './guards'
import { AdminLayout, ForbiddenPage, FoundationPage, NotFoundPage, RoutePlaceholderPage, SiteLayout } from './lazyComponents'

function routePage(eyebrow: string, title: string, description: string, nextTask: string, admin = false) {
  return <RoutePlaceholderPage {...{ eyebrow, title, description, nextTask, admin }} />
}

export const appRouter = createBrowserRouter([
  {
    element: <SiteLayout />,
    children: [
      { path: '/', element: <FoundationPage /> },
      { path: '/stay', element: routePage('C-02 · SUMMER', '夏季住宿与营位', '日期、人数与住宿模式搜索将在真实可用性接口联调后开放。', 'UI-02') },
      { path: '/stay/:resourceUnitId', element: routePage('C-03 · STAY DETAIL', '住宿资源详情', '资源事实、逐日价格解释与库存状态必须来自真实接口。', 'UI-02') },
      { path: '/ski', element: routePage('C-04 · WINTER', '滑雪票与课程', '产品与场次目录将接入已实现的冬季公共查询接口。', 'UI-02') },
      { path: '/ski/lifts', element: routePage('C-05 · LIFT', '缆车时段', '容量只展示服务端查询快照，成交仍以事务内锁定结果为准。', 'UI-02') },
      { path: '/ski/rental', element: routePage('C-06 · RENTAL', '装备租赁', '只选择装备型号与数量，具体资产由服务端分配。', 'UI-02') },
      { path: '/checkout', element: routePage('C-07 · CHECKOUT', '订单确认', '公开可查看确认页；正式提交订单前必须登录并接受服务端重算价格。', 'UI-02') },
      { path: '/about', element: routePage('C-11 · ABOUT', '关于 Snowfield Resort', '课程项目说明、模拟支付边界与服务信息将在静态内容任务中补齐。', 'UI-03') },
      { path: '/login', element: routePage('A-01 · IDENTITY', '用户登录', '登录表单将在 UI-01 使用真实认证接口实现。', 'UI-01') },
      { path: '/register', element: routePage('A-02 · IDENTITY', '用户注册', '注册成功将直接保存后端签发的短时效访问令牌。', 'UI-01') },
      {
        element: <RequireAuth />,
        children: [
          { path: '/orders/:orderId/pay', element: routePage('C-08 · PAYMENT', '模拟支付', '仅调用模拟支付接口，不接入真实收款。', 'UI-02') },
          { path: '/me/orders', element: routePage('C-09 · ORDERS', '我的订单', '只展示当前登录用户自己的分页订单。', 'UI-03') },
          { path: '/me/orders/:orderId', element: routePage('C-10 · ORDER DETAIL', '订单详情与核销信息', '订单事实、状态与核销码均以服务端授权响应为准。', 'UI-03') },
          { path: '/me/profile', element: routePage('A-03 · PROFILE', '个人资料', '个人资料页将在身份功能稳定后实现。', 'UI-01') },
        ],
      },
    ],
  },
  {
    path: '/admin/login',
    element: (
      <div className="admin-login-shell">
        {routePage('B-01 · ADMIN', '管理员登录', '复用统一登录接口，并在客户端与服务端分别校验 ADMIN 角色。', 'UI-01', true)}
      </div>
    ),
  },
  { path: '/admin/forbidden', element: <ForbiddenPage /> },
  {
    element: <RequireAdmin />,
    children: [
      {
        element: <AdminLayout />,
        children: [
          { path: '/admin', element: routePage('B-02 · OVERVIEW', '运营仪表盘', '统计 DTO 尚未交付，因此当前不制作假图表或静态指标。', 'RPT-01', true) },
          { path: '/admin/orders', element: routePage('B-03 · ORDERS', '订单管理', '管理端分页订单 DTO 尚未冻结，当前只建立受保护路由。', 'UI-03', true) },
          { path: '/admin/orders/:orderId', element: routePage('B-04 · ORDER DETAIL', '管理订单详情', '详情读取与取消动作将严格复用既有订单权限及幂等契约。', 'UI-03', true) },
          { path: '/admin/resources', element: routePage('B-05 · RESOURCES', '住宿资源管理', '管理 CRUD 契约不足，当前不制作假表单。', 'F-04 待裁定', true) },
          { path: '/admin/resources/:resourceUnitId/calendar', element: routePage('B-06 · CALENDAR', '住宿占用日历', '日历读取接口待契约补足，当前不推断字段。', 'F-04 待裁定', true) },
          { path: '/admin/price-rules', element: routePage('B-07 · PRICING', '价格规则管理', '规则编辑接口待契约补足，成交价格仍由服务端权威计算。', 'F-04 待裁定', true) },
          { path: '/admin/ski-sessions', element: routePage('B-08 · SKI CAPACITY', '滑雪场次容量', '只建立管理入口，不提供任意目标状态提交。', 'F-04 待裁定', true) },
          { path: '/admin/lift-slots', element: routePage('B-09 · LIFT CAPACITY', '缆车时段容量', '容量修改接口待契约补足。', 'F-04 待裁定', true) },
          { path: '/admin/equipment/models', element: routePage('B-10 · EQUIPMENT', '装备型号与库存', '查询参数与管理 DTO 缺口仍按 F-06/F-13 跟踪。', 'F-06/F-13 待裁定', true) },
          { path: '/admin/equipment/assets', element: routePage('B-11 · ASSETS', '装备资产与维修', '写操作必须使用已实现状态机，不制作缺少查询契约的假列表。', 'F-06 待裁定', true) },
          { path: '/admin/verify', element: routePage('B-12 · VERIFY', '核销工作台', '核销动作将在真实 ADMIN 身份与幂等键支持下联调。', 'UI-03', true) },
          { path: '/admin/statistics', element: routePage('B-13 · ANALYTICS', '统计分析', '统计 DTO 尚未交付，当前不制作假数据可视化。', 'RPT-01/F-03', true) },
        ],
      },
    ],
  },
  { path: '*', element: <NotFoundPage /> },
])
