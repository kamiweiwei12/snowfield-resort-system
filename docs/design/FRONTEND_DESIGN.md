# Snowfield Resort 前端设计方案（阶段交付）

状态：`PROPOSED / AWAITING USER CONFIRMATION`（2026-12-01）
阶段：前端正式开发前的**设计研究阶段**。本文与其附录**不是已完成的代码、测试或业务功能**。尚未创建 `frontend/` 工程，未改动后端、数据库、迁移、冻结合同或现有项目结构。

> **并行版本说明（2026-12-01）**：同一设计阶段另有一套并行产物 `docs/design/FRONTEND_DESIGN_PROPOSAL.md` 与 `docs/design/FRONTEND_DESIGN_RESEARCH.md`。经用户确认，两套**分开保留、互不干扰、互不替代**。本文这一套的问题编号为 `F-01~F-13`，并作为项目正式问题跟踪编号登记于 `docs/audit/ISSUES.md`；`PROPOSAL` 沿用 `G1~G9`，`RESEARCH` 的 `FQ-*` 只是补充核对标签并已映射到正式 `F-*`。两套在参考站点证据上存在差异（Whistler Blackcomb 抓取结果不同），均按各自实际执行如实记录，未相互改写。

---

## 0. 一句话方案

C 端做“一本安静的雪山度假画册 + 一个常驻的预订搜索条”，B 端做“一块干净的运营操作台”；两端共用一套冷色品牌令牌，季节不是全站开关而是导航与筛选入口，一切价格、库存与状态以上述冻结契约为唯一事实来源。

## 1. 参考资料

见 [REFERENCE_RESEARCH.md](./frontend/REFERENCE_RESEARCH.md)。本阶段实际抓取的站点：

| 站点 | 链接 | 证据等级 | 抓取结果 |
|---|---|---|---|
| Campspot 首页 | <https://www.campspot.com/> | `A-FETCHED` | 首页搜索栏三段式（Where/When/Who）、Ways to Stay 分类、信任点 |
| Campspot 搜索页 | <https://www.campspot.com/search?campsiteCategory=Lodging> | `A-FETCHED` | 筛选抽屉结构（类型/价格/设施/距离）与排序 |
| Campspot 营地详情 | <https://www.campspot.com/park/whispering-hills-rv-park> | `A-FETCHED` | 图集、设施、站内 Check Availability、按类型分组的可用营位与起价 |
| Campspot 营位选择 | <https://www.campspot.com/whispering-hills-rv-park/site/3176> | `A-FETCHED` | 两步式“Trip Details → Choose your site”与地图/表格双视图 |
| Campspot 管理软件 | <https://software.campspot.com/> | `A-FETCHED` | B 端功能分组（Growth / Management / Marketing / Guest / Data） |
| Verbier 首页 | <https://www.verbier.com/> | `A-FETCHED` | 两段式导航（In resort / Ski & Snow）、购物车计数、单句主张 |
| Verbier 滑雪票 | <https://www.verbier.com/ski-passes> | `A-FETCHED` | 页内锚点目录、Discover/Prices/Book 三段主张 |
| Verbier 住宿列表 | <https://www.verbier.com/chalets> | `A-FETCHED` | 大图 + 名称 + View 的极简卡片（不带价格） |
| Verbier 4Vallées 商店 | <https://verbier4vallees.ch/en/online-shop/tickets> | `A-FETCHED` | 票种类别 + 区域 + 单/多日分组、天气与运营状态条 |
| Whistler Blackcomb | <https://www.whistlerblackcomb.com/> | `B-SEARCH` | **网页正文抓取失败（站点错误页）**，仅搜索摘要 |

未取得：三个站点的截图、色值、字号、动效参数。**本文所有视觉规范均为本项目原创**，不宣称与参考站点一致。详见 REFERENCE_RESEARCH §6“未取得或未验证的内容”。

## 2. 最终推荐设计方向

**Alpine Clarity（雪线之上，营火之侧）**

