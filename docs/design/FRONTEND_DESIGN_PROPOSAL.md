# Snowfield Resort 前端设计方案（历史研究参考）

> **实施状态说明（2026-12-02，后加，不改动下文原有内容）**
> 本文件现为 `REFERENCE ONLY / SUPERSEDED FOR IMPLEMENTATION`。其研究内容和 G1~G9 映射继续保留，但路由、色值、组件和优先级不得直接作为实现依据；唯一实施基线是 `docs/design/FRONTEND_DESIGN.md` 及 `docs/design/frontend/DESIGN_UNIFICATION.md`。

> **并行版本说明（2026-12-01，后加，不改动下文原有内容）**
> 本文件是同一设计研究阶段的**另一套并行产物**，与 `docs/design/FRONTEND_DESIGN.md` 及其 `docs/design/frontend/` 子目录**彼此独立、互不替代、互不干扰**，按用户要求两套分开保留。
> - 问题编号：本套沿用 `G1~G9`；另一套使用 `F-01~F-13`。项目正式问题跟踪编号以 `F-01~F-13`（已登记于 `docs/audit/ISSUES.md`）为准；新增 F-13 来自 `FRONTEND_DESIGN_RESEARCH.md` 对装备公共查询参数的代码/契约交叉核对。
> - 参考站点证据的差异：本文件对 Whistler Blackcomb 首页记为可抓取；另一套在本轮实际抓取时得到该站点的错误页，故对 Whistler 只登记搜索摘要级证据。两者不合并、不互相改写。
> - 两套均为**提案**，均未获用户确认，均未创建 `frontend/` 工程。

历史状态：`DRAFT v0.1 / AWAITING USER CONFIRMATION`（2026-12-01）；当前状态：`REFERENCE ONLY`（2026-12-02）。
本方案是 INF-05 前端开工前的历史研究产物，**不是已实现的功能，也不是当前实施基线**；本阶段未修改任何后端、数据库、冻结契约或既有项目结构。

> 关联文档（2026-12-01 合并记录）：另一并行会话产出主文档 `docs/design/FRONTEND_DESIGN.md` + `docs/design/frontend/` 六份附录（含代码级端点核对与 F-01~F-13 问题登记），经用户裁定两套方案**合并保留、互为补充**：本文 Whistler Blackcomb 首页证据与视觉令牌/组件规划/开发批次为补充强项；对方文档 Campspot 深层页面证据与 23 端点代码核对为强项。问题跟踪以 `docs/audit/ISSUES.md` F-01~F-13 为唯一入口，本文 G1~G9 映射见 §9.2 附注。

- 技术栈（冻结，不得更换）：React + TypeScript + Vite + Ant Design + ECharts + React Router + Axios。
- 后端契约基线：`API_CONTRACT v1.0-rc`、`ENUMS v1.0-rc`、`DATABASE_CONTRACT v1.0-rc`。
- 后端实现现状（2026-12-01 `develop`）：认证、住宿目录/可用性/报价/订单、模拟支付、取消、滑雪/缆车容量、文本核销、装备租赁/取还/维修已实现；套餐（PKG-01）与统计（RPT-01）未实现。

---

## 1. 参考网站研究

调研时间：2026-12-01 晚（Asia/Shanghai）。三站均真实访问并提取首页内容；Whistler 购票子页（lift-tickets.aspx）与 Campspot 搜索结果页（/search）为客户端渲染 SPA，本次抓取失败，相关栏目**如实标记 UNVERIFIED，不虚构**。视觉证据限于可合法获取的文本级页面提取；未保存、复制任何网站图片或代码资产。

### 1.1 Whistler Blackcomb

- 官网：https://www.whistlerblackcomb.com/
- 定位：北美最大滑雪度假区官方站（Epic Pass 体系），品牌成熟、信息量大。

| 维度 | 实际观察 |
|---|---|
| 首页布局 | 顶部通告条（雪场开放状态 9:00–15:30、季票截止倒计时、住宿促销横幅）；大图 Hero；核心业务卡片（Passes / Lodging / Lift Tickets / Snow School / Rentals）；冬季活动导览；品牌视频「HOME」；新手指南；页脚含网络摄像头、天气、雪道图等工具入口 |
| 导航结构 | 按业务域分组的一级入口：Passes、Lodging、Lift Tickets、Snow School、Rentals；促销信息常驻通告条 |
| 搜索交互 | 首页内嵌住宿搜索控件：成人/儿童人数步进器（Decrease/Increase Quantity）、滑雪天数步进器、「Search Tickets / Search Lessons / Rent Now」分业务 CTA；课程搜索含首日日期选择（MM/DD/YYYY 校验提示） |
| 资源列表/详情 | 住宿「Browse all properties」入口；具体列表页本次未进入（UNVERIFIED） |
| 预订流程 | 购票子页抓取失败（UNVERIFIED）；首页可见「提前 4 周购票享折扣」「最多省 $100」等动态定价营销话术 |
| 值得借鉴的视觉 | 状态通告条（开放状态/倒计时）营造真实运营感；大图 Hero + 业务卡片网格；品牌内容（视频、故事）提升度假感 |
| 值得借鉴的交互 | 搜索控件按业务线拆分但同屏可达；人数/天数用步进器而非裸输入；错误就地提示（日期格式校验） |
| 不适合本项目 | Epic Pass 会员/积分体系、跨多雪场网络、营销弹窗密度过高、真实支付与保险加购；信息密度对课程项目过重 |

