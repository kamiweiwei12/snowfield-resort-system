# 前端页面架构

状态：`ACCEPTED / ROUTE SOURCE OF TRUTH`（2026-12-02）。INF-06 已按本文创建全部 Route 壳、双端布局与权限守卫；这些页面明确标注为未联调骨架，不代表真实业务功能已实现。如历史研究文档出现 `/equipment`、`/auth/login`、`/account/orders`、`/cart` 或 `/stay/resources/:id` 等同义候选路由，一律不实施，以本文路由表为准。

## 0. 设计约束（先于页面）

| 约束 | 来源 | 对页面的影响 |
|---|---|---|
| 浏览器只访问 `/api/v1/**` | `AGENTS.md §2` | 所有页面数据都经过 `apiClient`，无本地 mock 库长期存在 |
| 响应统一信封 `ApiResponse{success,data,traceId,timestamp}` / 错误 `ApiError{code,message,fieldErrors,details}` | `API_CONTRACT §1` | 全局拦截器解包；错误码 → 中文文案表集中在 `errorMessages` |
| ID 是字符串，金额是两位小数字符串，日期 `YYYY-MM-DD`，时刻带偏移量 | `API_CONTRACT §1` | **禁止** `Number()` 处理 ID；金额解析只在展示层做，计算一律用字符串/后端结果 |
| 分页 `page=0&size=20`，`size` 1~100 | `API_CONTRACT §1` | 列表页统一 `Table` 分页器，`showSizeChanger`，默认 20 |
| 创建订单/支付/取消/核销必须带 `Idempotency-Key` | `API_CONTRACT §1` | 幂等键在**用户点击提交时生成并缓存**，重试复用同一键；成功后清除 |
| `PENDING_PAYMENT` 订单 15 分钟过期 | `API_CONTRACT §6` | 订单确认页显示倒计时，过期后禁用支付按钮 |
| 游客可查询与报价，创建订单必须登录 | `API_CONTRACT §6` | 游客可走完搜索与详情，在“提交订单”处拦截登录并 `returnTo` 回跳 |
| D-035 双人住滑 | API_CONTRACT D-035 | /packages 从住宿详情及冬季入口进入，报价后加入统一行程，按实例移除 |
| 管理端 `/admin/**` 要求 ADMIN | `SecurityConfig` | 路由守卫按 `user.roles` 判定；403 与 404 区分提示 |
| 前端不决定颜色语义之外的状态 | `ENUMS.md` | `OrderStatusTag` 等只做映射展示，不提供“手工改状态”的按钮 |

## 1. 路由总表

### 1.1 C 端（游客 / 顾客）

| # | 页面 | Route | 访问 | 优先级 |
|---|---|---|---|---|
| C-01 | 首页 | `/` | 公开 | P0 |
| C-02 | 夏季住宿列表 | `/stay` | 公开 | P0 |
| C-03 | 住宿资源详情 | `/stay/:resourceUnitId` | 公开 | P0 |
| C-04 | 冬季滑雪票 | `/ski` | 公开 | P0 |
| C-05 | 缆车时段 | `/ski/lifts` | 公开 | P1 |
| C-06 | 装备租赁 | `/ski/rental` | 公开 | P1 |
| C-07 | 购物车 / 订单确认 | `/checkout` | 公开（提交需登录） | P0 |
| C-08 | 模拟支付 | `/orders/:orderId/pay` | 登录 | P0 |
| C-09 | 我的订单 | `/me/orders` | 登录 | P0 |
| C-10 | 订单详情与核销信息 | `/me/orders/:orderId` | 登录 | P0 |
| C-11 | 帮助 / 关于（静态） | `/about` | 公开 | P2 |
| C-12 | 404 | `*` | 公开 | P2 |

### 1.2 登录与身份

| # | 页面 | Route | 访问 | 优先级 |
|---|---|---|---|---|
| A-01 | 登录 | `/login` | 公开 | P0 |
| A-02 | 注册 | `/register` | 公开 | P0 |
| A-03 | 个人资料 | `/me/profile` | 登录 | P2 |

