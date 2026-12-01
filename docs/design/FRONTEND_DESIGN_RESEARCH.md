# Snowfield Resort 前端设计研究与方案（历史研究参考）

> **实施状态说明（2026-12-02，后加，不改动下文原有内容）**
> 本文件现为 `REFERENCE ONLY / SUPERSEDED FOR IMPLEMENTATION`。其网站观察、页面候选与 FQ 映射继续保留，但冲突的路由、视觉令牌和优先级不得直接实现；唯一实施基线是 `docs/design/FRONTEND_DESIGN.md` 及 `docs/design/frontend/DESIGN_UNIFICATION.md`。

> **并行版本说明（2026-12-01，后加，不改动下文原有内容）**
> 本文件是同一设计研究阶段的**另一套并行产物**，与 `docs/design/FRONTEND_DESIGN.md` 及其 `docs/design/frontend/` 子目录**彼此独立、互不替代、互不干扰**，按用户要求两套分开保留。
> - 问题编号：同套的 `FRONTEND_DESIGN_PROPOSAL.md` 沿用 `G1~G9`；本文的 `FQ-*` 仅是补充核对标签，不建立第三套正式问题编号。项目正式问题跟踪以 `F-01~F-13`（已登记于 `docs/audit/ISSUES.md`）为准，映射见本文 §12.2。
> - 参考站点证据的差异：另一套在本轮实际抓取 Whistler Blackcomb 时得到该站点错误页，故只登记搜索摘要级证据（`B-SEARCH`）。
> - 两套均为**提案**，均未获用户确认，均未创建 `frontend/` 工程。

历史状态：`PROPOSED / WAITING FOR OWNER CONFIRMATION`；当前状态：`REFERENCE ONLY`（2026-12-02）
日期：2026-12-01（Asia/Taipei）
范围：前端正式开发前的研究、信息架构、流程、视觉与组件方案
明确边界：本文不是前端实现，不代表页面、接口、套餐、统计或管理 CRUD 已完成；不修改数据库、后端、公共契约或现有项目结构。

## 1. 结论与推荐方向

推荐采用“**清爽雪山品牌层 + 可信预订工具层 + 高密度运营后台**”的双界面体系：

- C 端以大幅山地影像、简短品牌文案和首屏搜索建立度假感，但搜索、价格、库存、购物车和订单步骤必须快速、清楚、可回退。
- B 端不延续 C 端的大图与沉浸叙事，采用 Ant Design 的紧凑布局、稳定表格、筛选器、状态标签和 ECharts 数据卡片。
- 两端共享品牌色、字体、状态语义、表单规范和错误处理，但不共享同一种页面密度。
- 冬季/夏季切换只作为内容入口和筛选预设，**不是全站业务状态开关**；真实可售性仍由日期、开放规则、库存和后端事务决定。
- 首页只突出“住宿营地”和“滑雪业务”两条主线，不添加天气、社交、AI 推荐、地图实时导航或真实支付等未确认功能。

建议在用户确认本文的方向、页面范围和关键缺口处理方式后，再执行 INF-05/INF-06，并从最新 `develop` 创建 `feature/frontend`。

## 2. 研究方法与证据边界

### 2.1 方法

2026-12-01 实际访问三个指定官网，观察桌面与移动端首页、导航、搜索入口和可公开访问的列表结构；同时检索站点官方页面补充票务、住宿与预订事实。所有结论区分：

- `OBSERVED`：本轮浏览器中实际渲染并可见。
- `OFFICIAL PAGE`：由官网公开页面或官网 PDF 支持。
- `LIMITED`：受地区、脚本、风控或数据加载限制，未把推测写成事实。

本文不复制参考站点源代码、商标或图片。视觉证据使用官方 URL；浏览器临时截图只用于本轮观察，没有把第三方图片提交到仓库。

### 2.2 证据登记