### 1.2 Verbier

- 官网：https://www.verbier.com/
- 定位：瑞士四谷（4 Vallées）度假区门户，「一站式预订」导购站，业务分类清晰。

| 维度 | 实际观察 |
|---|---|
| 首页布局 | 顶部一句话价值主张（Book your Ski Hire, Lift Pass, Bike Hire, Lessons & More）；按业务域分大区块：Ski Passes / Equipment Rental（Ski/Bike/Snowboard 子类）/ Lessons & Activities（课程、滑翔伞、雪鞋徒步）；每区块配一句推荐语 + 「Find out more / Book now」CTA；穿插「Why book via Verbier.com?」信任清单（本地运营、最低价保证、一站式） |
| 导航结构 | 业务域 → 子类两级组织（Equipment 下分 Ski/Bike/Snowboard）；季节双业务（冬季滑雪、夏季山地车）并存 |
| 搜索交互 | 本站以导购为主，实际下单跳转合作商城（skiservice.com / verbier4vallees.ch）；主页无统一搜索框 |
| 滑雪票页（/ski-passes，已实际访问） | 两类主票（4 Vallées 全区票 / Verbier 本地票）对比呈现；价格表按「½–15 天 × 成人/青年/儿童」矩阵；提前 10 天在线购 10% 折扣、团体 15 人 15% 折扣、早鸟价；Pick–Pay–Collect 三步流程说明；SmartMedia 卡（WTP 号在线充值，免排队进闸） |
| 资源列表/详情 | 票种以「主票对比 + 附加票种折叠」组织；装备按运动/风格/水平筛选的描述可见（实际筛选器在外部商城，UNVERIFIED） |
| 值得借鉴的视觉 | 一句话推荐语（pull-quote）+ 大区块分业务呈现；信任清单用 ✔ 列表 |
| 值得借鉴的交互 | 「Pick. Pay. Collect.」把预订流程压缩成三步心智模型；票价矩阵按天数×人群分栏，动态定价透明化；早鸟/提前购折扣直接标价 |
| 不适合本项目 | 跳转到外部商城完成交易（本项目必须站内闭环）；票价矩阵行列过密；营销文案过长 |

### 1.3 Campspot

- 官网：https://www.campspot.com/
- 定位：北美露营/房车/木屋在线预订平台（3200+ 营地），C 端搜索预订体验是核心。

| 维度 | 实际观察 |
|---|---|
| 首页布局 | 极简 Hero：一句「Find your Campspot.」+ 搜索控件；下方「Top Campgrounds Near You / Featured Parks」卡片流；「Ways to Stay」住宿方式分类卡（Cabins & Lodging / RV Sites / Tent Sites，各配图 + 一句话 + 直达搜索链接）；「Why Campspot?」三列卖点；Camp Guide 内容营销；App 下载；按州/省浏览；邮件订阅页脚 |
| 导航结构 | 极简：搜索为核心，分类浏览（Ways to Stay / 按地区）为辅 |
| 搜索交互 | 搜索为首页第一公民；「Ways to Stay」分类卡直接携带 `?campsiteCategory=Lodging / RV Sites / Tent Sites` 参数进搜索页——分类即筛选参数，路径极短 |
| 资源列表 | 搜索结果页抓取失败（UNVERIFIED）；首页卡片展示营地名与图片，详情页链接形如 `/park/<slug>` |
| 资源详情 | 营地详情页本次未进入（UNVERIFIED） |
| 预订流程 | 「Real-time availability」「Book instantly」为核心卖点；天气保障（Sensible Weather）作为结账加购项 |
| 值得借鉴的视觉 | 大量留白 + 大图分类卡；住宿方式三分类的视觉对称呈现；卖点三列网格 |
| 值得借鉴的交互 | 分类卡即筛选入口（Ways to Stay → 带参搜索）；「今晚可订」强调实时库存；长住（Long Term Parks）作为独立入口 |
| 不适合本项目 | 多营地地理搜索/地图找营地（本项目单营地）；App 下载引导、邮件订阅营销、内容博客；天气险加购（属未确认业务） |

### 1.4 研究结论 → 设计方向

三站共识：① 搜索/日期选择是 C 端第一公民；② 业务分类入口直达、文案极简；③ 价格透明（阶梯价、折扣前置）；④ 信任要素（实时库存、保障条款）显性化。本项目据此确定方向：

- **C 端**：以「搜索 + 分类入口」为骨架（学 Campspot 的极简与 Whistler 的分业务搜索控件），价格与规则解释前置（学 Verbier 的透明定价），营造清爽雪山度假感但拒绝营销堆砌。
- **B 端**：参考站均无管理端可公开研究，采用 Ant Design Pro 风格的效率优先布局（侧栏 + 数据表格 + 仪表盘），与 C 端共享品牌色但视觉策略分离。
- **明确不做**：会员/积分、地图找营地、多营地地理搜索、外部商城跳转、营销弹窗、3D/重动画、真实支付、天气险。