> 说明：`API_CONTRACT` 只有 `POST /auth/login`、`POST /auth/register`、`GET /users/me`，**没有修改资料接口**，因此 A-03 只读展示 `UserResponse`，不提供编辑表单。

### 1.3 B 端（ADMIN）

| # | 页面 | Route | 优先级 |
|---|---|---|---|
| B-01 | 管理员登录 | `/admin/login` | P0 |
| B-02 | 运营仪表盘 | `/admin` | P0 |
| B-03 | 订单管理 | `/admin/orders` | P0 |
| B-04 | 订单详情 | `/admin/orders/:orderId` | P0 |
| B-05 | 住宿资源管理 | `/admin/resources` | P0 |
| B-06 | 住宿占用日历 | `/admin/resources/:resourceUnitId/calendar` | P0 |
| B-07 | 价格规则管理 | `/admin/price-rules` | P1 |
| B-08 | 滑雪场次容量 | `/admin/ski-sessions` | P1 |
| B-09 | 缆车时段容量 | `/admin/lift-slots` | P1 |
| B-10 | 装备型号与库存 | `/admin/equipment/models` | P1 |
| B-11 | 装备资产与维修 | `/admin/equipment/assets` | P1 |
| B-12 | 核销工作台 | `/admin/verify` | P1 |
| B-13 | 统计分析 | `/admin/statistics` | P1 |
| B-14 | 403 / 无权限 | `/admin/forbidden` | P0 |

### 1.4 公共

| # | 组件 | 说明 |
|---|---|---|
| P-01 | `AppProviders` | Router / Query / AntD ConfigProvider / 中文语言包 |
| P-02 | `apiClient` | 信封解包、Bearer、幂等键、错误归一 |
| P-03 | `RequireAuth` / `RequireAdmin` | 路由守卫 |
| P-04 | `ErrorBoundary` | 全局错误兜底 |

## 2. 页面详细定义

以下每页给出：功能、依赖数据、后端接口（**只列已实现或契约已定义**的接口）、组件、跳转、状态。

### C-01 首页 `/`

2026-12-25 负责人选定 A 湖畔全景。以下保留原规划。当前实现读取营地，单营地自动携带 ID，多营地可选。复用 staySearchParams 将 arrivalDate、departureDate、guestCount、stayMode、campgroundId 交给 /stay，由列表组装 API 时刻。首页展示住宿、滑雪与缆车入口，另列装备租赁，不展示未查询的价格或库存。风光手动切换，窄屏导航使用抽屉。

