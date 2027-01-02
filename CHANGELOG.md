# Changelog

本项目使用简化的 Keep a Changelog 结构；日期采用 Asia/Taipei。

## [Unreleased]

- 结算页与创建订单接口校验联系电话。修正 E-R 图中价格规则与资源类型、订单项与成交套餐的可选关系。

- #37 同房下单行锁与 #38 夏季装备演示数据已集成。补充抢房、价格和合单验收及成员分工，见 TE-20270102-3739。

### Added

- 新增 `RoomRaceWebIT`，通过 HTTP 验证 50 位顾客抢订同一间木屋的响应、订单归属及事务回滚。原版出现间歇性 HTTP 500，详见 TE-20261230-ROOM。

### Changed

- 确认行程页增加“租用装备”入口。租期默认采用行程中一致的住宿时段，结算时单独标明装备费用包含押金。

- 2026-12-24 按 `docs/testing/MANUAL_ACCEPTANCE_GUIDE.md` §7.1 完成 D-031 住宿管理浏览器人工验收（`feature/admin-lodging@fddea8a`，只操作 `snowfield_test`）：顾客下单 ¥1,280.00、模拟支付失败→成功、管理员查单/详情无代付、日历占用、停用/维修 409 拒绝、价格规则新增/重复冲突/编辑不改历史订单、取消退款并释放、顾客按新价 ¥1,680.00 重新报价、维修期不可预订、恢复后停用规则回基础价、CUSTOMER 管理路由 `/admin/forbidden` 与管理 API 403。六步功能 PASS（TE-20261224-01，27 张截图）；同步登记 `ISSUE-20261224-01`（手册 §4 fixture 管道编码）与 `ISSUE-20261224-02`（§10 Console 4xx 口径）。未改产品代码、契约或迁移。
- 2026-12-23 `ISSUE-20261222-01` 收口：重开协作者 PR #24，在派生分支解决过期基线产生的日志冲突后以 PR #27 合并（`3f55d80`）。`GET /api/v1/resource-types` 缺少 `campgroundId` 现返回 400 `VALIDATION_FAILED` 而非 500；新增 `CatalogControllerTest` 两例。合并后全量 PostgreSQL 回归 **251/251 PASS**，确认无既有用例依赖 500。
- 2026-12-23 任务状态收口：`DB-01`、`DB-02`、`DB-03`、`DB-04`、`BK-01`、`BK-02`、`SKI-01`、`LIFT-01`、`VER-01`、`EQ-01` 在最新 `develop` 全量回归通过后由 `IN_REVIEW` 改为 `DONE`（负责人自审，附测试证据 TE-20261223-04）；`BK-03` 因长稳态 NOT RUN 保持 `IN_REVIEW`。
- 2026-12-23 版本发布闭环：PR #20 经协作者 `Janovo2117` 独立 Approve（2026-12-23T06:19:24Z，被审提交 `ad5b686`，review id `6474294277`）后以 merge commit 合并至 `main`（`e190dc2`，07:09:19Z）。合并后在 `main@e190dc2` 复跑后端默认 21/21、真实 PostgreSQL 249/249、前端 22/22、lint 0 error、build PASS（TE-20261223-02）。
- 协作者定位订正：`AGENTS.md` §7、`TEAM_WORKFLOW.md`、`DEVELOPMENT.md`、`COLLABORATION_HANDOFF.md` 把 `Janovo2117` 由「名义协作者」改为「协作者」，并记录其真实 Approve PR #20 与提交 PR #24 的事实；Review 仍为可选质量增强，不是合入门禁。报告封面版本引用由过时的 `develop 0080c3c` 更正为 `main e190dc2`；`ISSUES.md` 追加 `ISSUE-20261222-01` 的 PR #24 关闭未合并状态。

### Fixed

- 创建住宿订单时按房间 ID 升序取得 `FOR NO KEY UPDATE` 行锁，避免同房并发写入时在排斥检查中互相等待。三轮各 50 人抢房均返回 1 次成功和 49 次预订冲突，见 TE-20270101-ROOM-LOCK。

- 缺少必填查询参数时返回 HTTP 400 和 `VALIDATION_FAILED`，并在 `fieldErrors` 中标出缺失参数。新增资源类型接口的缺参与成功请求回归测试。
- 修复住宿搜索固定使用首个营地的问题：搜索表单新增营地选择，`campgroundId`随URL参数往返并用于可用性查询；人工验收fixture可明确选择“创建订单压测营地”，不再因fixture位于第二个营地而错误显示空结果。
- 修复Windows端口绑定失败后的数据库初始化诊断：确认当前主机5433落在系统排除区间5433–5532，本机`.env`改用5533；`test-db-init.ps1`不再对未启动容器强读不存在的Health字段，而是给出容器状态、Compose和排除端口处理提示；人工验收与开发文档同步明确先检查端口、成功启动后再读取映射。

### Added