---

## 2. 推荐设计方向

**「清爽雪山 · 现代山地度假」**

- 关键词：雪、光、留白、清晰的价格与库存、克制的品牌色。
- C 端：大图 Hero + 统一预订搜索条 + 三类业务入口卡；卡片化资源列表；逐日价格解释直接展示（呼应后端「可解释报价」能力，这是本项目相对真实网站的差异化亮点）。
- B 端：深色侧边栏 + 浅色内容区，表格/表单/图表优先，无装饰性元素。
- 图片策略：不使用参考网站图片（版权与 Louez AGPL 教训，见 DEVELOPMENT.md 风险 7）；v1 用本地占位图/纯色渐变，后续可用合规自生成素材替换。
- 两端共享：品牌色板、字体、圆角/阴影令牌、Ant Design 主题 token（`ConfigProvider` 统一注入）。

---

## 3. 前端页面架构

路由原则：C 端语义化短路径；B 端统一 `/admin/**` 前缀并由角色路由守卫隔离（对应后端 `/admin/**` 需 ADMIN）。所有页面数据均来自 `/api/v1/**`，不得直连数据库。

### 3.1 C 端页面清单

| # | 页面 | Route | 功能 | 依赖数据 / 后端接口 | 主要组件 | 跳转 | 优先级 |
|---|---|---|---|---|---|---|---|
| C1 | 首页 | `/` | Hero、统一预订搜索条（住宿模式/日期/人数）、业务入口（住宿/滑雪/缆车/装备）、精选资源 | `GET /campgrounds`、`GET /resource-types` | Header, Hero, BookingSearch, SeasonSwitcher, ResourceCard, Footer | → C2/C4/C5/C6 | P0 |
| C2 | 住宿搜索结果 | `/lodging?stayMode=&startAt=&endAt=&guestCount=&kind=` | 真实空闲资源分页列表、类型/人数筛选 | `GET /availability/resources` | ResourceFilter, ResourceCard, AvailabilityIndicator, PriceDisplay, Pagination | → C3 | P0 |
| C3 | 住宿资源详情 | `/lodging/:id` | 资源详情、逐日可解释报价、加入购物车 | `GET /resources/{id}`、`POST /quotes`（住宿） | ResourceDetail, PriceDisplay（逐日解释）, QuotePanel | → C7 | P0 |
| C4 | 滑雪票与课程 | `/ski?kind=` | 产品列表（票/课程 Tab）、按日期窗口选场次、余量展示 | `GET /ski/products`、`GET /ski/sessions` | SeasonSwitcher, SessionList, AvailabilityIndicator, PriceDisplay | → C7 | P0-B |
| C5 | 缆车预约 | `/lifts` | 按日期窗口列出缆车时段、余量、选择数量 | `GET /lifts/slots` | SlotList, AvailabilityIndicator, PriceDisplay | → C7 | P0-B |
| C6 | 装备租赁 | `/equipment` | 型号列表、租期选择、实时可用量、租金+押金展示 | `GET /equipment/models` | EquipmentCard, DateRangePicker, PriceDisplay（租金+押金分解） | → C7 | P0-B |
| C7 | 购物车与订单确认 | `/booking/confirm` | 混合购物车汇总、联系人表单、`expectedTotal` 核对、提交订单 | `POST /orders`（携带全部 Selection 数组 + `Idempotency-Key`） | Cart, OrderSummary, ContactForm | → C8；409 `PRICE_CHANGED` 时刷新报价 | P0 |
| C8 | 模拟支付 | `/booking/pay/:orderId` | 订单金额展示、模拟成功/失败、15 分钟过期倒计时 | `POST /orders/{id}/payments/simulate`、`GET /orders/{id}` | PaymentPanel, CountdownTimer, ConfirmDialog | → C9；失败可原地重试（新幂等键） | P0 |
| C9 | 支付结果与核销码 | `/booking/result/:orderId` | 支付结果；成功时**一次性**展示明文核销码并提示保存 | `PaymentResponse.verificationCodes`（仅支付响应当场可得，见 §9 缺口 G2） | ResultPanel, VerificationCodeList | → C10/C11 | P0-B |
| C10 | 我的订单 | `/orders` | 分页订单列表、状态筛选、待支付继续支付/取消 | `GET /orders/me` | OrderList, OrderStatusTag, Pagination | → C11、C8、C3 | P0 |
| C11 | 订单详情 | `/orders/:id` | 明细/价格快照/履约状态、取消（未履约时） | `GET /orders/{id}`、`POST /orders/{id}/cancel` | OrderDetail, OrderStatusTag, ConfirmDialog, PriceDisplay | → C8 | P0 |
| C12 | 登录 | `/login` | 登录；管理员登录后按角色跳 `/admin` | `POST /auth/login` | AuthForm | → C1 或 B1 | P0 |
| C13 | 注册 | `/register` | 注册（仅 CUSTOMER）；成功即签发令牌并登录 | `POST /auth/register` | AuthForm | → C1 | P0 |
| C14 | 账号页（可选） | `/account` | 当前用户信息展示 | `GET /users/me` | UserProfile | — | P2 |

### 3.2 B 端页面清单（ADMIN 路由守卫）