摄影为 Unsplash 设计示意，非营地实拍。frontend/public/alpine 中的 [lake](https://images.unsplash.com/photo-1470770841072-f978cf4d019e)、[peak](https://images.unsplash.com/photo-1486911278844-a81c5267e227)、[camp](https://images.unsplash.com/photo-1510312305653-8ed496efae75)、[ski](https://images.unsplash.com/photo-1551698618-1dfe5d97d256) 来自已选原型。

- **功能**：品牌主视觉；季节入口（夏季住宿 / 冬季滑雪）；住宿搜索框；三个业务推荐位（住宿类型、票种、装备）；服务承诺条。
- **依赖数据**：`GET /campgrounds`（营地名/时区/币种）、`GET /resource-types?campgroundId`（类型与起价）。
- **接口**：`GET /campgrounds`、`GET /resource-types`。**无**推荐算法接口，推荐位只用资源类型的静态排序，不做“个性化”。
- **组件**：`SiteHeader`、`Hero`、`BookingSearch`、`SeasonSwitcher`、`ServicePromiseBar`、`ResourceTypeCard`、`SiteFooter`。
- **跳转**：搜索 → `/stay?startAt=…&endAt=…&guestCount=…&stayMode=…`；季节卡 → `/ski`；类型卡 → `/stay?resourceKind=…`。
- **状态**：loading（骨架屏）、error（重试按钮）、success；`/campgrounds` 为空时显示“营地未开放”。

### C-02 夏季住宿列表 `/stay`

2026-12-25 A 方案实现说明。搜索与详情沿用 arrivalDate / departureDate，调用 API 时转换为业务时刻。结果展示基础价，进入详情时携带实际营地、类型和页码。摄影仅作风光示意，新增 Unsplash [森林](https://images.unsplash.com/photo-1473448912268-2022ce9509d8)、[山居](https://images.unsplash.com/photo-1551524164-687a55dd1126)、[山谷](https://images.unsplash.com/photo-1464822759023-fed622ff2c3b)。

- **功能**：以查询参数驱动的住宿搜索；类型/模式/人数筛选；可用资源卡片网格；分页。
- **依赖数据**：`GET /availability/resources`（`PageResponse<AvailabilityResourceResponse>`）、`GET /resource-types`（筛选选项）、`POST /quotes`（选中后报价，可选）。
- **接口**：`GET /availability/resources?campgroundId&stayMode&startAt&endAt&guestCount&resourceKind&page&size`。
  - 注意：`startAt/endAt` 是**带偏移量时刻**，前端按 `Asia/Shanghai` 本地日期 + 默认入住/退房时刻生成 ISO 字符串（如 `2026-12-20T15:00:00+08:00`）。
  - `stayMode=DAY_PASS` 时起止必须同日。
- **组件**：`SiteHeader`、`BookingSearch`（回填）、`ResourceFilter`（抽屉）、`AvailabilityIndicator`、`ResourceCard`、`PriceDisplay`、`EmptyState`、`Pagination`。
- **跳转**：卡片 → `/stay/:resourceUnitId?startAt&endAt&stayMode&guestCount`；空结果 → 保留筛选条件 + “清除筛选”。
- **状态**：loading（卡片骨架）、empty（“该日期无可售营位”）、error（`RESOURCE_NOT_OPEN` 等业务码提示）、success。
- **备注**：`resourceKind` 只有一组固定枚举（`GRASS_SITE/PLATFORM_SITE/RV_SITE/HOMESTAY_ROOM/CABIN`），筛选器直接映射，不做“帐篷/房车”等新分类。

### C-03 住宿资源详情 `/stay/:resourceUnitId`

2026-12-25 实现说明。沿用当前加入行程后前往 /checkout 的路径。编辑条件即隐藏旧报价和加入入口，点击更新报价后才可继续。原条件重查保持返回页，变更条件后回列表从第一页开始。以下为原规划。

- **功能**：资源信息（名称、类型、容量、支持模式、基础价）；日期/人数调整后实时重新报价；逐日价格解释；加入购物车。
- **依赖数据**：`GET /resources/:id`（`ResourceResponse`）、`POST /quotes`（`QuoteResponse`）。
- **接口**：`GET /resources/{resourceUnitId}`、`POST /quotes`。
- **组件**：`ResourceDetail`、`BookingSearch`（窄版）、`PriceDisplay`、`PriceBreakdown`（消费 `dailyPrices[]`）、`AvailabilityIndicator`、`AddToCartButton`。
- **跳转**：加入购物车 → 打开 `CartDrawer`，可继续浏览或去 `/checkout`。
- **状态**：404 `RESOURCE_NOT_FOUND` → 友好“资源不存在或已下架”；报价失败（`RESOURCE_NOT_OPEN`/`PRICE_RULE_CONFLICT`/`BOOKING_CONFLICT`）→ 行内 Alert，不弹全局错误。
- **图片**：**契约与数据库均无图片字段**。详情页使用自绘分类插画（按 `resourceKind` 五种）+ 占位色块，并在文案中注明“示意图”，不冒充实拍。

### C-04 冬季滑雪票 `/ski`

2026-12-25 C-04 至 C-06 实现说明。三页共用冬季导航和行程入口，按北京时间选择日期或租期。雪票与课程按场次标注类别，缆车单独预约。按数量预估，租赁逐件计入押金，同型号改租期提示替换。目录刷新余量，已过期和售罄不可加入，最终价格和库存由下单确认。以下保留原规划。

- **功能**：票种/课程产品分组；按日期区间查场次；剩余容量与票价；选择数量加入购物车。
- **依赖数据**：`GET /ski/products?campgroundId&productKind`、`GET /ski/sessions?campgroundId&from&to&productKind&page&size`。
- **接口**：上述两个接口（均为公开）。
- **组件**：`SeasonSwitcher`（切到冬季）、`BookingSearch`（窄版：日期区间）、`SkiProductGroup`、`SkiSessionRow`、`AvailabilityIndicator`（`remainingCapacity/capacity`）、`QuantityStepper`、`CartDrawer`。
- **跳转**：`/ski` ↔ `/ski/lifts` ↔ `/ski/rental` 通过子导航 Tab 切换。
- **状态**：场次为空（“当日无可用场次”）、容量 0（灰显 + “已售罄”）、满额但未售罄（显示“仅剩 N 位”）。
- **备注**：`SkiProductKind` 只有 `SKI_TICKET` / `SKI_LESSON`，页面分组严格按此两项，不出现“雪具票/儿童票”等未建模分类。

### C-05 缆车时段 `/ski/lifts`

- **功能**：按日期区间列出缆车时段、容量、时段价；选择数量加入购物车。
- **接口**：`GET /lifts/slots?campgroundId&from&to&page&size`。
- **组件**：同 C-04，复用 `SkiSessionRow`（泛化为 `SlotRow`）。
- **状态**：同上。

### C-06 装备租赁 `/ski/rental`

- **功能**：型号列表；选择租期（起止时刻）后查询可用量；显示租金与押金；加入购物车。
- **接口**：`GET /equipment/models?from&to`（契约记录为“型号和时段可用量”）。
- **组件**：`EquipmentModelCard`、`PriceDisplay`（租金 + 押金两段）、`QuantityStepper`。
- **备注**：**押金计入整单应付**（D-024），卡片必须明确写“押金随整单收取，v1 不单独退押金”，避免用户误解。ASSET 具体编号由服务端分配（D-025），前端不展示资产号。

### C-07 购物车 / 订单确认 `/checkout`

2026-12-25 A 方案实现说明。访客查看行程后直接进入带返回地址的登录页。登录用户核对联系人、住宿和冬季含押金小计，报价变化后明确确认再提交。网络异常提示先查订单。以下保留原规划。

- **功能**：购物车项目汇总（住宿/滑雪/缆车/装备四类）；联系人表单（姓名/电话）；备注；总额；提交订单。
- **依赖数据**：本地 `cartStore`；`POST /quotes` 校验住宿行报价；`GET /users/me`（预填姓名）。
- **接口**：`POST /orders`（带 `Idempotency-Key`、`expectedTotal`）。
- **组件**：`CartList`、`OrderSummary`、`ContactForm`、`PriceDisplay`、`ConfirmDialog`（提交前确认）、`SubmitGuard`。
- **跳转**：未登录 → `/login?returnTo=/checkout`；成功 → `/orders/:orderId/pay`。
- **状态**：
  - `409 PRICE_CHANGED`：弹出“价格已变化”，展示 `error.details` 中的新报价，允许“接受新价重新提交”（**生成新的幂等键**）。
  - `409 BOOKING_CONFLICT` / `CAPACITY_EXCEEDED` / `INVENTORY_INSUFFICIENT`：整单失败，高亮冲突行，引导回列表换资源。
  - `422 RESOURCE_NOT_OPEN` / `ORDER_EXPIRED`：行内提示。
  - 网络超时：提示“请在订单列表中确认是否已创建”，**不强提示重试**（重试需复用同一幂等键）。

### C-08 模拟支付 `/orders/:orderId/pay`

2026-12-25 A 方案实现说明。支付倒计时和操作共用截止时间，点击时再检查。支付成功后停留本页供保存核销码，通过链接查看详情。切换订单会重建本页状态，避免串用上笔支付结果。以下保留原规划。

- **功能**：显示订单金额与倒计时；明确标注“模拟支付，不产生真实扣款”；选择成功/失败；支付后一次性展示核销码。
- **依赖数据**：`GET /orders/:id`、`POST /orders/:id/payments/simulate`。
- **接口**：`GET /orders/{id}`、`POST /orders/{orderId}/payments/simulate`（`Idempotency-Key`）。
- **组件**：`PaymentSimulator`、`CountdownTimer`、`VerificationCodeList`、`OrderStatusTag`。
- **跳转**：成功 → `/me/orders/:orderId`（自动展开核销码区）；失败 → 留在本页可重试（**新幂等键**）。
- **关键约束**：`PaymentResponse.verificationCodes[]` 明文**只在该首次成功响应中出现**。前端必须在成功页显著提示“请立即保存核销码，离开后无法再次查看”，并提供一键复制/打印。这是契约决定的硬约束，页面设计必须服从。

### C-09 我的订单 `/me/orders`

- A 方案按行显示订单，筛选仅限当前页，无匹配时仍可翻页或清除条件。从详情页的返回链接恢复页码，不保存搜索内容。

- **功能**：分页订单列表；状态筛选（**前端过滤**，因接口无 status 参数）；订单号搜索（前端过滤，见问题 F-01）。
- **接口**：`GET /orders/me?page&size`。
- **组件**：`OrderListTable`、`OrderStatusTag`、`Pagination`、`EmptyState`。
- **跳转**：行 → `/me/orders/:orderId`。

### C-10 订单详情与核销信息 `/me/orders/:orderId`

- 顾客端宽屏并列显示行程与金额，窄屏纵向排列。支付截止时隐藏详情页的模拟支付链接，提示刷新，订单状态以服务端为准。

- **功能**：订单头（订单号、状态、金额、创建时间、过期时间）；订单项列表（类型、名称、状态、数量、单价、小计）；价格解释；取消订单；核销码展示（若已签发）。
- **接口**：`GET /orders/{orderId}`、`POST /orders/{orderId}/cancel`（`Idempotency-Key`）。
- **组件**：`OrderDetailPanel`、`OrderItemTable`、`OrderStatusTag`、`PriceBreakdown`、`CancelOrderModal`、`VerificationCodeList`（仅本次会话内存中的明文码）。
- **状态**：
  - `PENDING_PAYMENT` → 显示去支付按钮 + 倒计时；过期后按钮变为“已过期”。
  - `CONFIRMED` 且存在核销码 → 展示本次会话保存的明文码。
  - 无明文码（刷新/换设备）→ 显示“核销码仅在支付成功时展示一次；请到现场出示会员信息或联系管理员查询”，**不伪造重新获取**。
  - 存在 `IN_USE/FULFILLED` 订单项 → 取消按钮禁用并说明原因（D-028）。
- **取消**：`CancelOrderModal` 二次确认 → 成功后刷新；`replayed=true` 提示“该订单此前已取消”。

### A-01 登录 `/login` / A-02 注册 `/register`

- 登录与注册互切时仅携带经 sanitizeReturnTo 校验的站内回跳路径。运营人员入口沿用相同表单和原有角色校验。

- **功能**：邮箱 + 密码；注册含显示名与可选电话；错误统一提示。
- **接口**：`POST /auth/login`、`POST /auth/register`；成功后 `GET /users/me` 校验并写入会话。
- **组件**：`AuthForm`、`RequireGuest`（已登录直接跳）。
- **状态**：`401 INVALID_CREDENTIALS` → “邮箱或密码错误”（**不得区分账号是否存在**）；`409 EMAIL_ALREADY_REGISTERED` → 注册页提示；密码规则 8~64 字符且 UTF-8 ≤ 72 字节 → 前端做字符数与字节数双校验。
- **令牌**：30 分钟有效、无刷新令牌。会话存储在 `localStorage` 的 `accessToken` + `expiresAt`；过期前 2 分钟提示，过期后任何 401 统一登出并 `returnTo`。
- **安全边界**：`localStorage` 存 JWT 有 XSS 风险，本项目后端已禁 CSRF 且为无状态 JWT，属可接受取舍；但**不允许**在页面日志或错误上报中打印令牌。

### B-01 管理员登录 `/admin/login`

- **功能**：与 A-01 同一个接口；登录后校验 `user.roles` 是否含 `ADMIN`，不含则提示“无管理权限”并登出。
- **备注**：**不能**只靠前端判断角色，后端 `/admin/**` 已强制 `hasRole("ADMIN")`。

### B-02 运营仪表盘 `/admin`

- **功能**：今日概览（订单数、待支付、已确认、已取消）；收入走势；住宿占用；核销统计；装备逾期提醒。
- **接口**：**契约仅定义 `GET /admin/statistics/overview`，未定义其 DTO**（见问题 F-03）。因此：
  - B-02 在统计接口落地前**只允许展示可由已实现接口推导的内容**，或整体标记为“待统计模块”。
  - 设计上预留 `DashboardCard` 布局与图表容器，但**不编造字段名**。
- **组件**：`AdminLayout`、`DashboardCard`、`StatTile`、`RevenueChart`（ECharts）、`RecentOrderTable`。

### B-03 订单管理 `/admin/orders` / B-04 订单详情 `/admin/orders/:orderId`

- **功能**：全量订单分页；按状态/日期/订单号筛选；查看详情；管理员取消。
- **接口**：契约列了 `/admin/orders`，**但未定义方法、参数与响应 DTO**（见问题 F-04）。可用替代路径：管理员调用 `GET /orders/{id}`（已支持 Owner/Admin）与 `POST /orders/{id}/cancel`（已支持 Admin）。
- **设计**：B-03 的列表在契约补齐前**不得**依赖猜测的接口；建议先做“按订单号直达详情 + 管理员取消”，列表待契约补齐。

### B-05 住宿资源管理 `/admin/resources`

- **功能**：资源单元列表（编号、名称、类型、容量、状态、支持模式）；新增/编辑；状态切换（`ACTIVE/MAINTENANCE/INACTIVE/RETIRED`）；停用代替删除。
- **接口**：契约列出 `/admin/resources`，**未定义 DTO**（问题 F-04）。当前只读信息可复用公开的 `GET /resources/{id}` 与 `GET /resource-types`。
- **组件**：`AdminLayout`、`SearchFilter`、`DataTable`、`ResourceFormModal`、`ConfirmDialog`。

### B-06 住宿占用日历 `/admin/resources/:resourceUnitId/calendar`

- **功能**：按资源查看某月的占用情况（HELD/CONFIRMED/IN_USE/RELEASED）与维修区间。
- **接口**：**不存在“按资源查占用”的接口**（问题 F-05）。`GET /price-calendar` 只给每日起价，不含占用。
- **设计**：本页标记为 `BLOCKED_BY_CONTRACT`，不做伪数据日历；若需要，需先提交契约变更请求。

### B-07 价格规则管理 `/admin/price-rules`

- **功能**：规则列表、优先级、有效期、操作类型（`FIXED/MULTIPLIER/ADDITION`）、冲突提示；`GET /price-calendar` 预览。
- **接口**：`GET /price-calendar`（公开）、`/admin/price-rules`（契约定义存在，DTO 未定，F-04）。
- **设计**：发布前必须展示“是否与更高优先级规则并列”的校验结果——对应 `PRICE_RULE_CONFLICT` 语义。

### B-08 滑雪场次容量 `/admin/ski-sessions` / B-09 缆车时段 `/admin/lift-slots`

- **功能**：场次/时段列表、容量、`reserved_quantity`、状态切换；新增场次。
- **接口**：读可用公开 `GET /ski/sessions`、`GET /lifts/slots`；写需 `/admin/ski-sessions`、`/admin/lift-slots`（契约列出，DTO 未定，F-04）。
- **设计**：容量进度用 `Progress` 条（已预约/总容量），并说明“查询为快照，下单仍以行锁为准”。

### B-10 装备型号与库存 `/admin/equipment/models` / B-11 装备资产与维修 `/admin/equipment/assets`

- **功能**：型号与库存；资产状态（`AVAILABLE/RESERVED/RENTED/MAINTENANCE/RETIRED`）；维修建档与完成；取件/归还。
- **接口**（**已实现**）：`GET /equipment/models`、`POST /admin/equipment/rentals/{id}/pickup`、`.../return`、`POST /admin/equipment/assets/{id}/maintenance`、`POST /admin/equipment/maintenance/{id}/complete`。
- **缺失**：**没有“列出租赁/资产”的查询接口**（问题 F-06）。取件/归还按钮需要 `rentalId`，而前端无法获得。因此 B-11 在设计上只能：
  - 提供“录入资产编号执行操作”的表单入口（需要 `rentalId` 或 `assetId`），或
  - 标记 `BLOCKED_BY_CONTRACT`，等待列表接口。
- **组件**：`PickupReturnPanel`、`MaintenanceForm`、`IdempotencyActionButton`。

### B-12 核销工作台 `/admin/verify`

- **功能**：输入核销码 → 提交核销 → 展示结果（成功/失败原因）；可重复连续核销。
- **接口**（**已实现**）：`POST /verifications`（`Idempotency-Key`，ADMIN）。
- **组件**：`VerifyForm`、`VerifyResultCard`、`IdempotencyActionButton`。
- **状态映射**：
  - `200` → “核销成功”，显示 `tokenId/orderItemId/verifiedAt/liftSlotId`。
  - `409 ALREADY_VERIFIED` → “该码已被核销”。
  - `409 VERIFICATION_CODE_EXPIRED` / `VERIFICATION_CODE_VOID` / `VERIFICATION_SLOT_MISMATCH` → 对应原因。
  - `404 VERIFICATION_CODE_NOT_FOUND` → “码不存在，请检查输入或复制”。
- **交互**：每次提交**新生成**幂等键；重试同一码时复用上一次未确认的键以避免重复事件。

### B-13 统计分析 `/admin/statistics`

- **功能**：收入、订单量、入住率、核销、装备利用率。
- **接口**：`GET /admin/statistics/overview`（契约列出，DTO 未定，F-03）；`FR-G` 要求的五类指标需要有真实数据源（视图 `v_daily_revenue` 等仍是候选）。
- **设计**：图表只使用**接口真实返回**的字段；P1 阶段先做“已确认口径”的卡片，未确认口径的指标标灰并注明“口径待定”。

### B-14 403 `/admin/forbidden`

- 顾客访问 `/admin/*` 时显示；说明“该页面需要管理员权限”。

## 3. 页面跳转图

见 [FLOWS.md](./FLOWS.md) §4 的 Mermaid 图（`flowchart LR`，C 端 / 登录 / B 端三段）。

## 4. 页面开发优先级

优先级定义：

- **P0**：评分主线闭环（住宿搜索 → 报价 → 订单 → 模拟支付 → 我的订单 → 核销码 → 管理端订单与核销）。全部接口**已实现且有集成测试**。
- **P1**：P0-B 业务（滑雪/缆车/装备/统计）与契约已定义但 DTO 未定的管理页。
- **P2**：体验补充（关于页、404、资料页）。

| 优先级 | 页面 |
|---|---|
| **P0** | C-01、C-02、C-03、C-04、C-07、C-08、C-09、C-10、A-01、A-02、B-01、B-02(骨架)、B-03/B-04(详情与取消)、B-12、B-14 |
| **P1** | C-05、C-06、B-05、B-07、B-08、B-09、B-10、B-11、B-13 |
| **P2** | C-11、C-12、A-03、B-06(待契约) |

排序理由：P0 的所有接口在 `TE-20261201-06/07/11/14` 已有真实 HTTP + PostgreSQL 证据；P1 页面依赖的写接口（资源/价格/场次 CRUD、统计）**契约只给了路径没给 DTO**，先做会产出与后端不一致的猜测型表单。

## 5. 页面依赖的数据与接口汇总

| 页面 | 接口 | 实现状态 |
|---|---|---|
| C-01 | `GET /campgrounds`、`GET /resource-types` | 已实现、有 IT |
| C-02 | `GET /availability/resources` | 已实现、有 IT |
| C-03 | `GET /resources/{id}`、`POST /quotes` | 已实现、有 IT |
| C-04 | `GET /ski/products`、`GET /ski/sessions` | 已实现、有 IT |
| C-05 | `GET /lifts/slots` | 已实现、有 IT |
| C-06 | `GET /equipment/models` | 已实现、有 IT |
| C-07 | `POST /orders` | 已实现、有 IT |
| C-08 | `GET /orders/{id}`、`POST .../payments/simulate` | 已实现、有 IT |
| C-09 | `GET /orders/me` | 已实现、有 IT |
| C-10 | `GET /orders/{id}`、`POST /orders/{id}/cancel` | 已实现、有 IT |
| A-01/A-02 | `POST /auth/login`、`POST /auth/register`、`GET /users/me` | 已实现、有 IT |
| B-02 | `GET /admin/statistics/overview` | **仅契约路径** |
| B-03/B-04 | `/admin/orders`（**无 DTO**）；替代 `GET /orders/{id}` | 替代路径已实现 |
| B-05~B-11 | `/admin/resources` 等 | **仅契约路径** |
| B-11 | `/admin/equipment/*`（写） | 已实现，但**缺少列表查询** |
| B-12 | `POST /verifications` | 已实现、有 IT |
| B-13 | `GET /admin/statistics/overview` | **仅契约路径** |

> “已实现、有 IT” 指后端存在真实 HTTP 集成测试证据（见 `docs/audit/TEST_EVIDENCE.md`），**不代表前端已联调**。

### 2026-12-25 · A 方案管理端实现补记
- B-02/B-13 共用概览，沿用原统计口径，补充每日数据表和业务捷径。订单与住宿表格支持窄屏横向滚动，960px 及以下使用抽屉导航。
- B-10 使用 GET /equipment/models，按营地及北京时间取还区间查询启用型号的可租数量。切换条件清空旧结果。此分支未实现 B-11 资产与维修。
- B-12 通过 ADMIN 路由接入 POST /verifications。核销成功清空输入，仅展示事件、订单项、票证编号、可选时段编号与核销时间。网络失败且未修改输入时重试使用原键。

### 2026-12-25 · 全站路由审查
- A-03 读取当前会话 UserResponse，沿用 AuthBootstrap 的 GET /users/me，不提供编辑。C-11 说明模拟预订边界、混合结算与核销。无权限和不存在页面提供可直接导航的返回链接。
- B-08/09 共用营地、日期与分页组件，按北京时间筛选。沿用顾客端 GET /ski/sessions、GET /lifts/slots，仅返回开放且有余量的场次。显示剩余与总容量，不推断全部占用，不提供写操作。B-11 当前显示未开放提示及库存入口。
- 所有末级路由提供静态标题。站内切换路径时重置滚动并定位主内容，查询参数变化、页内锚点和历史回退不由 PageFrame 强制重置。

### D-034 住宿选价
列表按本页同营地资源批量 POST /quotes，以 resourceUnitId 对应 subtotal。失败提示基础价仅供参考。过夜详情每页七天，每晚独立询价，最多并发三次。占用或未开放的当晚禁选。切换到店日保留晚数，整段重新报价后才能加入行程。日间仍按单日询价。

### D-036
住宿详情显示连住节省与分摊后金额。冬季日票按天选场，可选下一天。含滑雪项目或套餐时结算按 /quotes 重查并汇总节省，纯折扣不触发原价变更提示。订单读取快照。首页、导航、住宿与滑雪页可进入 /packages，日历单晚价不含连住优惠。

### D-037 价格管理
/admin/price-rules 复用营地选择和 ADMIN 权限。住宿日期价为默认页签。住滑套餐按页读取，窄屏将状态、比例及日期合并至名称列。编辑只提交允许的字段和原版本，过期时刷新重编。减免百分数按整数录入，10 表示打九折。