- 2026-12-23 按 **D-029** 为 `OrderItemResponse` 新增可空 `equipment` 子对象（F-08/F-09）：暴露型号 `modelId/modelCode/modelName/trackingMode`、`rentalPeriod{startAt,endAt}`、`rentalStatus`（含 `OVERDUE`）、`quantity`、`depositAmount`、`assetCodes`（仅 ASSET 模式）与 `pickedUpAt/overdueAt/returnedAt`。纯增量只读投影，不改 Flyway（仍 V1–V10）、数据库结构或公共枚举，前端既有行为不受影响。`RentalWebIT` 22/22（新增 3 例）、全量 PostgreSQL 254/254 PASS（TE-20261223-05）。
- 2026-12-23 登记 **D-030 统计口径为 `PENDING`**：`GET /admin/statistics/overview` 的 DTO 因 `REQUIREMENTS.md` FR-G 未定义收入/入住率口径而暂缓实现，列出四项待决事项；`F-03` 与 `RPT-01` 保持 OPEN/TODO，未编造指标。
- 新增 `docs/COLLABORATION_HANDOFF.md` 协作上手说明：以 2026-12-23 实查结果记录 `main`/`develop`/`release` 位置与分歧（13/1、0/0）、`main` 分支保护与 PR #20 `BLOCKED` 的真实原因及三条可选路径、任务板各状态的真实完成度、`ISSUES.md` 中仍 OPEN 的契约缺口清单（F-01~F-13、ISSUE-20261222-01）、Windows 本机环境搭建与测试门禁命令、GitHub 协作硬规则与第一轮动作清单；文档只陈述可复核事实，不含代码、契约或迁移变更。
- 新增`docs/testing/MANUAL_ACCEPTANCE_GUIDE.md`，提供从`main`拉取、隔离测试库启动、fixture、客户住宿全流程、权限/空错态/移动端、管理员边界、Swagger/自动测试到清理的人工验收步骤，并明确前端占位页和未实现套餐/统计不得验收为完成。
- 启动 DOC-01 课程报告：新增 `docs/report/COURSE_REPORT_DRAFT.md`，按引言、需求、架构、数据库设计、高级数据库特性、业务/前端实现、测试性能、已知问题、总结和参考资料形成证据化初稿；明确区分已验证结果与套餐、统计、管理端、JMeter长稳态、视频及干净环境重装等未完成项。
- 新增创建订单HTTP并发幂等JMeter场景、隔离fixture、runner与原始结果：100线程×10次共1,000样本，0错误，1次201/999次200，数据库最终仅1张订单/1明细/1住宿占用；保留原始JTL和摘要并明确本机短时结果不是长稳态或生产SLA。
- 完成 UI-03 用户订单收尾验证：一次性隔离账户先验证完整无订单态，再在后端停止时验证网络错误与重试入口；复用现有JMeter fixture创建可丢弃待支付订单，经用户在二次确认后真实取消。页面显示已取消，数据库确认订单/明细`CANCELLED`、住宿`RELEASED`且取消历史恰好一条；浏览器0 error/warn。复跑前端22/22、lint/build、后端默认21/21与真实PostgreSQL 249/249均通过；票务核销码与管理房态/价格仍未完成。
- 推进 UI-03 用户订单子切片：以 Campspot Reservation Summary 和 Whistler 已预订行程支持为层级参考，真实接入我的订单分页、当前页订单号/状态筛选、订单详情、价格说明、支付回跳、整单取消及核销信息边界；一次性核销码只在首次支付成功后的当前内存会话中显示，不伪造恢复。Node测试22/22、lint、build、真实订单列表/详情、筛选空态、最终取消、完整账户无订单态、API错误态和390×844响应式检查通过；票务核销码浏览器分支及管理房态/价格仍未完成，UI-03保持IN_PROGRESS。
- 推进 UI-02 模拟支付子切片：真实接入订单详情与`POST /orders/{id}/payments/simulate`，实现倒计时、成功/失败模拟、网络不确定时复用同一幂等键、确定性失败后新键重试、一次性核销码警告/复制/打印及住宿无核销码说明。隔离订单#5完成失败→成功浏览器链路；数据库确认订单、明细、住宿占用均为`CONFIRMED`，两笔支付键不同且仅成功记录有`paid_at`。Node测试19/19、lint、build、390×844与控制台检查通过；UI-02仍为IN_PROGRESS。
- 推进 UI-02 第一纵向切片：新增营地/资源/可用性/报价客户端、住宿搜索与详情页、服务端逐日报价、本地住宿购物车和结算页；匿名提交先登录并安全回跳，已登录用户创建订单前重新报价并使用幂等键，网络错误保留键、确定性失败清除键、价格变化触发刷新。隔离 `snowfield_test` 由浏览器真实创建订单#4，数据库核验总额`1280.00 CNY`、状态`PENDING_PAYMENT`、住宿占用`HELD`；模拟支付页仍为明确占位，UI-02保持IN_PROGRESS。
- 完成 UI-01 真实身份链路：新增独立用户登录、注册与管理员登录页，接入冻结的 `/auth/register`、`/auth/login`、`/users/me`，支持启动时会话校验、跨刷新恢复、受控 `returnTo`、UTF-8 密码边界、字段错误和角色导航；修正公共认证 401 被误判为会话过期的问题。一次性测试账户在隔离 `snowfield_test` 完成注册→登录→当前用户，浏览器完成真实登录、刷新恢复、CUSTOMER 管理端拒绝与匿名管理路由重定向；Node 测试 11/11、lint、build 均通过。
- 完成 INF-06 前端公共层：按唯一设计路由表建立 C 端、身份页和 B 端全部 Route 壳，增加 Site/Admin 双布局、Customer/Admin 权限守卫、403/404、Loading/Empty/Error/Success 四态组件及 Node 内置单测；页面明确声明未使用 Mock、未完成真实接口联调。页面与布局改为懒加载，初始 JS 从首轮 794.08 kB 降至 431.05 kB，消除 Vite 500 kB chunk 警告。
- 经负责人明确授权将设计 PR #12 合入 `develop`（`33f29d2`），并从最新 `develop` 创建 `feature/frontend`；完成 INF-05：初始化 React/TypeScript/Vite 工程，安装 Ant Design、ECharts、React Router 与 Axios，落地 Alpine Clarity 令牌、AntD 主题、基础路由、API 信封/错误转换、认证状态与契约状态/错误映射。`npm run lint` 与 `npm run build` 通过；当前页面明确标注为工程地基，不代表预订、订单或管理业务完成。
- 新增 `docs/design/frontend/DESIGN_UNIFICATION.md`：对比主方案、两份补充研究与 2026-12-02 官网公开请求/浏览器观察，裁定唯一实施路由、视觉令牌、组件、优先级和开工边界；第三方 HTML/CSS 只作临时研究，未入库资产或代码。
- 用户确认统一后的 “Alpine Clarity” 方向；主方案与七份附录成为唯一实施基线，`FRONTEND_DESIGN_PROPOSAL.md` / `FRONTEND_DESIGN_RESEARCH.md` 改为 `REFERENCE ONLY`。INF-05 获得方向授权，但设计 PR #12 未经明确授权合并前仍不创建前端工程。
- 新增前端设计方案（研究阶段，仅文档）：`docs/design/FRONTEND_DESIGN.md` 与 `docs/design/frontend/` 下的参考网站研究、页面架构、交互流程（Mermaid）、双端视觉规范、组件规划、契约核对及统一决议七份文档；未创建 `frontend/` 工程，未写业务代码。
- 参考研究以真实抓取为证据并分级：Campspot（首页/搜索/营地详情/营位选择/管理软件站）与 Verbier（首页/滑雪票/住宿列表/4Vallées 商店）为 `A-FETCHED`；Whistler Blackcomb 网页正文抓取失败，仅搜索摘要 `B-SEARCH`；未截图、未提取第三方设计令牌。
- 代码核对整理出已实现的 23 个后端端点清单，并据此登记前端可交付性问题 F-01~F-13（`docs/audit/ISSUES.md`）；F-13 补记装备公共查询实际参数未写入 API 契约，仍未修改 API/DB/ENUM/业务流程契约。
- 任务板新增 UI-04「前端设计方案与契约核对」（IN_REVIEW），INF-05 依赖改为 UI-04，仍为 TODO。
- 2026-12-01 曾按当时裁定把两套并行设计产物分开保留；2026-12-02 进一步统一为主方案 + 七份附录的唯一实施基线，`PROPOSAL/RESEARCH` 保留为历史研究参考，未删除原有证据。
- 并行会话产出的互补单文件方案 `docs/design/FRONTEND_DESIGN_PROPOSAL.md`：Whistler Blackcomb 首页（对方抓取失败处由本轮补齐）/ Verbier / Campspot 真实调研（两个 SPA 子页如实标记 UNVERIFIED）、C/B 端页面架构与 Mermaid 跳转图、双端视觉令牌、组件清单、开发批次与契约核对（登记 G1~G9，与 F-01~F-13 对照互补）；经用户裁定两套方案合并保留，均未变更冻结契约。
- 增加 2026-12-01 单人主责执行方案：朱承威接管原 A/B 全部模块，`Janovo2117` 仅保留名义协作者身份。
- 登记 GitHub `develop` 调整前要求1个 approving review 且 `enforce_admins=true`，与单人集成流程存在真实平台冲突。
- D-007 明确 `price_rule.resource_type_id` 与 `stay_mode` 同时为空表示同一营地全部资源类型、全部受支持住宿模式的通配规则，并增加真实 PostgreSQL 报价回归。
- D-008 明确资源开放规则：无规则默认关闭，住宿校验到店日入住窗口，日营校验同日完整区间，最高优先级并列拒绝预订；创建订单已接入真实PostgreSQL验证。
- D-009 冻结注册/登录/当前用户DTO并实现真实HTTP：邮箱规范化、BCrypt强哈希与72字节边界、CUSTOMER角色授予、30分钟JWT、重复邮箱和通用认证失败错误均有PostgreSQL回归。
- D-010新增V6订单联系人/备注快照迁移及住宿订单创建、分页、详情和取消HTTP，完成所有者/管理员权限与幂等响应；D-011移除未被V1和代码支持的`UserStatus.LOCKED`。
- D-012新增匿名营地/资源目录、分页真实可用性与逐日可解释住宿报价HTTP；过滤停用、模式、容量、开放、维修和有效占用，创建时仍重算并由排斥约束最终裁决。
- D-013新增V7冬季活动与核销数据库地基：滑雪商品/场次、缆车/时段、订单项预约、哈希令牌和核销事件；容量、时间、枚举、操作员幂等与单令牌一次成功均有数据库约束和反例测试。
- D-014新增V8缆车时段基础价，并实现匿名滑雪商品、分页可售场次和分页可售缆车时段HTTP；只返回OPEN且有余量的数据，余量明确为查询快照。
- D-015将滑雪场次与缆车时段接入既有`POST /orders`统一事务：固定顺序行锁、防超卖、混合购物车原子回滚、订单详情关系，以及取消/过期幂等释放均由真实PostgreSQL覆盖。
- D-016~D-019裁定核销生命周期：支付成功按订单项数量签N个令牌、明文仅首次支付响应交付、有效期取场次/时段窗口、取消退款VOID、无效令牌写REJECTED并返回新错误码；追加V9 `failure_code` 列（不改V1~V8）。
- D-020~D-022裁定装备数据库地基：ASSET用rental_asset冗余区间+状态建部分GiST排斥（跨表冲突由EQ-02应用层协同）、BULK行锁汇总不落库投影、V10补建package_component，删除策略统一RESTRICT、库存流水触发器不可变。
- D-023~D-026裁定装备业务：按次计价与押金计入整单、下单服务端分配资产、归还可选damage触发维修；统一订单启用equipmentSelections。
- EQ-02实现装备目录与履约：匿名`GET /equipment/models`实时可用量（BULK汇总重叠租赁、ASSET排除有效租赁与维修）；`POST /orders`启用`equipmentSelections`，BULK锁`equipment_stock`行、ASSET按资产排斥分配，押金计入总额并写`RESERVE`流水；取消/过期精确释放并写`RELEASE`；ADMIN取件/归还（含damage建维修）/建维修端点；D-002逾期扫描幂等且不释放库存。
- D-027裁定装备履约幂等语义：取件/归还/维修依靠状态机与数据库约束保证无重复副作用，不引入幂等结果表，也不承诺同键重放原响应；早于租期开始的取件由服务端前置校验返回400而非500。
- D-028闭合装备履约一致性：仅已支付确认订单可取件，订单项随取还进入IN_USE/FULFILLED并阻断已取件取消；预订与维修共享型号行锁，损坏维修检查未来租赁；手工维修写MAINTENANCE_IN，新增完成维修端点写MAINTENANCE_OUT并恢复资产。
- 经负责人明确授权完成后端集成：PR #2与最终PR #3合入`develop`（`bac23f8`、`157ac11`）；#5~#9确认全部提交已由#3覆盖后关闭为superseded，合并后默认21/21与真实PostgreSQL 249/249通过。