| 维度 | 用户端 | 管理端 |
|---|---|---|
| 隐喻 | 度假区画册 | 运营操作台 |
| 首屏 | 全幅自绘雪山插画 + 一句话 + 一个搜索条 | 六个指标卡 + 一张趋势图 |
| 信息密度 | 松（`comfortable`） | 紧（`compact`） |
| 主色使用 | 标题、主按钮、链接 | 表格选中、侧栏高亮、主按钮 |
| 图片 | 大图承载情绪 | **不使用图片**，用数据与状态色 |
| 字体 | 衬线大标题 + 无衬线正文 | 全部无衬线 + 等宽数字 |
| 圆角 | 12px | 8px |
| 阴影 | 悬停时轻微 | 基本不用 |

共同不变量：同一色板、同一字体栈、同一 `antdTheme`、同一状态标签语言、同一 `apiClient`、同一错误文案表。

## 3. 前端页面结构

见 [PAGE_ARCHITECTURE.md](./frontend/PAGE_ARCHITECTURE.md)。

```text
C 端  /                首页
      /stay            住宿列表（按类型汇总 / 具体单元两种视图）
      /stay/:id        住宿详情 + 实时报价
      /ski             滑雪票与课程场次
      /ski/lifts       缆车时段
      /ski/rental      装备租赁
      /checkout        购物车 + 订单确认
      /orders/:id/pay  模拟支付
      /me/orders, /me/orders/:id   我的订单与核销信息
身份  /login  /register  /me/profile(只读)
B 端  /admin/login   /admin   /admin/orders[/:id]
      /admin/resources [/ :id/calendar]   /admin/price-rules
      /admin/ski-sessions   /admin/lift-slots
      /admin/equipment/models   /admin/equipment/assets
      /admin/verify   /admin/statistics   /admin/forbidden
```

## 4. C 端页面清单

| # | 页面 | Route | 主要接口 | 优先级 | 契约状态 |
|---|---|---|---|---|---|
| C-01 | 首页 | `/` | `GET /campgrounds`、`GET /resource-types` | P0 | 已实现 |
| C-02 | 住宿列表 | `/stay` | `GET /availability/resources` | P0 | 已实现 |
| C-03 | 住宿详情 | `/stay/:resourceUnitId` | `GET /resources/{id}`、`POST /quotes` | P0 | 已实现 |
| C-04 | 滑雪票 | `/ski` | `GET /ski/products`、`GET /ski/sessions` | P0 | 已实现 |
| C-05 | 缆车时段 | `/ski/lifts` | `GET /lifts/slots` | P1 | 已实现 |
| C-06 | 装备租赁 | `/ski/rental` | `GET /equipment/models` | P1 | 已实现 |
| C-07 | 订单确认 | `/checkout` | `POST /orders` | P0 | 已实现（`expectedTotal` 依赖见 F-10） |
| C-08 | 模拟支付 | `/orders/:orderId/pay` | `GET /orders/{id}`、`POST .../payments/simulate` | P0 | 已实现 |
| C-09 | 我的订单 | `/me/orders` | `GET /orders/me` | P0 | 已实现（无筛选参数，F-01） |
| C-10 | 订单详情 | `/me/orders/:orderId` | `GET /orders/{id}`、`POST .../cancel` | P0 | 已实现（无核销码字段 F-02、无装备子对象 F-08） |
| C-11 | 关于 | `/about` | — | P2 | 静态 |
| C-12 | 404 | `*` | — | P2 | 静态 |

## 5. B 端页面清单