| # | 页面 | Route | 功能 | 依赖数据 / 后端接口 | 主要组件 | 优先级 |
|---|---|---|---|---|---|---|
| B1 | 仪表盘 | `/admin` | 今日订单/收入/入住/核销概览、待办 | `GET /admin/statistics/overview`（**DTO 未冻结，见缺口 G5**） | AdminLayout, DashboardCard, ECharts | P1 |
| B2 | 订单管理 | `/admin/orders` | 全量订单分页、状态/日期筛选、详情、取消 | `GET /admin/orders`（**查询参数未细化，G4**）、`POST /orders/{id}/cancel` | DataTable, SearchFilter, OrderStatusTag | P0 |
| B3 | 订单详情 | `/admin/orders/:id` | 明细、联系人快照、状态历史、取消 | `GET /orders/{id}` | OrderDetail, Timeline | P0 |
| B4 | 资源管理 | `/admin/resources` | 资源单元/类型列表、停用/维修标记、开放规则配置 | `/admin/resources`、`/admin/resource-open-rules`（**CRUD DTO 未细化，G3**） | DataTable, SearchFilter, ConfirmDialog, OpenRuleForm | P0 |
| B5 | 价格管理 | `/admin/pricing` | 价格规则 CRUD、冲突提示、价格日历预览 | `/admin/price-rules`、`GET /price-calendar`（**日历响应 DTO 未细化，G6**） | PriceRuleTable, PriceRuleForm, PriceCalendar | P0 |
| B6 | 滑雪产品/场次 | `/admin/ski` | 产品与场次管理、容量与状态 | `/admin/ski-sessions`（G3） | DataTable, SessionForm | P0-B |
| B7 | 缆车时段 | `/admin/lifts` | 缆车与时段管理、时段价格 | `/admin/lift-slots`（G3） | DataTable, SlotForm | P0-B |
| B8 | 装备运营 | `/admin/equipment` | 型号/库存/资产；取件、归还（含损坏登记）、维修开立与完成 | `/admin/equipment/models`、`/admin/equipment/assets`、`POST /admin/equipment/rentals/{id}/pickup|return`、`POST /admin/equipment/assets/{id}/maintenance`、`POST .../maintenance/{id}/complete`（**租赁检索入口缺失，G7**） | DataTable, RentalActionPanel, MaintenanceForm | P0-B |
| B9 | 核销台 | `/admin/verification` | 文本码录入核销、结果/失败原因展示（ACCEPTED/REJECTED） | `POST /verifications` | VerificationConsole, ResultBanner | P0-B |
| B10 | 统计分析 | `/admin/statistics` | 订单/收入/入住率/核销量图表 | `GET /admin/statistics/overview`（G5） | DashboardCard, ECharts | P1 |

### 3.3 公共组件

见 §7 组件清单。登录态与权限：Axios 拦截器注入 `Authorization: Bearer`；401 统一跳登录并携带回跳地址；403 提示无权限；按 `roles` 渲染 C/B 入口与守卫路由。

### 3.4 页面跳转图

```mermaid
flowchart TD
    subgraph C端
        C1[首页 /] --> C2[住宿搜索 /lodging]
        C1 --> C4[滑雪 /ski]
        C1 --> C5[缆车 /lifts]
        C1 --> C6[装备 /equipment]
        C2 --> C3[资源详情 /lodging/:id]
        C3 --> C7[订单确认 /booking/confirm]
        C4 --> C7
        C5 --> C7
        C6 --> C7
        C7 -->|需登录| C12[登录 /login]
        C13[注册 /register] --> C7
        C12 --> C7
        C7 --> C8[模拟支付 /booking/pay/:id]
        C8 --> C9[结果与核销码 /booking/result/:id]
        C8 -->|失败重试| C8
        C9 --> C10[我的订单 /orders]
        C10 --> C11[订单详情 /orders/:id]
        C11 -->|待支付| C8
        C11 -->|取消| C11
    end
    subgraph B端
        C12 -->|ADMIN| B1[仪表盘 /admin]
        B1 --> B2[订单管理]
        B2 --> B3[订单详情]
        B1 --> B4[资源管理]
        B1 --> B5[价格管理]
        B1 --> B6[滑雪场次]
        B1 --> B7[缆车时段]
        B1 --> B8[装备运营]
        B1 --> B9[核销台]
        B1 --> B10[统计分析]
    end
```

---

## 4. 用户端交互流程

主预订流程（对齐 BUSINESS_FLOWS §1/§2/§3 与 API 契约；查询均为快照，创建订单由服务端事务重算最终裁决）：