- 初始化空仓库的第一阶段设计与协作基线。
- 建立需求、架构、数据库/API/枚举契约初稿。
- 建立 ER、3NF、业务流程和测试计划。
- 完成五个指定 GitHub 项目的源码级参考研究与许可证记录。
- 建立第2阶段18项决策清单和未分配团队任务板。
- 接入GitHub远端并发布 `main`、`develop` 基线分支。
- 补充队友克隆、feature分支、PR和双Codex协作规范。
- 追加第2阶段确认记录，恢复原始提案的Git可追溯性。
- 建立操作、测试证据、Skill合规、决策和问题审计体系。
- 建立契约变更、Git PR和测试证据三个项目级Skill。
- 登记PR核查发现：PR #1目标分支错误（R5-01）、审计记录与PR创建时间不一致（R5-02）、三分支无保护（R5-03）、价格规则全空组合语义缺失（R5-04）、占用状态枚举缺失（R5-05）。
- 新增 `OccupancyStatus`（`HELD/CONFIRMED/IN_USE/RELEASED`）与 `VerificationResult`（`ACCEPTED/REJECTED`）两个公共枚举。
- 新增 `.gitattributes`（`* text=auto eol=lf`），消除跨平台行尾警告；未对历史文件执行 renormalize。
- 新增任务卡 GOV-06「双人协作链路打通」，并把 GOV-02 改名为「GitHub远端接入与main/develop发布」。
- 按项目负责人架构审查意见修订架构设计 v2：模块内四层（api/application/domain/infrastructure.persistence）+ 依赖倒置，新增 ArchUnit 强制依赖规则 R1~R13（ADR-006）。
- 重组为 11 个业务模块（identity/catalog/pricing/booking/order/payment/lodging/winter-activity/rental/verification/reporting），以 `booking` 为唯一编排中心，消除 order↔资源模块循环依赖；新增数据所有权表与安全架构（ADR-007~ADR-010）。
- 建立后端 S1 工程骨架：Maven Wrapper 3.9.16、Spring Boot 4.1.3、common 统一响应/错误码/全局异常、ArchUnit 架构测试。
- 建立项目级工程治理 Skill `.agents/skills/project-governance/`（每轮启动机制、文档同步、开发日志、Git/GitHub、队友协作、测试证据、结束闭环），并在 `AGENTS.md` 强制每轮触发。
- 收编本地开发数据库环境：`docker-compose.yml`（`postgres:16-alpine`、命名卷、healthcheck）与 `.env.example` 纳入版本控制。
- 后端接入数据访问层：`mybatis-spring-boot-starter:4.1.0`（显式锁版本）、PostgreSQL 驱动 `42.7.14`、`spring-boot-starter-flyway` + `flyway-database-postgresql:12.4.0`；新增 `-Pdb` profile 隔离数据库集成测试。
- 新增 Flyway 迁移 `V1__baseline.sql`：`role`/`app_user`/`user_role` 三表及唯一、检查、外键、复合主键约束与 CUSTOMER/ADMIN 种子角色。
- 新增 `identity/infrastructure/persistence` 下的 `AppUserMapper`（全 `#{}` 参数绑定）与 `AppUserRecord`，作为 MyBatis 链路的真实验证对象。
- 新增 `scripts/test-db-init.ps1`，幂等创建与开发库隔离的测试库 `snowfield_test`。
- 新增 15 个真实 PostgreSQL 集成测试：Flyway 空库迁移、唯一/检查/外键/复合主键约束反例、失败语句不残留、参数绑定不可注入。
- 新增 `V2__campground_and_resource.sql`：`campground`/`season`/`resource_type`/`resource_unit`/`resource_type_stay_mode`/`resource_open_rule`/`resource_maintenance` 七表，含 `btree_gist` 扩展、币种/时区/枚举/容量/时间窗/区间非空等约束。
- 新增 `V3__price_rules_and_calendar.sql`：`holiday`/`price_rule`/`price_rule_weekday`/`price_rule_date` 四表，按 D-001 方案B 允许 `resource_type_id=NULL`，`stay_mode` 受枚举 CHECK；`R5-04` 双空语义未裁定，刻意不加 CHECK。
- 新增 `ResourceAndPriceConstraintIT`：21 个约束反例/正例测试，覆盖营地、季节、资源、开放规则、维修区间、价格规则与节假日唯一性。
- 接入 `springdoc-openapi 3.2.0`（父 POM 为 Boot 4.1.2，与项目 4.1.3 同代），暴露 `/v3/api-docs` 与 Swagger UI。
- 新增 `V4__order_and_payment.sql`：`package_offer`/`customer_order`/`order_package`/`order_item`/`order_status_history`/`order_item_status_history`/`payment`/`price_snapshot_line` 八表；含创建幂等键 `(user_id,key)` 与支付幂等键 `(order_id,key)` 作用域约束、`uq_payment_succeeded_per_order` 部分唯一索引（一单至多一条成功支付）、`method` 恒为 `SIMULATED` 的 CHECK。
- 新增 `OrderAndPaymentConstraintIT`：20 个订单/支付/套餐/快照约束测试。
- BK-02 第一阶段：实现创建住宿订单的跨模块事务编排 `BookingApplicationService`（唯一 `@Transactional` 边界，ADR-009），串联 catalog 资源快照、pricing 价格重算、order 订单/明细/快照写入、lodging 占用写入。
- 新增 `pricing/domain/PriceCalculator`：纯领域价格计算，支持 `FIXED`/`MULTIPLIER`/`ADDITION`，同优先级多条规则判定为冲突而非静默选胜者。
- 新增模块端口 `CatalogQueryPort`、`PricingQueryPort`、`OrderWritePort`、`LodgingReservationPort` 及其 MyBatis 适配器，模块间只经 `application` 层协作（符合 R10）。
- 新增 `BookingApplicationServiceIT`：12 个事务路径测试，覆盖原子创建、多间房、幂等重放、同键不同请求冲突、重叠整单回滚、价格变化、规则冲突、优先级、非法时段、资源不存在、超容量。
- 强化 `BookingApplicationServiceIT` 至 20 个路径：新增 8 并发同键同请求只建一单、同键异请求稳定冲突、资源模式拒绝、DAY_PASS 同日/跨偏移量上海业务日、重复资源、空幂等键和非正人数。
- `BusinessException` 新增「消息 + 结构化 details」构造，供 `PRICE_CHANGED` 等携带新报价。
- 创建订单在读取幂等记录前获取 PostgreSQL 事务级 advisory lock，消除 `(user_id, Idempotency-Key)` 并发先查后插竞态；锁随事务自动释放。
- 创建住宿订单在写入前校验 `resource_maintenance`：与请求半开区间重叠的 `OPEN`/`IN_PROGRESS` 维修记录阻断预订，`COMPLETED`/`CANCELLED` 不阻断。
- 创建订单价格说明改由 Jackson 3 序列化，支持规则描述中的换行、引号、反斜杠与中文安全写入 PostgreSQL `jsonb`；订单明细名称快照改用真实 `resource_unit.name`。
- 实现模拟支付 application 事务：按所有者锁定订单，支持支付幂等与失败后新键重试；成功时原子写入 `SUCCEEDED` 支付并同步订单、明细、住宿占用及三类状态历史；并发不同键成功请求只产生一条成功支付。
- 实现整单取消 application 事务：待支付或尚未开始履约的已确认订单可幂等取消；已支付订单把成功支付转为 `REFUNDED`，并原子取消订单/明细、释放住宿占用及写状态历史；并发重复取消只执行一次转换。
- 实现待支付订单过期扫描：定时批量以 `FOR UPDATE SKIP LOCKED` 领取到期订单，原子写入订单/明细 `EXPIRED` 与住宿 `RELEASED` 状态历史；重复扫描不重复转换，多实例可安全竞争。
- 接入 Spring Security 7.1.3 与 JWT Resource Server：HS256 密钥只从环境变量注入、access token 最长30分钟、无状态会话、CUSTOMER/ADMIN 路径授权、受限 CORS 及统一 `AUTH_REQUIRED/TOKEN_INVALID/TOKEN_EXPIRED/ACCESS_DENIED` 错误信封。
- 新增受 JWT 保护的 `POST /api/v1/orders/{id}/payments/simulate`：用户ID只取令牌 `sub`，复用 application 所有权与幂等事务；响应ID保持契约字符串格式。
- 新增 `SecurityPaymentWebIT` 14项真实服务器/PostgreSQL测试，覆盖令牌签名/过期/issuer/claims、错误签名、角色边界、BCrypt、CORS、Owner、支付幂等及输入校验。
- 安全配置改为 fail-fast：拒绝相对或非 HTTP(S) issuer、通配/非 HTTP/带路径 CORS Origin，以及缺失、占位或过短密钥和非法 token TTL；新增 5 项无数据库配置单元测试。
- OpenAPI 新增 `bearerAuth` HTTP Bearer/JWT 安全方案；模拟支付操作显式引用该方案，公开健康接口保持无认证标记；Swagger UI 页面与生成文档均有真实 HTTP 测试。
- Web 安全响应增加 CSP、`Referrer-Policy: no-referrer`、Permissions Policy、`X-Frame-Options: DENY`，并验证默认缓存防护与 `nosniff`；Swagger/OpenAPI 在部署配置中默认关闭，仅由 `SNOWFIELD_OPENAPI_ENABLED=true` 显式开启。
- 新增 `SwaggerDisabledWebIT`，真实验证关闭配置下 `/v3/api-docs` 与 `/swagger-ui/index.html` 均返回404；与启用场景组合8项通过。
- `WebContractIT` 增加 HSTS secure/HTTP 对照：实际 `SecurityFilterChain` 对安全请求写入一年 `max-age` 与 `includeSubDomains`，普通 HTTP 不写入；部署文档明确反向代理必须在信任边界清洗转发头。
- 支付幂等键在 application 层按既有 PostgreSQL `varchar(128)` 字符语义提前校验：128 个非 BMP Unicode 字符可入库，129 字符在任何写入前返回 `VALIDATION_FAILED`，避免数据库异常映射为 HTTP 500。
- 统一异常处理补充不支持媒体类型映射：模拟支付收到 `text/plain` 时返回现有400 `VALIDATION_FAILED` 信封而非500；畸形JSON、缺失请求体和非法路径ID也新增真实HTTP零写入回归。
- 模拟支付显式声明只消费/产生JSON：错误HTTP方法保留405并返回统一校验信封；`Accept: text/plain` 在进入Controller前返回无体406，避免支付已写入但客户端收到协商失败。
- Spring Security 由未登记路由默认放行改为默认需认证；公开端点继续显式白名单，并以真实 HTTP 验证匿名未登记路由返回401、已认证返回404。
- 新增 `OrderExpirySchedulingIT`，真实验证 `@EnableScheduling` 会触发待支付订单过期事务，并原子更新订单/明细与释放住宿占用。
- 新增 `scripts/perf-baseline.sql`：仅允许运行于 `snowfield_test`，支持通过 psql `scale` 变量生成不同规模的订单/占用/支付，对过期扫描、住宿重叠和支付幂等查询执行 `EXPLAIN (ANALYZE, BUFFERS)`，最终 `ROLLBACK`；已实测1千/1万/5万三档均走预期索引。
- 新增 `scripts/jmeter/health-baseline.jmx` 与 `scripts/run-jmeter-health.ps1`：以 JMeter CLI 对真实后端健康接口执行可参数化压力测试并生成 JTL/HTML 报告；本机200线程、1秒ramp、4000请求实测0错误，结果仅作为HTTP框架基线，不代表数据库业务SLA。
- 新增支付幂等JMeter业务场景及定向setup/cleanup fixture：JWT只从进程环境读取；除100线程/1000次同键成功重放外，计划与runner现可参数化SUCCESS/FAILURE，并已验证1000次失败同键重放只产生1条FAILED，随后1000次新键成功重试最终恰有1 FAILED + 1 SUCCEEDED，订单/明细/住宿与三类历史一致，fixture清理为0。
- 扩展 `scripts/perf-baseline.sql`：将1万条住宿占用中的80%集中到单一热点资源并错开日期，验证偏斜分布下资源+区间查询仍使用 `ex_lodging_reservation_no_overlap` GiST；完整可回滚 psql 输出保存到 `docs/testing/results/2026-11-29/`。
- 创建并指派 GitHub Issue #10 给 `Janovo2117` 完成 INF-05 前端初始化，明确 PR #2 Review 前置、从最新 `develop` 派生、本人提交及不修改公共契约的边界。
- 将原本 11214 行新增的单一后端 PR 按已有提交边界拆为 7 层无历史改写的堆叠 PR（#4→#5→#6→#7→#8→#9→#3），每层补齐目标、依赖、契约/迁移影响、测试、风险、回滚和 review 要点。
- 新增 `V5__lodging_reservation.sql`：`lodging_reservation` 与 `lodging_reservation_status_history`；落地契约核心的住宿时间排斥约束 `EXCLUDE USING gist (resource_unit_id WITH =, stay_period WITH &&) WHERE occupancy_status IN ('HELD','CONFIRMED','IN_USE')`，`RELEASED` 排除在谓词外。
- 新增 `LodgingExclusionConstraintIT`：12 个排斥约束语义测试（重叠/包含/首尾相接/RELEASED 释放/跨资源/空区间/无界区间/非法状态/一单一占用/级联清除）。
- 新增 `LodgingConcurrencyIT`：**100 并发抢 1 资源**真实验证（独立连接并发），成功 1 / 冲突 99 / 无残留；另有 20 个互不重叠并发窗口全部成功的反向验证。
- 新增 `WebContractIT`：以 `RANDOM_PORT` 真实启动内嵌服务器，验证统一成功信封、匿名未登记路由401错误信封、错误响应不泄漏堆栈/SQL/内部包名、OpenAPI 文档可访问且含健康接口；已认证未登记路由404边界由 `SecurityPaymentWebIT` 覆盖。