| # | 页面 | Route | 主要接口 | 优先级 | 契约状态 |
|---|---|---|---|---|---|
| B-01 | 管理员登录 | `/admin/login` | `POST /auth/login` | P0 | 已实现 |
| B-02 | 仪表盘 | `/admin` | `GET /admin/statistics/overview` | P0（骨架） | **DTO 未定义 F-03** |
| B-03 | 订单管理 | `/admin/orders` | `/admin/orders` | P0（有限） | **DTO 未定义 F-04**；先用详情直达 |
| B-04 | 订单详情 | `/admin/orders/:orderId` | `GET /orders/{id}`、`POST /orders/{id}/cancel` | P0 | 已实现（Admin 可读/可取消） |
| B-05 | 住宿资源 | `/admin/resources` | `/admin/resources` | P1 | **DTO 未定义 F-04** |
| B-06 | 占用日历 | `/admin/resources/:id/calendar` | 无 | P2 | **无接口 F-05** |
| B-07 | 价格规则 | `/admin/price-rules` | `/admin/price-rules`、`GET /price-calendar` | P1 | **DTO 未定义 F-04；价格日历未实现 F-11** |
| B-08 | 滑雪场次 | `/admin/ski-sessions` | `/admin/ski-sessions` | P1 | **DTO 未定义 F-04**（读可走公开接口） |
| B-09 | 缆车时段 | `/admin/lift-slots` | `/admin/lift-slots` | P1 | **DTO 未定义 F-04**（读可走公开接口） |
| B-10 | 装备型号 | `/admin/equipment/models` | `GET /equipment/models` | P1 | 只读已实现，写**DTO 未定义** |
| B-11 | 装备资产与维修 | `/admin/equipment/assets` | 四个 `POST /admin/equipment/*` | P1 | 写已实现，**缺查询接口 F-06** |
| B-12 | 核销工作台 | `/admin/verify` | `POST /verifications` | P0 | 已实现 |
| B-13 | 统计分析 | `/admin/statistics` | `GET /admin/statistics/overview` | P1 | **DTO 未定义 F-03** |
| B-14 | 无权限 | `/admin/forbidden` | — | P0 | 静态 |

## 6. 页面跳转图

见 [FLOWS.md](./frontend/FLOWS.md) §4。摘要：

```text
首页 ─┬─ /stay ── /stay/:id ─┐
      ├─ /ski ── /ski/lifts ─┤
      ├─ /ski/rental ────────┴─ /checkout ─ /orders/:id/pay ─ /me/orders/:id
      ├─ /login ⇄ /register                              ↑
      └─ /login ─ /me/orders ─────────────────────────────┘

/admin/login ─┬─ /admin/forbidden（非 ADMIN）
              └─ /admin ─┬─ /admin/orders ─ /admin/orders/:id
                         ├─ /admin/resources ─ /admin/resources/:id/calendar
                         ├─ /admin/price-rules / ski-sessions / lift-slots
                         ├─ /admin/equipment/models ⇄ /admin/equipment/assets
                         ├─ /admin/verify
                         └─ /admin/statistics
```

## 7. 用户预订流程

见 [FLOWS.md](./frontend/FLOWS.md) §1。核心路径：

```text
首页 → 季节入口 → 日期/人数 → 资源或场次列表 → 详情与逐日报价
     → 加入购物车 → 订单确认（登录拦截）→ POST /orders
     → 模拟支付 → 一次性核销码 → 我的订单 → 到店核销
```

失败分支全部有明确落点：`PRICE_CHANGED`（展示新价、换幂等键重提）、`BOOKING_CONFLICT`/`CAPACITY_EXCEEDED`/`INVENTORY_INSUFFICIENT`（整单失败、高亮冲突项）、`ORDER_EXPIRED`（禁用支付）、网络超时（复用同一幂等键重试）。

## 8. 管理流程

见 [FLOWS.md](./frontend/FLOWS.md) §2、§3。

```text
管理员登录 → 仪表盘 → { 订单：查看/取消（受 D-028 阻断规则约束）
                      资源/价格/容量：维护（契约 DTO 待补）
                      装备：取件 → 归还（可选损坏→维修）→ 完成维修
                      核销：输入码 → 结果分类提示 → 连续核销 }
```

所有写操作都经 `IdempotencyActionButton` 管理幂等键；状态变更只通过明确动作按钮，前端不提供任意状态提交。

## 9. 视觉设计规范

见 [VISUAL_SPEC.md](./frontend/VISUAL_SPEC.md)。要点：