| 站点 | 官方证据 | 本轮状态 |
|---|---|---|
| Whistler Blackcomb | [官网](https://www.whistlerblackcomb.com/)、[住宿列表](https://www.whistlerblackcomb.com/Plan-Your-Trip/Stay/Lodging%20Results.aspx)、[季票/通票](https://www.whistlerblackcomb.com/plan-your-trip/lift-access/season-passes.aspx)、[Why Book With Us](https://www.whistlerblackcomb.com/plan-your-trip/stay/deals-and-packages/why-book-with-us.aspx) | 首页与住宿页在当前网络返回官方风控错误页；可检索的官方页面仍支持住宿卡片、票务和一站式预订事实。首页视觉不声称已观察。 |
| Verbier | [官网](https://www.verbier.ch/en/)、[装备租赁](https://www.verbier.ch/en/practice/shop-stores-and-boutique/equipment-rental-winter/)、[住宿入口](https://www.verbier.ch/en/practice/stay-accommodation-and-workation/) | `OBSERVED`：桌面与移动首页成功渲染；观察到全屏雪山影像、固定品牌区、预订条、冬夏标签、活动与住宿分类。 |
| Campspot | [官网](https://www.campspot.com/)、[住宿筛选列表](https://www.campspot.com/search?campsiteCategory=Lodging)、[FAQ](https://www.campspot.com/about/faq)、[官方照片与品牌指南 PDF](https://support.campspot.com/hubfs/Consumer%20Site%20Photo%20%26%20Branding%20Guide.pdf?hsLang=en) | `OBSERVED`：桌面与移动首页、搜索面板、筛选结构成功渲染；无地点条件时列表内容持续加载，因此未虚构具体资源卡数据。 |
| 设计系统补充 | [Ant Design Form](https://ant.design/components/form/)、[Ant Design Table](https://ant.design/components/table/)、[ECharts ARIA](https://echarts.apache.org/handbook/en/best-practices/aria/)、[WCAG 2.1](https://www.w3.org/TR/WCAG21/) | `OFFICIAL PAGE`：用于表单/表格 token、一致性、图表可访问性和对比度门禁。 |

## 3. 指定网站研究

### 3.1 Whistler Blackcomb

官方链接：[https://www.whistlerblackcomb.com/](https://www.whistlerblackcomb.com/)

| 维度 | 研究记录 |
|---|---|
| 首页布局 | `LIMITED`：当前网络无法通过官网风控页，未对首屏视觉作已访问断言。官方内容体系明确覆盖山地信息、票务、住宿、课程、租赁和行程规划。 |
| 导航结构 | 官方页面路径以 Explore the Resort、Plan Your Trip、Lift Access、Stay 等任务域组织，适合大型度假区的“先规划、再购买”结构。 |
| 搜索交互 | 住宿列表要求选择日期后查看价格；票务页面强调先选访问天数/日期与产品。具体控件外观本轮未验证。 |
| 资源列表 | 官方住宿结果页的可检索内容包含住宿名称、类型、描述、设施、地图入口、“Select dates to view prices”和详情入口。 |
| 资源详情 | 官方住宿与票务页面强调日期、产品权益、限制和取消政策；具体详情页视觉本轮未验证。 |
| 预订流程 | 官方“Why Book With Us”将住宿、票务、活动、交通等归为一站式预订；票务说明强调日期可售性和提前购买。 |
| 值得借鉴的视觉 | 借鉴“度假区整体品牌”而不是单一商品商城：山地目的地、服务组合和运营信息属于同一品牌层。 |
| 值得借鉴的交互 | 列表中先提示选择日期再展示价格；票务把可售日期作为购买前置，符合 Snowfield 的实时价格/容量语义。 |
| 不适合本项目 | 复杂会员体系、Epic 生态、真实支付、跨度假区通票、交通与大量内容营销均超出课程范围；不得照搬。 |

### 3.2 Verbier

官方链接：[https://www.verbier.ch/en/](https://www.verbier.ch/en/)

| 维度 | 研究记录 |
|---|---|
| 首页布局 | `OBSERVED`：桌面首屏以全屏雪山影像为背景，品牌标识居中，菜单与快捷入口分离；底部叠加日期/成人/儿童搜索条。移动端把品牌区、菜单和影像纵向压缩。 |
| 导航结构 | 菜单之外提供 Webcams、雪场外链、Weather、Agenda 等快捷入口；正文按 Destination、Explore、Events、Pause、Taste、Stay 分区。 |
| 搜索交互 | `OBSERVED`：首屏搜索以日期、成人、儿童组成，红色圆形按钮提交；入口始终附着在品牌影像上。 |
| 资源列表 | `OBSERVED`：活动和住宿以横向卡片/轮播分类；冬季与夏季通过标签切换，住宿分类包含酒店、木屋、B&B、山屋/营地等。 |
| 资源详情 | 分类卡跳转到独立内容页；官网装备租赁页按店铺列出服务入口。详情更偏目的地内容，不是强交易商品页。 |
| 预订流程 | 首页搜索和 “Book your stay” 指向住宿预订；滑雪通票与装备租赁通过专门入口分流。 |
| 值得借鉴的视觉 | 大幅雪山影像、克制的大标题、强品牌识别、冬夏双季内容、留白与大尺寸摄影。 |
| 值得借鉴的交互 | 首屏直接暴露日期/人数；Winter/Summer 只切内容，不伪装成全站运营开关；服务分类入口清晰。 |
| 不适合本项目 | 大量轮播、视频背景、悬浮助手、社交内容和外部服务跳转会增加开发与认知成本；Snowfield 只保留一张静态 Hero 和少量业务卡片。 |

### 3.3 Campspot

官方链接：[https://www.campspot.com/](https://www.campspot.com/)

| 维度 | 研究记录 |
|---|---|
| 首页布局 | `OBSERVED`：桌面为简洁顶栏、首屏背景图、白色搜索面板、三项价值说明、附近营地卡片和住宿方式分类；移动端优先展示标题和单一搜索入口。 |
| 导航结构 | 顶栏保持精简：品牌、登录、购物车，以及桌面端的补充链接。交易主路径没有被内容导航淹没。 |
| 搜索交互 | `OBSERVED`：桌面内联 Where/When/Who；移动端点击搜索后打开独立面板，字段垂直排列并用全宽主按钮提交。 |
| 资源列表 | `OBSERVED`：筛选包含 Lodging/RV/Tent、每晚价格、评分、设施、距离与站点设施；支持排序与地图入口。无地点时资源卡未成功载入，未记录具体卡片内容。 |
| 资源详情 | FAQ 说明营地页提供入住/退房时间，可选择具体营位；具体详情视觉本轮未完整验证。 |
| 预订流程 | 官方 FAQ 说明选择 site/cabin 后加入购物车，可重复选择多个站点，再结账；支持查看历史/未来行程。 |
| 值得借鉴的视觉 | 搜索卡与自然影像层次明确，绿色用于行动与户外品牌，卡片和输入控件有足够圆角与留白。 |
| 值得借鉴的交互 | 响应式搜索形态、筛选抽屉、活动筛选标签、列表排序、购物车多项累积、实时可用性提示。 |
| 不适合本项目 | “附近营地”定位、地图、评分评论、天气保障、促销码、真实收费、多营地市场和社交证明均无当前契约支持。 |

### 3.4 综合取舍

| 参考点 | Snowfield 采用方式 |
|---|---|
| Verbier 的目的地品牌感 | 一张静态雪山 Hero、简短品牌语、冬夏入口；不用视频背景和大批轮播。 |
| Campspot 的任务型搜索 | 桌面首屏搜索条；移动端 Drawer/全屏面板；搜索条件写入 URL 查询参数，便于返回和分享。 |
| Whistler 的服务组合 | 滑雪票、缆车、住宿、装备在同一导航与购物车体系，但严格复用统一订单，不创建平行业务。 |
| Ant Design 的稳定组件 | 表单、表格、分页、Drawer、Modal、Tag、Result 直接采用官方组件与 token，不逐页手写风格。 |
| ECharts 的管理可视化 | 图表仅在统计接口和口径确认后启用；同时提供数字摘要、ARIA 描述和非颜色区分。 |

## 4. 信息架构与路由原则

### 4.1 路由原则

- 浏览器只请求 `/api/v1/**`；前端路由与 API 路径分离。
- ID 保持字符串；金额保持十进制字符串，不用浮点数计算成交金额。
- 搜索条件使用 URL 查询参数；购物车只在前端暂存，最终以 `POST /orders` 为唯一订单创建入口。
- 购物车不得混合不同营地；发现第二营地商品时要求先清空或取消，不自动拆单。
- 登录后读取 `GET /users/me`；JWT 30 分钟且无 refresh token，401 时清理会话并带 `returnTo` 回登录页。
- `SeasonSwitcher` 只改变首页内容入口/默认筛选，不改变后台季节或可售事实。

### 4.2 页面跳转图

```mermaid
flowchart LR
  Home[首页 /] --> StaySearch[住宿搜索 /stay]
  Home --> Ski[滑雪业务 /ski]
  Home --> Equipment[装备 /equipment]
  StaySearch --> ResourceDetail[资源详情 /stay/resources/:id]
  Ski --> SkiDetail[滑雪选择 /ski]
  ResourceDetail --> Cart[购物车 /cart]
  SkiDetail --> Cart
  Equipment --> Cart
  Cart --> Checkout[确认订单 /checkout]
  Checkout --> Login[登录 /auth/login]
  Login --> Checkout
  Checkout --> Pay[模拟支付 /orders/:id/pay]
  Pay --> PayResult[支付结果 /orders/:id/payment-result]
  PayResult --> OrderDetail[订单详情 /account/orders/:id]
  Home --> Orders[我的订单 /account/orders]
  Orders --> OrderDetail
  AdminLogin[管理员登录 /admin/login] --> Dashboard[仪表盘 /admin]
  Dashboard --> ResourceAdmin[资源管理]
  Dashboard --> PriceAdmin[价格管理]
  Dashboard --> InventoryAdmin[库存管理]
  Dashboard --> OrderAdmin[订单管理]
  Dashboard --> VerificationAdmin[核销管理]
  Dashboard --> AnalyticsAdmin[统计分析]
```

## 5. C 端页面清单

接口状态标识：`READY`=契约与当前后端实现可联调；`CONTRACT ONLY`=契约已有但实现未完成；`GAP`=缺少足以实现页面的契约；`CLIENT`=纯前端状态。

| 页面 | Route | 核心功能 | 数据/API | 主要组件 | 跳转 | 优先级 |
|---|---|---|---|---|---|---|
| 首页 | `/` | 品牌 Hero、冬夏入口、主搜索、核心服务卡 | `GET /campgrounds` `READY`；可选读取滑雪/资源摘要，不为首页新增接口 | `SiteHeader`、`Hero`、`SeasonSwitcher`、`BookingSearch`、`ServiceCard`、`SiteFooter` | 住宿搜索、滑雪、装备、登录、订单 | P0 |
| 住宿搜索 | `/stay?campgroundId&stayMode&startAt&endAt&guestCount&resourceKind&page&size` | 日期/人数/类型筛选、真实可用资源、分页 | `GET /resource-types`、`GET /availability/resources` `READY` | `SearchSummary`、`ResourceFilter`、`ResourceCard`、`AvailabilityIndicator`、`Pagination` | 详情；修改搜索 | P0 |
| 住宿详情 | `/stay/resources/:id` | 资源信息、支持模式、容量、基础价、按当前条件报价 | `GET /resources/{id}`、`POST /quotes` `READY` | `ImagePlaceholder`、`ResourceFacts`、`DateRangePicker`、`PriceBreakdown`、`AddToCartBar` | 返回列表、加入购物车 | P0 |
| 滑雪业务 | `/ski?campgroundId&from&to&productKind&page&size` | 票种/课程、场次、缆车时段、数量选择 | `GET /ski/products`、`GET /ski/sessions`、`GET /lifts/slots` `READY` | `ProductTabs`、`SessionCard`、`CapacityIndicator`、`QuantityStepper` | 加入购物车 | P0 |
| 装备租赁 | `/equipment?campgroundId&from&to` | 型号、租期、实时可用量、数量选择 | `GET /equipment/models` `READY`，实际 Controller 要求 `campgroundId/from/to`，但参数尚未在 API 契约中列明，见 FQ-01 / F-13 | `EquipmentModelCard`、`DateTimeRange`、`QuantityStepper` | 加入购物车 | P1/契约文档待同步 |
| 套餐 | `/packages` | 套餐与组件展示 | `GET /packages`、套餐下单均 `CONTRACT ONLY` | `PackageCard`、`PackageComponentList` | 详情/购物车 | P2/暂不实现 |
| 购物车 | `/cart` | 混合商品、单营地校验、数量/删除、预估总额 | `CLIENT`；住宿可 `POST /quotes`，完整混合报价仍 `GAP/CONTRACT ONLY` | `CartItem`、`CartGroup`、`PriceDisplay`、`EmptyState` | 返回选购、结算 | P0 |
| 登录 | `/auth/login` | 邮箱/密码、returnTo、安全错误 | `POST /auth/login` `READY` | `AuthShell`、`LoginForm` | 原页面/首页 | P0 |
| 注册 | `/auth/register` | 邮箱、密码、昵称、手机可选 | `POST /auth/register` `READY` | `AuthShell`、`RegisterForm`、`PasswordHint` | 原页面/首页 | P0 |
| 订单确认 | `/checkout` | 联系人、备注、购物车核对、价格变化确认 | `POST /orders` `READY`；提交前按可用接口刷新价格 | `CheckoutSteps`、`ContactForm`、`OrderSummary`、`PriceChangedDialog` | 登录、支付页 | P0 |
| 模拟支付 | `/orders/:id/pay` | 订单倒计时、总额、模拟支付说明和确认 | `GET /orders/{id}`、`POST /orders/{id}/payments/simulate` `READY` | `PaymentNotice`、`Countdown`、`ConfirmDialog` | 支付结果/订单详情 | P0 |
| 支付结果 | `/orders/:id/payment-result` | 成功/失败；首次成功时一次性展示核销文本码 | 支付响应 `PaymentResponse` `READY` | `Result`、`VerificationCodePanel`、`CopyButton` | 订单详情/继续浏览 | P0 |
| 我的订单 | `/account/orders?page&size` | 分页、状态筛选（前端可见项）、空态 | `GET /orders/me` `READY`；服务端状态筛选参数未定义，不得伪造 | `OrderList`、`OrderStatusTag`、`Pagination` | 订单详情 | P0 |
| 订单详情 | `/account/orders/:id` | 订单、联系人、明细、状态、取消入口 | `GET /orders/{id}`、`POST /orders/{id}/cancel` `READY` | `OrderHeader`、`OrderTimeline`、`OrderItemList`、`CancelOrderDialog` | 支付、取消、返回列表 | P0 |
| 个人资料 | `/account/profile` | 只读当前用户摘要 | `GET /users/me` `READY`；无更新接口 | `ProfileCard` | 订单/退出 | P2 |
| 404/403/系统错误 | `*` | 统一状态页、返回安全路径 | 统一错误信封 | `ResultPage` | 首页/上一页/登录 | P0 |

### 5.1 订单与核销页面的关键限制

- 首次成功支付响应会一次性返回 `verificationCodes[]`；幂等重放返回空数组，数据库不保存明文。
- 当前 `OrderResponse` 不返回核销令牌或令牌状态，也没有安全的“重新获取明文”接口。
- 因此本方案只允许在支付结果页**一次性展示**文本码；不得把明文写入日志、分析事件或长期 `localStorage`。
- 用户离开支付结果页后，订单详情只能展示订单项状态，无法满足“再次查看核销码/核销状态”。这是 FQ-02，不得由前端猜接口。

## 6. B 端页面清单

管理端页面可先设计路由与空/阻塞状态，但只有契约充分的页面可进入真实开发。

| 页面 | Route | 核心功能 | 数据/API | 主要组件 | 跳转 | 优先级 |
|---|---|---|---|---|---|---|
| 管理员登录 | `/admin/login` | ADMIN 登录、角色校验 | `POST /auth/login`、`GET /users/me` `READY` | `AdminLoginForm` | 仪表盘/无权限页 | P0 |
| 仪表盘 | `/admin` | 收入、订单、入住率、核销、装备利用率摘要 | `/admin/statistics/overview` `GAP`：只有路径名，无方法/DTO/口径/实现 | `AdminLayout`、`MetricCard`、`ChartPanel`、`BlockedState` | 各管理页 | P1/受阻 |
| 资源管理 | `/admin/resources` | 资源列表、启停、详情、维护窗口 | `/admin/resources`、`/admin/resource-open-rules` `GAP` | `DataTable`、`SearchFilter`、`ResourceFormDrawer` | 资源详情/开放规则 | P0/受阻 |
| 价格管理 | `/admin/pricing` | 价格规则、优先级、日历预览、冲突提示 | `/admin/price-rules`、公共 `/price-calendar` `CONTRACT ONLY/GAP` | `PriceRuleTable`、`PriceRuleForm`、`CalendarHeatmap` | 规则详情 | P0/受阻 |
| 库存管理 | `/admin/inventory` | 滑雪/缆车容量、装备型号/资产、维修 | 滑雪/缆车管理路径与装备模型/资产路径只有名称；装备履约动作部分 `READY` | `InventoryTabs`、`DataTable`、`StatusTag` | 资产/维修详情 | P1/部分受阻 |
| 订单管理 | `/admin/orders` | 全部订单分页、条件筛选、异常定位 | `/admin/orders` `GAP`；单个详情可复用 `GET /orders/{id}` `READY` | `OrderAdminTable`、`SearchFilter` | 订单详情 | P0/列表受阻 |
| 订单详情 | `/admin/orders/:id` | 明细、联系人、状态、管理员整单取消 | `GET /orders/{id}`、`POST /orders/{id}/cancel` `READY` | `Descriptions`、`OrderTimeline`、`CancelOrderDialog` | 列表 | P0 |
| 核销管理 | `/admin/verifications` | 输入/扫描文本码、提交、结果反馈 | `POST /verifications` `READY`；历史查询 `GAP` | `VerificationForm`、`VerificationResultCard` | 订单详情（若有 ID） | P1 |
| 装备履约 | `/admin/equipment/rentals` | 取件、归还、损坏维修 | 动作端点 `READY`，但租赁列表/详情查询 `GAP` | `RentalTable`、`PickupDialog`、`ReturnDialog` | 资产/维修 | P1/列表受阻 |
| 装备维修 | `/admin/equipment/maintenance` | 新建/完成维修 | 动作端点 `READY`，列表/详情查询 `GAP` | `MaintenanceTable`、`MaintenanceForm` | 资产详情 | P1/列表受阻 |
| 统计分析 | `/admin/analytics` | 趋势、结构、利用率、口径说明 | `/admin/statistics/overview` `GAP` | `FilterBar`、`MetricCard`、`ChartPanel`、`DataTable` | 仪表盘 | P1/受阻 |
| 无权限/404 | `/admin/403`、`*` | 明确权限与导航回退 | 401/403 错误信封 | `ResultPage` | 登录/仪表盘 | P0 |

## 7. 用户端交互流程

### 7.1 完整预订流程

```mermaid
flowchart TD
  A[首页] --> B{选择业务}
  B -->|冬季滑雪| C[选择营地和日期]
  C --> D[选择票种或课程场次]
  D --> E[可选缆车时段]
  B -->|夏季营地| F[选择住宿模式 日期 人数]
  F --> G[查询真实可用资源]
  G --> H[筛选资源分类]
  H --> I[资源详情]
  I --> J[获取逐日报价]
  B -->|装备| K[选择租期 型号 数量]
  D --> L[加入购物车]
  E --> L
  J --> L
  K --> L
  L --> M{同一营地且购物车有效}
  M -->|否| N[提示清空或取消]
  N --> L
  M -->|是| O[订单确认]
  O --> P{已登录}
  P -->|否| Q[登录或注册]
  Q --> O
  P -->|是| R[服务端重算价格与库存]
  R -->|价格变化| S[展示新报价并要求重新确认]
  S --> O
  R -->|库存冲突| T[保留购物车并返回相关商品]
  T --> G
  R -->|创建成功| U[待支付订单 15分钟倒计时]
  U --> V[模拟支付]
  V -->|失败| W[失败提示 可用新幂等键重试]
  W --> V
  V -->|成功| X[一次性展示核销文本码]
  X --> Y[订单详情]
  Y --> Z[我的订单查询]
```

### 7.2 关键交互规则

- 日期选择使用营地业务时区 `Asia/Shanghai`，界面明确显示时区；住宿区间按 `[start,end)`，退房日不计为住宿夜。
- `OVERNIGHT` 与 `DAY_PASS` 使用不同日期说明；DAY_PASS 要求同一业务日。
- 可用性与剩余容量标注“查询时快照”；只有创建订单成功才表示占用已建立。
- `PRICE_CHANGED` 以专门对话框展示旧总额、新总额和变化项，用户确认后重新提交，不能静默替换。
- 409 库存/容量冲突保留购物车，突出冲突项并提供返回搜索入口。
- 待支付页显示 15 分钟到期倒计时；以服务端 `expiresAt` 为准，不由本地倒计时决定状态。
- 取消只提供整单取消；存在 `IN_USE` 项时不显示可操作按钮，解释当前不可取消。

## 8. 管理端交互流程

```mermaid
flowchart TD
  A[管理员登录] --> B{角色含 ADMIN}
  B -->|否| C[403 无权限]
  B -->|是| D[仪表盘]
  D --> E[资源管理]
  E --> E1[资源列表与状态]
  E --> E2[开放规则与维修]
  D --> F[价格管理]
  F --> F1[规则筛选与编辑]
  F1 --> F2[冲突预检与日历预览]
  D --> G[库存管理]
  G --> G1[滑雪课程容量]
  G --> G2[缆车时段容量]
  G --> G3[装备型号 资产 维修]
  D --> H[订单管理]
  H --> H1[订单列表]
  H1 --> H2[订单详情]
  H2 --> H3{允许整单取消}
  H3 -->|是| H4[确认并取消]
  H3 -->|否| H5[解释状态限制]
  D --> I[核销管理]
  I --> I1[输入文本码和可选缆车时段]
  I1 --> I2[提交核销]
  I2 -->|成功| I3[ACCEPTED 结果]
  I2 -->|失败| I4[稳定业务错误与处理建议]
  D --> J[统计分析]
  J --> J1[选择时间范围]
  J1 --> J2[指标卡 图表 明细表]
```

管理端所有写操作遵循“查看当前事实 → 打开 Drawer/Modal → 校验 → 二次确认 → 提交 → 刷新并反馈”。删除有历史的主数据不提供硬删除按钮，只提供契约允许的停用操作；在管理 CRUD 契约补齐前，不实现按钮和请求。

## 9. 视觉设计规范

### 9.1 品牌基础

| Token | 值 | 用途 |
|---|---|---|
| `brand-900` | `#163246` | 品牌深蓝、标题、深色导航 |
| `brand-700` | `#24546A` | 次级品牌面、链接强调 |
| `primary-600` | `#1E5B4F` | 主按钮、选中状态、可操作链接 |
| `primary-100` | `#DDEDE8` | 浅色选中背景 |
| `ice-050` | `#F5F9FA` | C 端主背景 |
| `snow-000` | `#FFFFFF` | 卡片与内容面 |
| `stone-100` | `#E7ECEE` | 边框与分隔 |
| `stone-500` | `#66757D` | 次要文字 |
| `stone-900` | `#17252D` | 正文与标题 |
| `accent-500` | `#D9772E` | 少量价格/季节亮点；不用作小字底色 |
| `success` | `#2F7D4A` | 成功状态 |
| `warning` | `#A86512` | 警告状态 |
| `error` | `#C43D3D` | 错误/危险动作 |
| `info` | `#2F6F9F` | 信息状态 |

颜色不作为唯一状态表达；必须同时提供文字、图标或纹理。普通文本对比度目标至少 4.5:1，大字号至少 3:1。

### 9.2 字体与层级

字体栈：`Inter, "Noto Sans SC", "PingFang SC", "Microsoft YaHei", system-ui, sans-serif`。正式实施时优先系统字体或明确许可的自托管字体，不增加未经确认的外部字体请求。

| 场景 | C 端 | B 端 |
|---|---|---|
| Hero | 56/64，700；移动 36/44 | 不使用 |
| 页面 H1 | 40/48，700；移动 30/38 | 28/36，600 |
| 区块 H2 | 32/40，700；移动 24/32 | 20/28，600 |
| 卡片 H3 | 22/30，600 | 16/24，600 |
| 正文 | 16/26，400 | 14/22，400 |
| 辅助/表格 | 14/22 | 13~14/22 |
| 标签 | 12/18，600 | 12/18，500 |

### 9.3 间距、圆角与阴影

- 基础间距：`4, 8, 12, 16, 24, 32, 48, 64, 96`。
- C 端页面最大内容宽度 1200px，区块垂直间距桌面 80~96px、移动 48~64px。
- B 端内容区 100% 宽度，页面 padding 24px，窄屏 16px；卡片间距 16~24px。
- C 端卡片圆角 16px，搜索/输入 12px，按钮 10~12px；B 端卡片 8px、控件 6~8px。
- 默认卡片用 `1px` 边框，只有 Hero 搜索、浮动购物车与 Modal 使用轻阴影；禁止多层重阴影。

### 9.4 C 端规范

- Header：桌面透明覆盖 Hero，滚动后转白底；移动端固定白底。核心导航只保留住宿、滑雪、装备、订单。
- Hero：单张经授权雪山/营地图片；桌面高度 620~720px，移动 480~560px；必须有深色遮罩与可读替代文本，不自动播放视频。
- 搜索：桌面横向四列，移动端以按钮打开 Drawer/全屏面板；当前条件在结果页顶部保持可见。
- 卡片：3:2 图片占位、类型标签、名称、容量、价格起点、可用提示和主操作；未获得合法图片前用品牌渐变/图形占位，不抓取参考站资产。
- 按钮：每个区域最多一个主按钮；次要动作使用 default/text；危险取消使用 danger + 二次确认。
- 价格：金额 24~32px 半粗体，币种与计价单位为 12~14px；逐日说明可展开。
- 表单：标签置于输入上方；错误紧邻字段；日期、人数、住宿模式不依赖 placeholder 表达。
- 导航与购物车：移动端可使用底部固定“查看购物车/继续”操作条，但不设置五项以上底部导航。

### 9.5 B 端规范

- 布局：`AdminSidebar` 240px，可收起到 80px；`AdminHeader` 64px；内容使用浅灰背景与白色卡片。
- 表格：默认中等密度，表头固定；操作列固定右侧；高风险操作不放在无标签图标中；窄屏允许横向滚动并提供卡片降级视图。
- 搜索筛选：常用条件常显，更多条件折叠；查询、重置位置稳定；筛选状态写入 URL。
- 表单：新增/编辑优先 Drawer，短确认用 Modal，复杂详情使用独立页面；保存失败保留输入。
- 状态标签：统一映射公共枚举，不在页面硬编码第二套状态；终态使用低饱和底色。
- 图表：每张图必须有标题、口径、时间范围、单位、空态和数据表/数字摘要；ECharts 启用 ARIA，颜色之外使用标签或纹理。
- Dashboard：首屏最多 4~6 个指标卡、2~3 张核心图；不使用炫技 3D、仪表盘墙或自动轮播。

### 9.6 响应式规则

| 断点 | 规则 |
|---|---|
| `<576px` | 单列；搜索转全屏/Drawer；卡片图片 16:9；主操作全宽；表格提供横向滚动或卡片视图。 |
| `576~767px` | 1~2 列卡片；筛选 Drawer；订单摘要在底部固定操作条。 |
| `768~991px` | 2 列资源卡；Header 收敛导航；管理侧栏默认收起。 |
| `992~1199px` | 3 列资源卡；桌面搜索条；管理端完整布局。 |
| `>=1200px` | 最大 1200px 内容容器；3~4 列卡片；避免无限拉宽。 |

键盘焦点始终可见；触控目标建议至少 44×44px；支持 `prefers-reduced-motion`，过渡限制在 150~250ms 的颜色、透明度与小位移。

## 10. 组件规划

### 10.1 公共与 C 端

| 组件 | 职责 | 不承担 |
|---|---|---|
| `SiteHeader` / `SiteFooter` | 品牌、主导航、账户、法务/说明入口 | 业务数据请求 |
| `Hero` | 图片、标题、主 CTA、搜索容器 | 视频播放、天气或营销轮播 |
| `SeasonSwitcher` | 冬/夏内容入口与默认筛选 | 修改后端季节状态 |
| `BookingSearch` | 营地、模式、日期、人数，生成 URL 查询 | 判定最终库存 |
| `DateRangeField` | 时区、半开区间、模式提示 | 本地决定开放规则 |
| `ResourceFilter` | 类型、人数、模式等已支持条件 | 评分、地图、未定义设施筛选 |
| `ResourceCard` | 资源摘要与详情入口 | 完整详情和持久化购物车 |
| `PriceDisplay` / `PriceBreakdown` | 金额字符串、币种、逐日解释 | 浮点成交计算 |
| `AvailabilityIndicator` | 快照提示、容量/库存语义 | 宣称已锁库存 |
| `CartDrawer` / `CartItem` | 前端购物车和单营地校验 | 创建第二套订单 |
| `OrderSummary` | 结算/订单明细汇总 | 自己重算后端总价 |
| `OrderStatusTag` | 公共枚举到文案/色彩/图标的唯一映射 | 自定义新状态 |
| `VerificationCodePanel` | 首次支付成功的一次性码展示与复制 | 长期存储明文 |
| `AsyncState` | Loading/Empty/Error/Success 四态容器 | 吞掉原始业务错误码 |

### 10.2 B 端

| 组件 | 职责 |
|---|---|
| `AdminLayout` | 侧栏、顶栏、面包屑、内容区与权限边界 |
| `AdminSidebar` / `AdminHeader` | 管理导航、折叠、当前用户、退出 |
| `MetricCard` | 数值、单位、时间范围、同比占位（仅有接口时） |
| `DataTable` | 分页、选择、固定操作列、空态、错误态 |
| `SearchFilter` | URL 同步、查询/重置、常用/更多条件 |
| `StatusTag` | 复用公共枚举映射 |
| `EntityFormDrawer` | 资源/规则/资产等编辑壳；字段按契约配置 |
| `ConfirmDialog` | 取消、停用、取还、维修等明确后果的二次确认 |
| `ChartPanel` | 标题、口径、时间范围、ARIA、图表与数据摘要 |
| `PermissionGate` | 控制可见性；真正授权仍由服务端执行 |

不过度拆分：页面专用的两三个字段组合留在页面模块；只有跨两个以上页面复用、状态复杂或具有独立可访问性职责时才抽公共组件。

## 11. 数据、API 与状态策略

### 11.1 前端状态分类

- Server state：目录、可用性、报价、订单、身份、场次、库存；由 API 获取并按查询键缓存。
- URL state：营地、日期、人数、类型、分页、排序；浏览器前进/后退可恢复。
- Session state：access token 与用户摘要；不实现 refresh token。
- Cart state：购物车草稿；不能被称为订单或库存占用。实施前由负责人确认仅内存还是 sessionStorage；任何方式都不得存核销码。
- Form state：联系人、备注、管理编辑草稿；提交失败保留，成功后清理。

技术栈未冻结专门的 server-state/form-state 库。本阶段不新增 Redux、Zustand、React Query 等依赖；先以 React Context/Reducer + Axios 封装完成最小范围，若复杂度确实超出再单独提案。

### 11.2 统一错误处理

| 错误 | 前端行为 |
|---|---|
| `AUTH_REQUIRED` / `TOKEN_EXPIRED` / `TOKEN_INVALID` | 清理会话，跳转登录并保留 `returnTo`；不无限重试。 |
| `ACCESS_DENIED` | 403 页面；不只隐藏按钮。 |
| `PRICE_CHANGED` | 展示后端新报价，用户重新确认后再提交。 |
| `BOOKING_CONFLICT` / `CAPACITY_EXCEEDED` / `INVENTORY_INSUFFICIENT` | 标出冲突项，保留购物车，返回搜索/选择。 |
| `RESOURCE_NOT_OPEN` / `PACKAGE_NOT_AVAILABLE` | 说明不可售；套餐页保持未开放。 |
| `IDEMPOTENCY_CONFLICT` | 停止自动重试，提示刷新订单状态或重新发起操作。 |
| 网络/5xx | 展示 traceId（若有）与重试按钮；支付/订单写入先查询状态再决定是否重试。 |

写操作幂等键由前端为一次用户意图生成并在该次重试中复用；用户明确发起新尝试时生成新键。支付失败后只有明确“重试支付”才使用新键。

## 12. 契约核对结果

### 12.1 已对齐事项

- 一个用户体系：注册/登录/当前用户只使用既有身份 API。
- 一个订单体系：购物车最终只调用 `POST /orders`；不建住宿订单、票务订单或装备订单的平行接口。
- ID/金额/时间：ID 字符串、金额字符串、ISO-8601 带偏移时刻、CNY、Asia/Shanghai。
- 住宿：具体资源、模式、半开区间、人数；多间房用数组多行，不添加 `quantity`。
- 动态价格：前端展示报价但创建时由服务端重算；保存/显示成交快照。
- 库存：查询值为快照；住宿排斥、容量行锁和装备库存由服务端/数据库最终裁决。
- 状态：只使用 `ENUMS.md`；前端不提交任意目标状态。
- 支付：只做模拟支付；不添加真实网关、卡号表单或退款入口。
- 取消：v1 仅整单取消；不设计部分退款/部分取消。
- 核销：仅 ADMIN 调用核销；顾客只在首次支付响应接收文本码。
- 统计：只在真实数据、接口和口径存在后显示，不用 Mock 冒充完成。

### 12.2 缺口与待确认问题

`FQ-*` 是本文内部的补充核对标签；正式追踪编号如下：FQ-01→F-13，FQ-02→F-02，FQ-03→F-10，FQ-04→F-03/F-04/F-11，FQ-05→F-04，FQ-06→F-06，FQ-07→F-07，FQ-08 为设计选择（不登记契约问题），FQ-09→F-01，FQ-10→F-03/F-11/F-12。

| ID | 严重度 | 问题 | 影响 | 本阶段处理 |
|---|---|---|---|---|
| FQ-01 / F-13 | P2 | `GET /equipment/models` 的 Controller 实际要求 `campgroundId/from/to`，但 API 契约没有列出请求参数与时间窗口校验；响应是数组而非分页 | 前端只读代码才能联调，契约无法独立指导消费者 | 登记 F-13；本阶段不改契约，后续走 contract-change 同步请求语义。 |
| FQ-02 | P1 | 支付后明文核销码仅首次返回，订单详情无令牌/核销状态；无法再次查看 | “订单核销信息查看”需求无法完整满足 | 支付结果页一次性展示；后续查看受阻，等待负责人决定安全产品语义。 |
| FQ-03 | P1 | 混合购物车的统一公开报价响应只定义了住宿 `QuoteItemResponse`，当前 `/quotes` 也只启用住宿 | 购物车在下单前无法完整展示后端权威混合总价 | 前端不得自行成为成交价权威；结算阶段以 `POST /orders` 重算，需补契约后再优化。 |
| FQ-04 | P1 | `/admin/resources`、开放规则、价格规则、场次、时段、装备模型/资产、统计等只有路径名，缺方法/DTO/分页/错误语义 | 大部分 B 端不能正式实现 | 路由与页面方案保留为 `BLOCKED`，不写请求。 |
| FQ-05 | P1 | `/admin/orders` 缺全量订单列表契约；现有 `/orders/me` 仅本人 | 管理订单列表受阻 | 管理订单详情可用已知 ID 联调，列表等待契约。 |
| FQ-06 | P1 | 核销、租赁、维修缺历史/列表查询接口 | B 端只能执行已知 ID/文本码动作，无法形成运营工作台 | 不构造假列表；等待契约。 |
| FQ-07 | P2 | 公共资源 DTO 没有图片、设施、描述、位置等字段 | 高图片权重详情页内容不足 | 首版使用合法静态品牌图与结构化事实；不抓第三方素材，不假造设施。 |
| FQ-08 | P2 | 购物车持久化策略未冻结 | 刷新后是否保留未决定 | 推荐首版 sessionStorage；需用户确认，且不存 token/核销码。 |
| FQ-09 | P2 | 列表排序参数未定义，订单列表服务端状态筛选未定义 | 不能照搬 Campspot 排序/筛选 | 首版只实现契约已有分页与筛选；不伪造服务端能力。 |
| FQ-10 | P2 | 套餐、价格日历与统计后端尚未完成 | 对应页面不能进入可交付范围 | 标记 P2/受阻，不用 Mock 宣称完成。 |

上述条目只是设计核对问题，不是公共契约变更。任何解决方案都需另开 contract-change 流程，由负责人批准后同步八类消费者。

## 13. 页面开发优先级

### P0：完成可演示的真实闭环

1. 工程壳、主题 token、路由、Axios 客户端、统一信封、四态页面与权限路由。
2. 登录/注册/当前用户。
3. 首页与住宿搜索/详情/报价。
4. 滑雪票/课程/缆车选择。
5. 购物车、订单确认、创建订单、支付、订单列表/详情/取消。
6. 管理登录、已知订单详情与核销表单（只做契约已支持部分）。
7. lint/build、响应式、键盘与 loading/empty/error/success 验证，真实 API 联调。

### P1：契约补齐后扩展运营能力

- 装备完整 C 端查询与 B 端租赁/维修列表。
- 管理订单列表、资源、开放规则、价格、库存、场次与时段。
- 真实 Dashboard 与统计分析。
- 核销历史与顾客核销状态查看。

### P2：后续增强

- 套餐、价格日历、更多合法品牌图、详情内容增强。
- 不包含地图、评价、天气、第三方登录、真实支付、AI、3D 或复杂动效。

## 14. 下一阶段实施计划

### Gate 0：用户确认（当前暂停点）

需要负责人确认：

1. 视觉方向：雪山深蓝 + 松林绿 + 少量暖橙，C/B 双密度体系。
2. 页面结构与 P0 范围。
3. 购物车是否采用 sessionStorage。
4. FQ-02 的核销码再次查看语义：维持一次性不可恢复，还是走契约变更设计安全查询。
5. B 端是否先做“可用能力子集”，还是先补齐管理 API 契约再开发。

### Gate 1：INF-05 工程初始化

- 从最新 `develop` 创建 `feature/frontend`。
- 只初始化冻结栈 React + TypeScript strict + Vite + Ant Design；按实际页面需要再加入 React Router、Axios、ECharts。
- 建立 token、目录、lint/build 与最小 App 壳，不写业务 Mock。

### Gate 2：INF-06 公共层

- 路由、权限边界、API 客户端、错误映射、ID/金额类型、四态组件。
- 从契约生成/集中维护公共 TypeScript 类型，页面不得重复手写。

### Gate 3：P0 C 端真实联调

- 身份 → 住宿 → 滑雪/缆车 → 购物车 → 订单 → 模拟支付 → 订单查询/取消。
- 每页覆盖 Loading/Empty/Error/Success、表单校验、401/403、价格变化、库存冲突和响应式。

### Gate 4：B 端与契约补齐

- 先走 contract-change 解决 FQ-01~FQ-06 中进入本里程碑的条目。
- 再实现管理 CRUD、核销工作台、装备履约与统计；所有图表使用真实数据和明确口径。

### Gate 5：验收

- `npm run lint`、`npm run build`、适用前端测试与真实后端联调。
- 桌面/平板/移动断点，键盘导航，颜色对比，ECharts ARIA。
- 完整 diff、截图证据、开发日志、CHANGELOG、任务板与审计记录；通过 feature PR 集成到 `develop`。

## 15. 本阶段验收声明

- 已完成：参考研究、推荐方向、页面结构、C/B 页面清单、页面跳转、用户/管理流程、视觉规范、组件规划、优先级、契约核对、风险与实施计划。
- 未完成且未声称完成：任何前端业务代码、页面实现、依赖安装、Mock、真实接口联调、前端测试、套餐、统计或管理 CRUD。
- 历史结论为 `WAITING FOR OWNER CONFIRMATION`；2026-12-02 已由统一决议取代。正式开发仍须先完成设计 PR 合并与分支门禁。