- 补齐课程报告（任务 C）：新增封面与目录、ER 图与 3 张架构图 PNG（mermaid-cli 渲染，源文件同目录）、16 张干净库真实页面截图、14 步主流程演示视频（真实截图序列 + ffmpeg 编码）；报告重写第 7/8/9 节，新增「干净环境 V1→V10 迁移」「主流程真实 API 链路」「未完成范围裁剪说明」与附录 A 复现命令。
- 合并 PR #18（Windows 保留端口启动诊断）与 PR #19（住宿搜索营地选择）到 `develop`；#19 因日志文件追加冲突，采用「双方记录全保留、按时间排序」解决，0 记录丢失。
- 新增 `scripts/demo/`（`demo-seed.sql`、`verify-demo-api.mjs`、`capture-pages.mjs`、`record-main-flow.mjs`）：干净库演示数据与可复现取证工具，不修改公共契约与迁移；`demo-seed.sql` 仅允许演示库且要求 schema=V10。
- `.gitignore` 新增 `.tools/`、`.video-work/`、`.ds-harness/`，避免本地工具链与临时产物进入版本库。

### Changed

- 将公共契约门禁由“必须另一成员批准”改为“项目负责人明确批准并留证；独立第二人 Review 可选”，同时保留 `v1.0-rc` 和已登记语义缺口。
- 将任务板、协作流程、开发顺序和项目 Skill 调整为单人主责；取消 GOV-06 双人提交/Review 目标，原 B 范围全部改派给朱承威。
- 经负责人明确授权，将 GitHub `develop` 的必需批准数从1调整为0；保留管理员保护、禁止强推和禁止删除。
- 对齐 fail-closed 安全边界后的 Web 契约测试：匿名访问未登记 API 返回401 `AUTH_REQUIRED`，有效身份到达 MVC 后才返回404 `RESOURCE_NOT_FOUND`。

