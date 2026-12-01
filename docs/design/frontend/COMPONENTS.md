# 前端组件规划

状态：`ACCEPTED / COMPONENT SOURCE OF TRUTH`（2026-12-02）。组件列表仍是规划，尚未创建 `frontend/` 工程；历史研究中的同义组件名不得另建第二套实现。

## 0. 拆分原则（防止为组件化而组件化）

保留一个组件的判据（满足其一即可）：

1. **被 ≥2 个页面使用**，且修改需同步；
2. **封装了契约语义**（如解码 `ApiResponse`、生成幂等键、映射状态枚举），散落实现会重复出错；
3. **是一个可独立测试的交互单元**（如金额展示规则、状态标签映射）。

不满足以上任一条的，**直接写在页面内**，不抽象。明确**不**拆分的例子：

- 不会为“标题 + 副标题”造 `SectionHeader`（AntD `Typography` 足够）。
- 不会为每个表格造独立组件——统一用 `DataTable` 包装 AntD `Table`。
- 不会为“一张图片 + 文字”造 `MediaCard`；`ResourceCard` 因承载业务字段而独立，其他卡片内联。
- 不会给每个页面单独造 Layout——`SiteLayout` 与 `AdminLayout` 各一个。

共计划 **21 个可复用组件 + 4 个基础设施模块**。用户任务清单中给出的 21 个名称中：`OrderSummary` 与 `PriceDisplay` 职责重叠、`DatePicker` 属于 AntD 既有能力，处理方式见 §3 的合并说明。

## 1. 目录结构（规划）

```text
frontend/src/
├── app/                 路由表、Providers、守卫
├── pages/
│   ├── public/          首页、住宿、滑雪、缆车、装备
│   ├── checkout/        购物车与订单确认
│   ├── auth/            登录、注册
│   ├── me/              我的订单、订单详情
│   └── admin/           管理端各页
├── components/
│   ├── layout/          SiteHeader, SiteFooter, AdminLayout, AdminSidebar, AdminHeader
│   ├── booking/         BookingSearch, SeasonSwitcher, ResourceFilter, ResourceCard,
│   │                    AvailabilityIndicator, ResourceDetail, PriceDisplay, CartDrawer
│   ├── order/           OrderSummary, OrderStatusTag, VerificationCodeList, CountdownTimer
│   ├── feedback/        EmptyState, ErrorAlert, PageSkeleton, ConfirmDialog
│   └── data/            DataTable, SearchFilter, DashboardCard, StatTile
├── api/                 apiClient, endpoints/*, types/*（由契约生成/手写一次）
├── state/               authStore, cartStore, sessionStore
├── theme/               tokens.css, antdTheme.ts, errorMessages.ts, statusMap.ts
└── styles/
```

## 2. 组件清单