- 主色 `#1F4E5F`（冰川深青），辅助 `#C4622D`（营火赭，仅强调）、`#6FA8B8`（冰湖）、`#3F6B4F`（松针）。
- 背景：C 端纯白 + 雪面 `#F2F6F7`；B 端画布 `#F7F8F9`。
- 字体：`Inter` + `Noto Sans SC`；C 端标题用 `Newsreader` 衬线；金额等宽数字。
- 字号：C 端 Display 48 / H1 36 / H2 28 / Body 15；B 端 Page 24 / Body 14 / Metric 32。
- 间距 4px 网格，C 端区块 64~96px，B 端 16~24px。
- 圆角 4/6/8/12，阴影三档，按钮五型（Primary/Secondary/Text/Danger/Disabled）。
- 表格无斑马行、数字右对齐、状态列固定宽度、无批量勾选（无批量接口）。
- 状态标签：C 端小方角标签，B 端左竖条 + 浅底。
- 响应式断点 576/768/1024/1440，最小支持 360px。
- 动效仅 150~200ms 颜色与阴影过渡，尊重 `prefers-reduced-motion`。

## 10. 组件清单

见 [COMPONENTS.md](./frontend/COMPONENTS.md)。**21 个可复用组件 + 4 个基础设施模块**：

C 端骨架 `SiteLayout` / `SiteHeader` / `SiteFooter` / `Hero`；
预订 `BookingSearch`（内含 `DateRangePicker`）/ `SeasonSwitcher` / `ResourceFilter` / `ResourceCard` / `AvailabilityIndicator` / `ResourceDetail` / `PriceDisplay` / `PriceBreakdown` / `CartDrawer`；
订单 `OrderSummary` / `OrderStatusTag`（含 `.Item`）/ `VerificationCodeList` / `CountdownTimer`；
B 端 `AdminLayout` / `AdminSidebar` / `AdminHeader` / `DashboardCard` / `StatTile` / `DataTable` / `SearchFilter`；
通用 `ConfirmDialog` / `EmptyState` / `ErrorAlert` / `PageSkeleton`；
基础 `apiClient` / `authStore` / `cartStore` / `statusMap`+`errorMessages`，以及横向能力组件 `IdempotencyActionButton`。

明确不拆分：不为“标题+副标题”造 `SectionHeader`，不为每个表格造组件，不为每页造 Layout。

## 11. 页面开发优先级

| 阶段 | 内容 | 前置条件 |
|---|---|---|
| **P0-a 地基** | INF-05：Vite 工程、TS strict、路由、`antdTheme`、`apiClient`、`authStore`、错误文案表、`StatusMap` | 用户确认本方案 |
| **P0-b 用户主流程** | C-01/C-02/C-03/C-04/C-07/C-08/C-09/C-10 + A-01/A-02 | P0-a；F-10 需负责人给出处理方式 |
| **P0-c 管理主流程** | B-01/B-04/B-12/B-14 + B-02 骨架 | P0-a；B-02 依赖 F-03 |
| **P1-a 冬季扩展** | C-05/C-06 | 契约已具备 |
| **P1-b 管理 CRUD** | B-05/B-07/B-08/B-09/B-10/B-11/B-13 | **必须先补 F-04/F-06 契约** |
| **P2** | C-11/C-12/A-03/B-06 | F-05 |

## 12. API 与数据库契约核对

见 [CONTRACT_AUDIT.md](./frontend/CONTRACT_AUDIT.md)。结论：

- 23 个后端端点已实现且有真实 HTTP/PostgreSQL 证据；前端 P0 主流程可以**完整闭环**。
- **13 个契约/消费者问题**已登记（F-01~F-13），其中 4 个 HIGH：F-02（核销码不可再次查看）、F-03（统计 DTO）、F-04（管理端 CRUD DTO）、F-06（装备查询接口缺失）；F-13 记录装备公共查询参数未写入 API 契约。
- **未修改任何公共契约**。所有修复建议都标注为“待批准”。

## 13. 风险与未确定问题

### 13.1 需要用户决定的问题

| # | 问题 | 建议默认值 |
|---|---|---|
| Q1 | 设计方向是否采用 “Alpine Clarity”？ | 采用 |
| Q2 | 页面结构（C 端 12 页 / B 端 14 页）是否接受？ | 接受，B-03/B-06 先做有限版本 |
| Q3 | 核销码“仅显示一次”（F-02）在 UI 上如何兜底？ | 支付成功页强制提示 + 一键复制 + 订单详情显示“已签发但明文不可再次查看” |
| Q4 | F-10 的 `expectedTotal`：滑雪/缆车/装备无报价接口时前端如何取值？ | 前端按已知单价求和并提示“最终以服务端重算为准”；或提交前先补报价接口 |
| Q5 | F-03/F-04/F-06 是否要在前端开工前补契约？ | 建议：P0 前端先做，P1 管理端前补 F-04/F-06 |
| Q6 | 图片策略（F-07）：自绘分类插画是否可接受？ | 可接受（不引入第三方图片） |