- 将未经双人Review的公共契约纠正为v1.0-rc候选状态。
- 订单调整为支持多间住宿、套餐与单选项混合购物车，并统一一次整单支付。
- 移除quoteToken，创建订单由服务端重算并使用 `PRICE_CHANGED` 处理报价变化。
- 价格规则统一为“基础价 + 单一最高优先级胜出规则”。
- 补齐Selection DTO、支付/订单幂等语义、价格冲突作用域、核销接口和套餐编码边界。
- 批准D-001方案B：允许全营地住宿模式价格规则，资源类型兼容性由发布与报价服务校验。
- 批准D-002方案A：由后端定时任务幂等标记逾期租赁，逾期不自动释放库存。
- 将协作准备PR #1的目标分支由 `main` 纠正为 `develop`，符合AGENTS.md §6的集成路径。
- 更正冻结记录中关于成员B协作权限与分支保护的陈述：`Janovo2117` 已具备write权限，但双人PR Review仍未发生。
- 修复 `design/DATABASE_DESIGN.md` 与数据库契约的不一致：`payment.idempotency_key` 候选码改为 `(order_id, idempotency_key)`，补 `customer_order` 创建幂等键与两个核销关系的ER/码摘要。
- 住宿排斥谓词改用 `HELD/CONFIRMED/IN_USE`，`occupancy_status` 明确使用 `OccupancyStatus`，`RELEASED` 不参与排斥（D-003）。
- 核销新增部分唯一索引 `UNIQUE(token_id) WHERE result='ACCEPTED'`，把“同一令牌至多一次成功”下沉到数据库（D-004）。
- 修正 `API_CONTRACT` 中住宿 `quantity` 的歧义表述：`LodgingSelection` 不提供 `quantity`，房间数量由数组长度表达。
- `contract-change` Skill 的第5步由“四份事实源”改为8项显式消费者清单，防止ER文档漏同步。
- 技术栈基线由 Spring Boot 3.4.5 迁移到 4.1.3（Boot 3.4/3.5 已 EOL；mybatis-spring-boot-starter 4.1.0 官方对应 Boot 4.1，待 S3 接入验证）。
- `docs/ARCHITECTURE.md` 追加 ADR-006~ADR-012 并重构模块/依赖/安全/时间/测试章节，保留 ADR-001~005 原文。
- 本地开发数据库端口由 `5432` 改为 `5433`：本机原生 PostgreSQL 18 服务占用 5432，会导致 JDBC 连到本机实例而非容器；`.env.example` 与 `application.yml` 同步。
- `docs/ARCHITECTURE.md` 版本矩阵中 springdoc 由「3.2.x / S5 引入（暂缓）」写实为「3.2.0 / S2 已引入」：实测 3.2.1 父 POM 已为 Boot 4.2.0，与 ADR-012 冲突。
- 服务日计算统一换算到 `Asia/Shanghai`：OVERNIGHT 展开半开住宿夜，DAY_PASS 同一业务日计一个服务日；创建订单同时校验 `resource_type_stay_mode` 与请求内资源不重复。
- 将数据库上下文门禁由默认 `SnowfieldApplicationTests` 改为 `SnowfieldApplicationIT`，默认 `mvn test` 恢复为不连接数据库。