| # | 组件 | 层 | 使用页面 | 职责 | 关键契约依赖 |
|---|---|---|---|---|---|
| 1 | `SiteLayout` | layout | 全部 C 端 | 顶栏 + 内容 + 页脚骨架 | — |
| 2 | `SiteHeader` | layout | 全部 C 端 | 品牌、导航、`CartDrawer` 触发器、用户菜单 | `AuthResponse.user.roles` |
| 3 | `SiteFooter` | layout | 全部 C 端 | 静态信息、联系方式 | — |
| 4 | `Hero` | layout | C-01、C-04 | 首页/冬季落地主视觉（自绘插画 + 文案 + 单一 CTA） | — |
| 5 | `BookingSearch` | booking | C-01、C-02、C-03 窄版、C-04、C-05、C-06 | 日期（+人数+模式）输入并提交，回填自 URL | `stayMode`、`guestCount`、`from/to` |
| 6 | `DateRangePicker` | booking | 由 `BookingSearch` 内部使用 | **封装** AntD `DatePicker.RangePicker`：输出 `Asia/Shanghai` ISO 字符串、禁止过去日期、`DAY_PASS` 强制同日 | `OffsetDateTime` 编码（`+08:00` → `%2B`） |
| 7 | `SeasonSwitcher` | booking | C-01、C-02、C-04 | 夏季/冬季分段控件，写 `?season=` 并驱动导航高亮 | `FR-B`（非全站开关） |
| 8 | `ResourceFilter` | booking | C-02 | 抽屉式筛选：`ResourceKind` 多选、人数、模式；带计数；点“应用”才请求 | `ResourceKind` 枚举、`stayMode` |
| 9 | `ResourceCard` | booking | C-02、C-01 推荐位 | 资源卡：分类插画、名称、类型、容量、模式、起价、可用性 | `ResourceResponse` |
| 10 | `AvailabilityIndicator` | booking | C-02、C-03、C-04、C-05、C-06 | 统一渲染“可预订/仅剩 N/已售罄/未开放” | `remainingCapacity`、`capacity`、`RESOURCE_NOT_OPEN` |
| 11 | `ResourceDetail` | booking | C-03 | 详情主体：信息区 + 日期区 + 报价区 + 加购 | `ResourceResponse` |
| 12 | `PriceDisplay` | booking | C-02~C-06、C-07 | 金额格式化：`¥ 1,280.00`、起价、单价 + 押金、等宽数字 | 金额为字符串 |
| 13 | `PriceBreakdown` | booking | C-03、C-07、C-10 | 逐日/逐规则解释面板 | `dailyPrices[]`（`serviceDate/amount/ruleId/explanation`） |
| 14 | `CartDrawer` | booking | 全部 C 端 | 购物车抽屉：四类行、改数量、删除、去结算；**不持有业务规则** | 本地 `cartStore` |
| 15 | `OrderSummary` | order | C-07、C-08、C-10 | 只读汇总面板：订单号、状态、金额、联系人、四项合计 | `OrderResponse` 聚合；**与 `PriceDisplay` 分工：本组件排布局，`PriceDisplay` 管数值格式** |
| 16 | `OrderStatusTag` | order | C-09、C-10、B-03、B-04 | `OrderStatus` → 文案 + 颜色 + 图标 | `ENUMS.OrderStatus` |
| 17 | `OrderStatusTag.Item` | order | 同上 | `OrderItemStatus` 同构变体 | `ENUMS.OrderItemStatus` |
| 18 | `VerificationCodeList` | order | C-08、C-10 | 明文核销码列表 + 复制 + 有效期 + “仅显示一次”警示 | `VerificationCodeResponse[]` |
| 19 | `CountdownTimer` | order | C-08、C-10 | `expiresAt` 倒计时；到点触发 `onExpired` | `expiresAt` |
| 20 | `AdminLayout` | layout | 全部 B 端 | 侧栏 + 顶栏 + 内容容器（`compact` 密度） | — |
| 21 | `AdminSidebar` | layout | `AdminLayout` 内部 | 分组导航、折叠、当前项高亮 | — |
| 22 | `AdminHeader` | layout | `AdminLayout` 内部 | 页面标题、面包屑、环境角标、用户菜单 | `UserResponse` |
| 23 | `DashboardCard` | data | B-02、B-13 | 标题 + 指标 + 图表插槽 + **口径脚注** | `GET /admin/statistics/overview`（DTO 待定） |
| 24 | `StatTile` | data | B-02 | 单个指标：数值（等宽）+ 环比 + 说明 | 同上 |
| 25 | `DataTable` | data | 全部列表页 | `Table` 封装：`page=0` ↔ `current=1` 换算、loading/empty/error、列宽约定 | `PageResponse` |
| 26 | `SearchFilter` | data | B-03、B-05、B-07~B-11 | 查询条件条：关键字 + 下拉 + 日期 + 重置 | — |
| 27 | `ConfirmDialog` | feedback | 取消订单、停用资源、完成维修 | 危险操作二次确认，支持“需要输入订单号确认”的强确认 | — |
| 28 | `EmptyState` | feedback | 全部 | 图标 + 标题 + 一句建议 + 可选操作 | — |
| 29 | `ErrorAlert` | feedback | 全部 | 业务错误码 → 中文文案 + 可重试 | `errorMessages.ts` |
| 30 | `PageSkeleton` | feedback | 全部 | 页面级骨架（不做骨架碎片化） | — |
| 31 | `IdempotencyActionButton` | infra | C-07、C-08、C-10、B-11、B-12 | 自动管理幂等键生命周期（生成/复用/清除/换键） | `Idempotency-Key` 契约 |