```mermaid
flowchart TD
    A[首页选择住宿模式/日期/人数] --> B[GET /availability/resources\n真实空闲分页列表]
    B --> C[选择资源进详情页]
    C --> D[POST /quotes\n逐日价格+规则解释]
    D --> E{继续选购?}
    E -->|滑雪/缆车/装备| F[GET /ski/sessions 或 /lifts/slots 或 /equipment/models\n快照余量,加入购物车]
    E -->|去结算| G[购物车确认\n填写联系人,核对expectedTotal]
    F --> G
    G --> H{已登录?}
    H -->|否| I[登录/注册\n签发30分钟JWT]
    I --> G
    H -->|是| J[POST /orders + Idempotency-Key\n服务端重算价格+锁库存]
    J -->|409 PRICE_CHANGED| G
    J -->|409 冲突/容量不足| K[提示失败项\n整单未创建,调整购物车]
    K --> G
    J -->|201 待支付订单| L[模拟支付页\n15分钟过期倒计时]
    L -->|超时| M[订单EXPIRED\n占用自动释放]
    L -->|模拟失败| L
    L -->|模拟成功| N[订单CONFIRMED\n响应一次性返回明文核销码]
    N --> O[结果页提示保存核销码\n查看订单]
    O --> P[我的订单/订单详情\n可整单取消(全部明细未履约时)]
    P -->|取消| Q[状态CANCELLED\n已付款转模拟退款,占用释放]
```

要点：

- 住宿报价走 `POST /quotes`（当前仅住宿数组启用）；滑雪/缆车/装备价格在列表接口直接返回 `basePrice`（场次/时段/型号价），前端据数量预估 `expectedTotal`，服务端重算兜底，`PRICE_CHANGED` 时以前端刷新报价重确认为准。
- 可用性/余量全部是**查询快照**，UI 必须标注「以下单时实际确认为准」，不得暗示已锁定库存。
- `Idempotency-Key` 由前端生成（uuid），创建订单、支付、取消各持一把，失败重试复用同键。
- 核销码明文只在支付成功响应中出现一次（D-016）：结果页必须强提示「立即保存/截图」，并提供复制按钮；之后无法再次查看（缺口 G2）。
- JWT 30 分钟且无 refresh token：401 后携带回跳地址重新登录；下单/支付等写操作前检测本地过期时间，提前引导续登。

管理端流程见 §5。

## 5. 管理端交互流程

```mermaid
flowchart TD
    A[管理员登录\n同一/auth/login, roles含ADMIN] --> B[路由守卫进入 /admin]
    B --> C[仪表盘\n今日概览+待办]
    C --> D[资源管理\n停用/维修/开放规则]
    C --> E[价格管理\n规则CRUD+冲突校验提示+日历预览]
    C --> F[订单管理\n筛选/详情/整单取消]
    C --> G[滑雪/缆车\n场次时段容量与价格]
    C --> H[装备运营\n取件/归还/维修]
    C --> I[核销台]
    C --> J[统计分析]
    I --> I1[录入文本码+Idempotency-Key]
    I1 -->|ACCEPTED| I2[成功横幅\n场次/时段/核销时刻]
    I1 -->|REJECTED| I3[失败原因\nVOID/EXPIRED/SLOT_MISMATCH]
    I1 -->|NOT_FOUND| I4[提示码不存在]
    H --> H1[检索租赁(见缺口G7)]
    H1 --> H2[取件→订单项IN_USE]
    H2 --> H3[归还→FULFILLED\n可选damage触发维修]
    H3 --> H4[维修完成→资产恢复AVAILABLE]
```

要点：

- 危险操作（取消订单、停用资源、归还登记损坏、完成维修）一律 `ConfirmDialog` 二次确认 + 展示后果文案。
- 价格规则发布失败 `PRICE_RULE_CONFLICT` 时，表单内联展示冲突说明（最高优先级并列），引导调整 `priority`。
- 核销失败码（`VERIFICATION_CODE_VOID/EXPIRED/SLOT_MISMATCH/NOT_FOUND`、`ALREADY_VERIFIED`）映射为可读的 OPERATOR 提示，不展示 SQL/堆栈。
- 装备四端点幂等语义为状态机幂等（D-027）：重复提交返回 `INVALID_STATE_TRANSITION`，UI 将其呈现为「该操作已完成」而非系统错误。

---

## 6. 视觉设计规范

统一通过 Ant Design `ConfigProvider` theme token 注入；自定义 CSS 仅写布局与品牌层，不改组件内部实现。

### 6.1 品牌令牌（两端共享）

| 令牌 | 值 | 用途 |
|---|---|---|
| 主色 Brand Blue | `#1B6CA8` | 主按钮、链接、选中态 |
| 主色 Hover | `#2E86C1` | 悬停 |
| 辅助色 Pine Green | `#2F6B4F` | 成功/可订/确认类语义外的品牌点缀 |
| 强调色 Amber | `#E8833A` | 核心 CTA（立即预订/去支付）、促销标签 |
| 成功 | `#3A7D44` | 可订、ACCEPTED、CONFIRMED |
| 警告 | `#D48806` | 待支付、即将过期、OVERDUE |
| 失败 | `#C0392B` | 冲突、失败、取消 |
| 信息/中性 | `#5B7A99` | 次级信息、HELD 占用 |
| 文本主 | `#1F2937` | 正文 |
| 文本次 | `#6B7280` | 辅助说明 |
| 边框 | `#E5EAF0` | 分隔 |

字体：`-apple-system, "Segoe UI", "PingFang SC", "Hiragino Sans GB", "Microsoft YaHei", sans-serif`；数字与价格加 `font-variant-numeric: tabular-nums` 保证表格对齐。

字级：12（辅助）/ 13（表格正文、表单）/ 14（正文）/ 16（卡片标题）/ 20（区块标题）/ 24（页面标题）/ 32（Hero 副标）/ 48（Hero 主标，仅 C 端）。