### Known limitations

- React 前端已完成工程地基、认证、住宿预订/模拟支付和用户订单纵向切片并通过真实联调；冬季产品、管理房态/价格、套餐成交、价格日历管理端与统计仍未完成，因此仍不是完整产品闭环。
- V1~V10与主要后端生命周期约束已落地；2026-12-01真实PostgreSQL最新全量249/249见TE-20261201-14，专用空库V1→V10迁移已有证据。套餐、创建订单JMeter、前端业务联调与生产部署仍未验证。
- 默认 `mvn test` 为无数据库的 21 个单元/架构/安全配置测试；数据库上下文、迁移与业务集成只在显式 `-Pdb` 下运行。
- 后端已集成到`develop`，但相关PR仍无独立Review和CI检查；本轮以负责人授权、自审、默认21/21及PostgreSQL 249/249补强，不能等同于独立审计。创建订单JMeter、长稳态、资源监控与生产部署仍未验证。

## 2026-12-23 · D-031 住宿运营
- 增加管理员分页查单、详情及整单取消，资源状态与按月占用/维修日历，住宿价格规则新增、编辑和停用。
- 预订和状态维护使用同一资源行锁。价格发布检查优先级冲突，保留历史订单快照。
- 顾客和管理员详情展示 D-029 装备信息。无新迁移。