## 3. 与用户清单的差异说明

| 用户清单项 | 处理 | 理由 |
|---|---|---|
| `Header` / `Footer` | 拆为 `SiteHeader`/`SiteFooter` + `AdminHeader`/`AdminSidebar` | 两端视觉与密度不同，混用一套会互相牵制 |
| `Hero` | 保留 | — |
| `BookingSearch` | 保留 | — |
| `DatePicker` | 合并进 `DateRangePicker` | AntD 已有 `DatePicker`，本项目真正需要封装的是“日期区间 → `Asia/Shanghai` ISO 时刻 + 模式约束”这一层语义 |
| `SeasonSwitcher` | 保留（但不做全站开关） | 契约规定季节只是日期规则 |
| `ResourceCard` | 保留 | — |
| `ResourceFilter` | 保留 | — |
| `ResourceDetail` | 保留 | — |
| `PriceDisplay` | 保留 | — |
| `AvailabilityIndicator` | 保留 | — |
| `Cart` | 改为 `CartDrawer` | 购物车以抽屉呈现，避免跳页打断浏览；页面级购物车即 C-07 |
| `OrderSummary` | 保留 | — |
| `OrderStatusTag` | 保留 | — |
| `AdminLayout` | 保留 | — |
| `AdminSidebar` | 保留 | — |
| `AdminHeader` | 保留 | — |
| `DashboardCard` | 保留 | — |
| `DataTable` | 保留 | — |
| `SearchFilter` | 保留 | — |
| `ConfirmDialog` | 保留 | — |

新增（原清单未列但确有必要）：`SiteLayout`、`SiteFooter`、`DateRangePicker`、`PriceBreakdown`、`VerificationCodeList`、`CountdownTimer`、`StatTile`、`EmptyState`、`ErrorAlert`、`PageSkeleton`、`IdempotencyActionButton`。

## 4. 基础设施模块

| 模块 | 职责 | 关键实现约束 |
|---|---|---|
| `apiClient` | Axios 实例；`baseURL=/api/v1`；注入 `Authorization`；解包 `ApiResponse`；把 `ApiError` 统一抛为 `AppError{code,message,fieldErrors,details,traceId}` | 不把 `data` 之外的字段丢给页面；`traceId` 附在错误对象上便于排障 |
| `authStore` | 令牌、`expiresAt`、`UserResponse`；`login/logout/refresh` | 401 统一登出并带 `returnTo`；令牌不进日志 |
| `cartStore` | 四类购物车行为唯一存放点；`expectedTotal` 计算调用后端报价 | 金额不前端求和作为权威；住宿行不含 `quantity` |
| `statusMap.ts` | 所有枚举 → 中文 + 颜色 + 图标 | 与 `docs/ENUMS.md` 一一对应；新增枚举值必须同步 |
| `errorMessages.ts` | 错误码 → 用户文案 + 建议动作 | 覆盖 `API_CONTRACT §4` 全部错误码；未知码回退“操作失败，请稍后重试（{traceId}）” |

## 5. 类型来源

- `frontend/src/api/types/*` 与 `docs/API_CONTRACT.md` §2 的 DTO **一一对应**，字段名使用 camelCase。
- **禁止在页面中重复手写接口类型**（`AGENTS.md §3`）。页面只能引用 `api/types`。
- 后端已有 Java `record` DTO；若后续开启 `SNOWFIELD_OPENAPI_ENABLED=true`，可用 `springdoc` 生成 OpenAPI 后生成 TS 类型，进一步消除手写偏差。**本阶段未启用**，故先用人工对照清单（见 [CONTRACT_AUDIT](./CONTRACT_AUDIT.md)）。