间距：4 的倍数体系 — 8（组件内）/ 16（卡片内边距）/ 24（卡片间距）/ 32（区块）/ 48（页面区块）。页面最大宽度：C 端 1200px 居中；B 端内容区自适应。

### 6.2 C 端规范

- 背景：雪白 `#F7FAFC`；卡片纯白 `#FFFFFF`；Hero 使用深蓝渐变（`#0F2A43 → #1B6CA8`）+ 占位山景图，文字反白。
- 卡片：圆角 12px；阴影 `0 2px 8px rgba(15,42,67,0.08)`，悬停 `0 6px 16px rgba(15,42,67,0.12)`；图片区 16:9。
- 按钮：圆角 8px；主 CTA 用强调色 Amber（每屏至多一个）；次级用 Brand Blue 描边。
- 搜索条：悬浮卡片式（负 margin 压在 Hero 下缘），字段：住宿模式（过夜/日营）、日期区间、人数、资源类型（可选）；错误就地提示。
- 价格展示：大字号金额 + 币种符号 `¥`；逐日解释用可展开列表（服务日、金额、规则说明），对齐后端 `dailyPrices[].explanation`。
- 库存指示：`AvailabilityIndicator` 三态 — 充足（绿点）、紧张（橙点 + 剩余数）、不可订（灰）。
- 状态标签（订单）：PENDING_PAYMENT=橙「待支付」、CONFIRMED=绿「已确认」、IN_USE=蓝「使用中」、COMPLETED=青「已完成」、CANCELLED=灰「已取消」、EXPIRED=灰红「已过期」。
- 响应式（移动优先）：≥1200 四列卡片 / 992–1199 三列 / 768–991 两列 / <768 单列、搜索条改纵向堆叠、Header 折叠为抽屉菜单。
- 禁用：3D、粒子、视差滚动、自动轮播多于 3 张、任何营销弹窗。

### 6.3 B 端规范

- 布局：深色侧边栏 `#0F2A43`（宽 232，可折叠 64）+ 浅色内容区 `#F5F6F8`；顶栏含面包屑与账号菜单。
- 卡片：圆角 8px；阴影 `0 1px 4px rgba(15,42,67,0.06)`；表格页卡片无阴影仅边框。
- 表格：13px、行高 48、斑马纹关闭、操作列右对齐；批量危险操作禁用。
- 表单：垂直标签、必填星标、服务端 `fieldErrors` 内联回填；金额输入走 `InputNumber` + 两位小数校验，提交前转字符串。
- 状态标签：与 C 端同一映射表，另加 RentalStatus（RESERVED 蓝 / PICKED_UP 青 / OVERDUE 红 / RETURNED 绿 / CANCELLED 灰）、PaymentStatus、VerificationStatus。
- 图表：ECharts 淡色网格、品牌蓝为主系列色；**不使用红涨绿跌等金融配色语义**（本项目非金融场景，涨跌色按中性处理）。
- 响应式：桌面优先，最小可用宽度 1024；窄屏提示「请使用桌面端管理」。

---

## 7. 前端组件规划

原则：只为真实复用（≥2 个页面）或明显关注点分离而抽象；不过度拆分。Ant Design 组件直接用，不在本清单重复。

### 7.1 公共/品牌组件（两端共享）

| 组件 | 职责 | 说明 |
|---|---|---|
| `PriceDisplay` | 金额渲染（字符串十进制 → ¥ 格式化、tabular-nums）；可选逐日解释展开 | 冻结契约金额均为字符串，禁止前端转 number 累加 |
| `OrderStatusTag` / `StatusTag` | 订单/订单项/支付/租赁/核销状态 → 颜色+文案映射 | 枚举值与 ENUMS.md 严格同源（TypeScript union 类型） |
| `AvailabilityIndicator` | 余量三态点 | C2/C4/C5/C6 复用 |
| `ConfirmDialog` | 危险操作二次确认 + 后果文案 | 取消订单、停用、归还损坏、完成维修 |
| `ErrorState` / `EmptyState` / `Loading` | 四类页面状态（loading/empty/error/success）统一骨架 | 满足 AGENTS.md §8 前端门禁 |
| `ApiError` 处理 | Axios 拦截器：401 跳登录、403 提示、409/422 业务码映射文案 | 单一错误处理事实源 |

### 7.2 C 端组件

| 组件 | 职责 |
|---|---|
| `Header` / `Footer` | 品牌导航（住宿/滑雪/缆车/装备/我的订单/登录态菜单）；页脚营地信息与联系方式占位 |
| `Hero` | 首页大图 + 主标语 |
| `BookingSearch` | 统一搜索条：StayMode、日期区间、人数、资源类型；提交跳 `/lodging` 带查询参数（URL 时区 `+` 按 `%2B` 编码） |
| `SeasonSwitcher` | 冬季/夏季业务导览切换（纯展示分流，不是全局开关——契约明确季节按日期生效） |
| `ResourceCard` | 资源卡：图、名、类型、容量、起价、AvailabilityIndicator |
| `ResourceFilter` | 类型/人数/模式筛选（映射 `ResourceAvailabilityQuery`） |
| `ResourceDetail` | 详情页主体：图集占位、属性、报价面板 |
| `QuotePanel` | `POST /quotes` 触发与逐日解释展示 |
| `Cart` | 混合购物车（住宿/场次/时段/装备条目 + 数量编辑），本地状态 + 页面级持久化 |
| `OrderSummary` | 订单金额汇总与 `expectedTotal` 展示 |
| `ContactForm` | 联系人姓名/电话（创建订单必填快照） |
| `PaymentPanel` | 模拟支付（成功/失败选择、倒计时、结果反馈） |
| `VerificationCodeList` | 支付成功后一次性核销码展示 + 复制 |