### 13.2 风险

| 风险 | 影响 | 缓解 |
|---|---|---|
| 管理端大量页面依赖未定义 DTO | 若硬做会产出与后端不一致的表单 | 严格执行“契约先行”，这些页面标记 `BLOCKED_BY_CONTRACT` |
| `expectedTotal` 客户端估值 | 用户可能频繁遇到 `PRICE_CHANGED` | 提交前用最新报价刷新 `expectedTotal`；冲突时给出新价 |
| JWT 存 `localStorage` | XSS 可窃取令牌 | 令牌寿命 30 分钟、CSP 已由后端限制、前端禁止内联脚本与 `dangerouslySetInnerHTML` |
| 15 分钟订单过期 | 用户支付时订单已过期 | 全流程倒计时 + 到点禁用并提示重新下单 |
| 时间语义（半开区间 + `Asia/Shanghai`） | 差一天导致预订错误 | 日期工具集中一处实现并单测；UI 明示“共 N 晚” |
| 前端工期（12/24–12/28 里程碑） | P0 可能做不完 | 严格按 P0-a→P0-b→P0-c 顺序，P1 可裁剪 |

### 13.3 本阶段明确未做

- 未创建 `frontend/` 工程，未安装任何依赖，未写任何业务组件代码。
- 未运行任何前端测试或构建（`NOT RUN`）。
- 未修改后端代码、迁移、API/DB/ENUM/业务流程契约。
- 未截图参考站点，未下载第三方素材。

## 14. 下一阶段实施计划

1. **等待用户确认** §13.1 的 Q1~Q6。
2. 确认后创建 `feature/frontend` 分支，从最新 `develop` 派生（`git fetch origin` → `develop` → `pull --ff-only`）。
3. INF-05：`npm create vite@latest frontend -- --template react-ts`，安装 `antd`、`@ant-design/icons`、`react-router-dom`、`axios`、`echarts`、`echarts-for-react`；`tsconfig` 开 `strict`；配置 `vite.config.ts` 代理 `/api` 到后端；`npm run lint` 与 `npm run build` 必须通过。
4. P0-b：按 C-01→C-02→C-03→C-07→C-08→C-09/C-10 顺序实现，每页验收 loading/empty/error/success 四态。
5. P0-c：B-01/B-04/B-12 与管理员取消流程。
6. 真实接口联调：启动 PostgreSQL + 后端，浏览器运行演示注册 → 搜索 → 下单 → 支付 → 核销 全链路，记录 `TE-*` 证据。
7. 文档闭环：`docs/development-log/`、`TEAM_TASK_BOARD`、`CHANGELOG`、`OPERATION_LOG`、`TEST_EVIDENCE`、`SKILL_COMPLIANCE`。
8. 契约缺口按 F-01~F-13 走 `contract-change` 流程，**不与前端实现混在同一 PR**。

---

## 附录：文档索引

| 文档 | 内容 |
|---|---|
| [REFERENCE_RESEARCH.md](./frontend/REFERENCE_RESEARCH.md) | 参考网站研究、证据等级与取舍 |
| [PAGE_ARCHITECTURE.md](./frontend/PAGE_ARCHITECTURE.md) | 页面清单、路由、数据、组件、跳转、优先级 |
| [FLOWS.md](./frontend/FLOWS.md) | C 端 / B 端 / 跳转 / 幂等 Mermaid 流程图 |
| [VISUAL_SPEC.md](./frontend/VISUAL_SPEC.md) | 双端视觉规范与设计令牌 |
| [COMPONENTS.md](./frontend/COMPONENTS.md) | 组件清单、职责、拆分原则、基础设施模块 |
| [CONTRACT_AUDIT.md](./frontend/CONTRACT_AUDIT.md) | 与 DB/API/ENUM/流程的逐项核对与问题登记 |