## 2026-12-24 · D-031 人工验收
- 负责人确认住宿管理 §7.1 六步通过。修正 Windows PowerShell 5.1 导入和清理命令，明确预期 4xx、工具误探和产品错误的区分。

## 2026-12-24 · D-030 统计
- 增加 V11 七个只读视图、管理员按日统计接口与 ECharts 看板。默认近 30 日，可选最多 366 天。历史供给由现有配置估算。

### D-030 验收
2026-12-24 负责人确认统计看板通过。未附分项记录，见 TE-20261224-04。

## 2026-12-24 · D-032
- 滑雪票、课程、缆车和装备可加入同营地住宿行程，支持无住宿下单、重新查价与变价确认。新增测试样例和 §7.3 验收步骤。

### 2026-12-24 冬季预订
负责人确认 D-032 通过，任务板冬季预订编号订正为 UI-05。

## 2026-12-25 | C-01 湖畔全景
- 首页接入营地查询、双季入口、手动山景与移动导航。日间住宿查询统一使用出行日期，修正平板搜索网格。

## 2026-12-25 | C-02 / C-03
- 延续湖畔全景，更新住宿搜索、房源详情和逐日明细。修复同条件重查停留在加载态、修改条件后误用旧报价的问题。

## 2026-12-25 | C-04 至 C-06
- 统一冬季项目导航、余量反馈和移动布局。数量变化同步预估小计，装备分列租金与押金，同型号改租期明确提示替换。