### 7.3 B 端组件

| 组件 | 职责 |
|---|---|
| `AdminLayout` | 侧边栏 + 顶栏 + 内容 Outlet + 角色守卫 |
| `AdminSidebar` / `AdminHeader` | 菜单（按 §3.2 B1–B10）、面包屑、账号 |
| `DashboardCard` | 指标卡（今日订单、收入、入住数、核销数） |
| `DataTable` | 服务端分页表格封装（`page=0&size=20` 契约） |
| `SearchFilter` | 表格页筛选栏（状态/日期/关键字） |
| `VerificationConsole` | 文本码录入 + 核销结果横幅（ACCEPTED/REJECTED/NOT_FOUND） |
| `PriceCalendar` | 月历格每日起价（依赖 G6 契约细化后实现） |
| `RentalActionPanel` | 取件/归还/维修操作面板（含 damage 表单） |

不做：全局状态库（v1 用 React Context + hooks 足够，不引入 Redux/Zustand 等新依赖）、自研表格/表单库、UI 动效库。

---

## 8. 页面开发优先级

对齐 P0-A → P0-B → P1 门禁（PROJECT_SCOPE §3）与任务板（INF-05 → INF-06 → UI-01 → UI-02 → UI-03 → SKI/LIFT/EQ/VER 前端 → RPT-01）：

| 批次 | 内容 | 页面 | 验收关联 |
|---|---|---|---|
| 0 | 工程初始化 | Vite/TS/AntD/Router/Axios、主题 token、错误处理、四类页面状态骨架 | INF-05/INF-06（需用户确认本方案后开工） |
| 1 | 认证 + 住宿主闭环 | C12/C13/C1/C2/C3/C7/C8/C10/C11 | UI-01、UI-02 |
| 2 | 管理端住宿运营 | B2/B3/B4/B5 | UI-03 |
| 3 | 冬季 + 装备 C 端 | C4/C5/C6/C9 | SKI/LIFT/EQ 前端 |
| 4 | 管理端冬季/装备/核销 | B6/B7/B8/B9 | VER/EQ 管理端 |
| 5 | 统计与仪表盘 | B1/B10 | RPT-01（依赖后端统计实现与契约细化） |
| 6 | 打磨 | 响应式复查、C14（可选）、性能与可访问性 | DOC-01 演示准备 |

---

## 9. 与数据库及后端契约核对

核对基线：`API_CONTRACT v1.0-rc`、`ENUMS v1.0-rc`、`DATABASE_CONTRACT v1.0-rc`（V1~V10）、`BUSINESS_FLOWS.md`（2026-12-01 版）。结论：**页面架构与冻结契约总体一致，无需改契约即可覆盖 P0-A 主闭环**；以下缺口只登记，不在本阶段修改契约。

### 9.1 一致性确认（无冲突）

- 认证：`/auth/register`（仅 CUSTOMER）+ `/auth/login` + JWT 30 分钟，与 C12/C13/B 端入口设计一致；管理端无独立注册页（ADMIN 由后端种子数据授予）。
- 资源分类：`ResourceKind` 五值（GRASS_SITE/PLATFORM_SITE/RV_SITE/HOMESTAY_ROOM/CABIN）→ 住宿筛选与 Campspot 式「Ways to Stay」分类卡一一对应；冬季业务（SKI_TICKET/SKI_LESSON/LIFT_SLOT/EQUIPMENT_RENTAL）与 `OrderItemType` 对应。
- 日期与库存：可用性/场次/时段/装备接口均为快照语义，UI 文案已按此设计；15 分钟待支付过期 → 支付页倒计时。
- 动态价格：`POST /quotes` 逐日解释 → C3 `QuotePanel`；价格日历 → B5（依赖 G6）。
- 订单：混合购物车单事务、整单支付/整单取消、`expectedTotal` 与 `PRICE_CHANGED` → C7/C8 流程一致；幂等键由前端生成符合契约。
- 订单状态机（PENDING_PAYMENT→CONFIRMED→IN_USE→COMPLETED / CANCELLED / EXPIRED）→ `OrderStatusTag` 映射表完整覆盖。
- 模拟支付：`desiredOutcome` 成功/失败 + 幂等重放语义 → C8 交互一致。
- 核销：文本码（P0，QR 为 P1）→ B9 核销台只设计文本录入，不含扫码。
- 统计：B1/B10 依赖 `/admin/statistics/overview`，路径已在契约中，DTO 未细化（G5）。

### 9.2 契约缺口登记（只记录，不自行变更）

| ID | 严重度 | 缺口 | 影响 | 建议处理 |
|---|---|---|---|---|
| G1 | P2 | 契约无「订单项级核销状态」在 `GET /orders/{id}` 中的直接字段（核销码状态需从支付响应/核销事件侧理解） | C11 展示「票已核销/未核销」需额外约定 | RPT/VER 后端收尾时在契约中明确订单详情是否暴露 `verificationStatus` |
| G2 | P2 | 明文核销码仅首次支付响应一次性返回（D-016），无任何事后查询端点 | 「订单核销信息查看」只能保存一次性凭证；C11 无法再次展示码 | 属已冻结安全决策，UI 以「一次性展示+提示保存」适配；如需事后可查须走 contract-change 流程另行评估 |
| G3 | P2 | `/admin/resources`、`/admin/resource-open-rules`、`/admin/price-rules`、`/admin/ski-sessions`、`/admin/lift-slots` 仅列出路径，请求/响应 DTO、分页与筛选参数未细化 | B4–B7 无法在无契约补充时开始联调 | 管理端后端实现时同步细化契约（走 contract-change） |
| G4 | P2 | `/admin/orders` 筛选/排序参数未定义（顾客侧 `/orders/me` 已明确分页） | B2 筛选设计待后端确认 | 同上 |
| G5 | P2 | `/admin/statistics/overview` 响应结构未定义，统计口径未冻结（RPT-01 TODO） | B1/B10 排期在批次 5 | 后端 RPT-01 设计时冻结口径后再开工 |
| G6 | P2 | `/price-calendar` 请求/响应 DTO 未细化（仅一行端点描述） | B5 日历预览暂缓联调，先做规则表格 | 随价格管理后端实现细化 |
| G7 | P2 | 装备取件/归还端点以 `{id}` 为路径参数，但契约中无「按订单/按资产检索租赁记录」的 GET 端点 | B8 操作员无法定位 rental id | 装备管理端收尾时补检索端点或明确从订单详情跳转携带 |
| G8 | P3 | `POST /quotes` 当前仅住宿数组启用，其他类型返回 422 | C4/C5/C6 价格确认依赖列表价 + `expectedTotal` 服务端重算，不走报价接口 | UI 按此设计；若后续启用全类型报价再升级 |
| G9 | P3 | 套餐 `packageSelections` 仍为 422（PKG-01 TODO） | v1 前端不设计套餐选购入口 | 套餐后端落地后另行设计，不预留伪入口 |

另注意（非缺口，属设计约束）：URL 查询参数中带时区 `+` 必须编码为 `%2B`（D-012 备注）；金额字符串化；匿名可用性查询为 Public 但下单必须登录；B 端删除有历史的主数据一律「停用」而非删除（UI 只提供停用操作）。

**附注（2026-12-01 合并）**：G1~G9 与并行会话登记在 `docs/audit/ISSUES.md` 的 F-01~F-13 的映射 — G1/G2→F-02、G3→F-04、G4→F-01/F-04、G5→F-03、G6→F-11、G7→F-06、G8→F-10、G9→F-12。F 侧另补充了本文未覆盖的 F-05（房态占用/维修区间查询）、F-07（图片字段）、F-08/F-09（`OrderItemResponse` 缺 `equipment` 子对象及逾期感知）、F-13（装备公共查询参数未写入 API 契约），问题跟踪一律以 ISSUES.md 为准。

---

## 10. 风险与未确定问题

1. **方案待确认**：本方案全部内容（信息架构/页面清单/视觉令牌/交互流程）须经用户确认后才可进入 INF-05；确认前仓库不出现 `frontend/` 目录。
2. **缺口 G1–G7 的裁定责任**：均属后端/契约事项，本阶段不处理；进入对应后端任务时由项目负责人按 contract-change 流程裁定。
3. **图片素材**：无合规真实山景图库；v1 用占位/渐变，若用 AI 生成或正版图库需另行确认来源与许可。
4. **JWT 30 分钟无 refresh**：长停留页面（如装备运营）需处理会话中途过期；是否需要「记住我」超出契约，不自行扩展。
5. **管理端窄屏**：移动端管理体验不在 v1；需确认可接受。
6. **单营地**：契约支持多营地列表，UI 默认单营地直通（`GET /campgrounds` 取第一个启用营地）；多营地选择器不预建。
7. **UNVERIFIED 项**：Whistler 购票子页与 Campspot 搜索/详情页未能抓取，其借鉴点仅基于首页可见事实；后续若需更深对标可在浏览器环境人工复核。

## 11. 下一阶段实施计划（确认后执行）

1. 用户确认/修订本方案（设计方向、页面清单、关键交互、视觉令牌）。
2. 从最新 `develop` 创建 `feature/frontend`，初始化 Vite + React + TS + AntD + ECharts 工程（INF-05），lint/build 通过并提 PR。
3. 按 §8 批次 0→1 实现基础设施与住宿主闭环，真实接口联调（禁止长期 Mock 冒充完成）；每批走 feature PR + 自审 + 测试证据 + 文档闭环。
4. 批次 2–5 按后端就绪度推进；遇 G1–G7 缺口先走契约流程再联调。
5. 全程遵守 AGENTS.md §11 完成清单与 project-governance Skill。