## 2026-12-25 | C-07、C-08
- 统一空行程、混合结算及模拟支付界面。分列变价与含押金小计，访客直接进入登录，支付到期时关闭操作入口。

## 2026-12-25 | C-09、C-10、A-01、A-02
- 统一账户和订单页面，修复登录注册互切丢失回跳路径、筛选无结果时分页消失。订单详情补充支付倒计时及返回原页。

## 2026-12-25 | Alpine Clarity 运营后台
- 改版管理导航、概览、订单和住宿资源页。接入既有分时段装备库存查询与管理员核销接口。

## 2026-12-25 | Alpine Clarity 全站审查
- 增加帮助、只读资料和冬季可售余量页。统一浏览器标题与跨页焦点，重做 403/404，资产维修入口标明当前限制并链接库存。

## 2026-12-25 | 本机测试库联调
- snowfield_test 已备份并从 V10 迁移至 V11，追加雪野演示目录。隔离副本完成混合订单、模拟退款、核销和装备取还验收。未改应用代码。

## 2026-12-25 | 浏览器验收
- 在隔离的真实 V11 数据库副本上完成桌面和移动宽度的住宿预订、模拟支付失败重试、取消及模拟退款验证。

### 2026-12-25 · D-034
住宿列表按所选日期展示服务端合计，过夜详情支持七天比价、保留晚数换日和逐日说明。新增隔离演示数据脚本，未改变生产价格。

### 2026-12-25 · D-035 候选设计
登记双人住滑套餐的晚数、场次、押金、混购和统一订单验收方案。未开放销售。

### 2026-12-25 · D-035 双人住滑
新增 V12 住宿晚数、公共套餐目录、混合报价、整单优惠及成交快照、/packages 顾客入口与行程和订单展示。演示脚本独立于迁移，原目录不自动启用。

### 2026-12-26 · D-036A
新增连续服务日期分段、四档优惠、逐日尾差分摊及与套餐按金额择优的独立计算和测试。待确认适用范围，顾客实付不变。

### 2026-12-26 · D-036B
连住和同款连续滑雪日票在报价、下单与成交说明中享受阶梯优惠。双人套餐按实际节省金额择优，结算展示分项与整单节省。

## 2026-12-26 | Alpine 预订整合
首页、住宿、滑雪与结算接入住滑套餐和多日优惠。七日比价显示各日独立单晚价，整段明细显示折后应付。

## 2026-12-26 | D-037
价格管理新增住滑套餐页签。管理员可调整已有套餐减免比例、有效期和上下架，过期版本保存时提示刷新。固定多日优惠只读。

## 2026-12-26 | D-037 浏览器联调
补充管理调价、住滑混购、支付失败重试和退款的复测步骤与隔离数据库证据。未修改业务代码。

## 2026-12-26 | A38-01
已核销任一张票的订单拒绝整单取消和退款，包括住滑套餐。取消与核销按相同顺序锁定订单，已作废的票不能再使用。未修改历史数据。

### 2026-12-26 · A38-02
多人票首次使用即更新订单进度，全部核销后该项已履约。混单仍可按租期领取剩余已付装备，最后一项履约后整单完成。未回填历史订单。

### 2026-12-26 · D-033 与 A38-02-UI
装备管理支持按单号取还、按资产编码查询及维修。核销后未取的已付装备仍可按期领取。窄屏直接展示操作，保留型号库存查询。不存在的缆车时段按核销不匹配返回。

### 2026-12-27 · D-038
管理员按订单项办理入住、退房及日间进出，支持今日待入住、当前在住和今日待退房筛选。顾客详情及房态日历同步展示。逾期在住阻止下一位重复入住，不改价格和原预订区间。

### 2026-12-27 · A39-P1
管理台只在有效租期内允许首次取件。批量按扣除维修后的实物余量发放，逐件追踪时核实绑定资产。上一位未归还时拒绝超发，保留后续预订并提示复查。过期仍可归还。

## 2026-12-27 · 课程交付
增加 V12 独立临时库启动脚本、相对日期演示数据和运行答辩指南。业务代码、契约和迁移不变。

## 2026-12-27 · 同伴试运行
README 增加解压启动和演示路线。启动脚本在构建前检查工具与 Docker Linux 引擎。
