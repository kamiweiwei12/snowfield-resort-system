# 问题跟踪

| ID | 严重程度 | 原问题 | 修改方案 | 涉及文件 | 可能影响 | 验证方式 | 负责人 | 状态/解决证据 |
|---|---|---|---|---|---|---|---|---|
| R3-01 | HIGH | PackageSelection及其他Selection DTO字段不完整 | 定义五类Selection及判别式PackageComponentSelection；具体ASSET由服务端分配 | API、DB套餐关系、流程 | DTO校验、报价/下单、套餐数量核对 | API/DB字段交叉审查；后续DTO契约测试 | 共同 | RESOLVED_IN_RC；等待Review |
| R3-02 | HIGH | payment幂等键生成方、作用域和多次尝试不明 | 调用方生成；`(order_id,key)`唯一；请求指纹；失败可新键重试，成功后不再新增 | API、DB、支付流程 | 支付重试和唯一约束 | 文档一致性；后续PostgreSQL唯一/并发测试 | 共同 | RESOLVED_IN_RC；等待Review |
| R3-03 | HIGH | PRICE_RULE_CONFLICT“同作用域”不明确 | 定义具体报价单元；所有匹配规则在最高优先级并列即冲突，禁止隐式tie-break | DB、API错误、价格流程 | 发布校验、报价算法 | 边界用例审查；后续价格规则测试 | 共同 | RESOLVED_IN_RC；等待Review |
| R3-04 | HIGH | price_rule.stay_mode外键关系不明确 | 已批准D-001方案B：允许全营地模式规则，不建立复合外键，资源类型兼容性由发布与报价服务校验 | DB、API、决策日志、确认记录 | DDL、发布校验、价格测试 | 文档一致性；后续匹配/冲突测试 | 共同 | RESOLVED_IN_RC；待 `Janovo2117` PR Review |
| R3-05 | HIGH | `/verifications`缺请求体、幂等和返回 | 定义请求/响应；管理员+键作用域；事件请求指纹和唯一约束；同事务核销 | API、DB核销事件、流程 | 管理端核销、重放行为 | 文档交叉审查；后续事务/重复核销测试 | 共同 | RESOLVED_IN_RC；等待Review |
| R3-06 | MEDIUM | OVERDUE写入时机、主体和处理不明 | 已批准D-002方案A：后端定时扫描，逾期不释放库存 | ENUM、DB、API、装备流程、决策日志 | 状态及时性、调度和时间测试 | 截止前/后、重复扫描、逾期后归还；TE-20261201-13/14 | 朱承威 | RESOLVED_IN_RC；并发扫描与恰好截止仍NOT RUN |
| R3-07 | HIGH | 订单与支付幂等键作用域未统一审查 | 区分用户+订单创建键与订单+支付尝试键；均保存请求指纹 | API、DB、支付流程 | 重放、跨用户/跨订单碰撞 | 文档一致性；后续唯一/重放测试 | 共同 | RESOLVED_IN_RC；等待Review |
| R3-08 | MEDIUM | 单营地模式下package_offer.code全局唯一边界不明 | rc保留全局唯一，仅限单营地外部稳定码；启用多营地前须契约迁移为复合唯一 | DB、冻结记录 | 多营地扩展和外部引用 | 模式审查；后续唯一约束反例测试 | 共同 | RESOLVED_IN_RC；等待Review |
| R3-09 | CRITICAL | 未经当时要求的双人Review却标记正式FROZEN v1.0 | 相关状态已纠正为CANDIDATE v1.0-rc；2026-12-01 后改由负责人独立批准，历史错误与纠正均保留 | 冻结记录、契约、README、计划、任务板 | 版本状态与实施授权 | 全仓状态搜索；负责人批准与缺口记录 | 朱承威 | REMEDIATED_IN_RC；已授权实施，缺口关闭前不升级无缺口正式版 |
| R4-01 | HIGH | 缺少审计留痕和项目Skill | 建立六类审计文件、三个项目Skill和AGENTS强制规则 | `docs/audit/**`、`.agents/skills/**`、AGENTS | 后续任务可复核性 | quick_validate、链接/diff检查和人工审查 | 共同 | IN_REVIEW |
| R5-01 | HIGH | 已存在的 PR #1 目标分支为 `main`，违反 AGENTS.md §6「日常 feature PR 目标为 `develop`」 | 将 PR base 改为 `develop`（`gh pr edit`），不新增提交、不改写共享历史 | GitHub PR #1 | 合入路径错误，可能绕过 `develop` 集成 | `gh pr view 1 --json baseRefName` 返回 `develop`；证据TE-20261126-03 | 共同 | REMEDIATED_PENDING_REVIEW |
| R5-02 | LOW | `OP-20261125-02` 写“未创建、批准或合并PR”，本意是“本代理本轮未创建PR”，但同一时刻 PR #1 已由用户于 `2026-11-25T08:47:47Z`（16:47:47 +08:00）创建，措辞易被读作“仓库不存在PR” | 保留原文不改写；在 OP-20261126-02 追加澄清：属表述歧义，非虚假陈述 | `docs/audit/OPERATION_LOG.md`、本表 | 记录可能被误读为事实错误，影响审计可信度判断 | 对比 GitHub `createdAt` 与条目时间；证据TE-20261126-02 | 共同 | RECLASSIFIED_AMBIGUITY |
| R5-03 | MEDIUM | 2026-11-26 时 `main`、`develop`、`feature/collaboration-prep` 均未设置分支保护 | 后续已为 `develop` 启用保护；保留历史发现，不改写旧证据 | GitHub 分支设置 | 原风险已变化；当前转为 R7-01 单人流程与 1-approval 门禁冲突 | 2026-12-01 `gh api .../branches/develop/protection` 返回规则 | 朱承威 | RESOLVED_BY_LATER_CONFIGURATION；具体配置时间未知 |
| R5-04 | MEDIUM | `price_rule` 未定义 `resource_type_id IS NULL AND stay_mode IS NULL` 的语义：D-001仅批准“资源类型为空且住宿模式非空”，未说明两者同时为空是否合法 | D-007 明确双空为同营地全资源/全模式通配；模式支持校验、显式优先级与并列冲突不变量保持 | DB/API/流程/需求、价格查询与测试 | 消除规则范围歧义；不改表结构或V3内容 | PostgreSQL插入约束 + 创建订单真实报价测试；TE-20261201-03 | 朱承威 | RESOLVED_IN_RC；54项定向及173项全量通过，待集成 |
| R5-05 | LOW | `lodging_reservation.occupancy_status` 的取值 `PENDING_PAYMENT/CONFIRMED/IN_USE` 未在 `ENUMS.md` 中定义 | 已按D-003新建 `OccupancyStatus` 枚举（`HELD/CONFIRMED/IN_USE/RELEASED`）并回写DB契约排斥谓词 | `docs/DATABASE_CONTRACT.md`、`docs/ENUMS.md`、`docs/design/DATABASE_DESIGN.md` | 三层枚举一致性，后续DTO与CHECK生成依据 | `git grep -n "occupan" docs/ENUMS.md` 有命中；证据TE-20261126-07 | 共同 | RESOLVED_IN_RC；待 `Janovo2117` PR Review |
| R5-06 | HIGH | `DATABASE_DESIGN.md:60` 仍把 `payment.idempotency_key` 声明为全局候选码，与DB契约 `UQ(order_id, idempotency_key)` 冲突（第二次审计P1-1） | 改为 `(order_id, idempotency_key)`，并补 `customer_order` 的 `(user_id, create_idempotency_key)` | `docs/design/DATABASE_DESIGN.md` | 若按ER文档建全局唯一索引，不同订单复用同一key会误报冲突 | `git grep -n "idempotency_key" docs/` 语义一致；证据TE-20261126-07 | 共同 | RESOLVED_IN_RC；待PR Review |
| R5-07 | MEDIUM | ER图与关系模式摘要未反映 `VERIFICATION_TOKEN`/`VERIFICATION_EVENT`、`operator_id` 及请求指纹列（第二次审计P1-2） | 补3条ER关系、2个候选码摘要与1条基数说明 | `docs/design/DATABASE_DESIGN.md` | 报告ER图与建表SQL不一致，答辩风险 | 人工逐条对照契约；证据TE-20261126-07 | 共同 | RESOLVED_IN_RC；待PR Review |
| R5-08 | HIGH | 核销只有操作级幂等键，缺“同一令牌至多一次成功”的数据库约束（第二次审计P2-1） | 已按D-004增加部分唯一索引 `UNIQUE(token_id) WHERE result='ACCEPTED'`，并定义 `VerificationResult` | `docs/DATABASE_CONTRACT.md`、`docs/ENUMS.md` | 并发双核销最终防线落在应用层，违反数据库负责不可绕过完整性 | application与HTTP并发各恰好一次ACCEPTED；TE-20261201-11 | 朱承威 | RESOLVED_IN_RC；真实PostgreSQL并发已通过 |
| R5-09 | LOW | `API_CONTRACT.md` 称“住宿行 quantity 固定为1”，但 `LodgingSelection` 无该字段（第二次审计P2-2） | 改为“不提供 quantity，每行固定生成数量为1的订单项，房间数量由数组长度表达” | `docs/API_CONTRACT.md` | 前后端对住宿数量权威来源理解不一 | 契约审查；证据TE-20261126-07 | 共同 | RESOLVED_IN_RC |
| R5-10 | LOW | `contract-change` Skill 仅要求“四份事实源”，导致ER文档漏同步（第二次审计G-3） | 改为8项显式消费者清单，并写入验收标准 | `.agents/skills/contract-change/SKILL.md` | 同类漏改重演 | `quick_validate.py` 通过；证据TE-20261126-08 | 共同 | RESOLVED_IN_RC |
| R6-01 | HIGH | 公共契约 PR #2 曾为0 review，后端实现曾在单一 PR #3 累积到11214行新增 | 历史上拆为#4→#5→#6→#7→#8→#9→#3；单人主责获批后，以最终分支吸收#2历史并由#3整体集成，避免旧冻结状态与重复审计ID在每层重复冲突 | PR #2~#9、V1~V10、后端实现 | 最终PR仍较大且无独立Review/CI，但所有历史提交可达且完整回归通过 | #2=`bac23f8`、#3=`157ac11`；各层head祖先检查；TE-20261201-15 | 朱承威 | CLOSED；#5~#9关闭为superseded，未删分支/改写历史 |
| R6-02 | HIGH | 创建订单幂等仅“先查后插”；并发同一 `(user_id,key)` 会竞态，败方可能得到数据库唯一冲突而非重放/`IDEMPOTENCY_CONFLICT` | 已在查询前按用户+键获取 PostgreSQL 事务级 advisory lock，并增加同请求8并发、异请求2并发测试 | `BookingApplicationService`、`OrderMapper`、BK-02 测试 | 客户端重试可能收到 500/数据库异常，违反 API 幂等契约 | 真实 PostgreSQL 并发测试 TE-20261127-14 | A | REMEDIATED_PENDING_REVIEW |
| R6-03 | HIGH | `ResourceUnitMapper.countStayModeSupport` 已定义但从未调用，资源类型不支持的 `stayMode` 仍可进入报价/占用流程 | catalog 公开端口已校验资源类型与住宿模式关系，并覆盖 DAY_PASS 正反例 | catalog/booking、BK-01 测试 | 不支持的住宿模式可能被下单，违反 D-001 与数据库契约 | 集成测试 TE-20261127-14 | A | REMEDIATED_PENDING_REVIEW |
| R6-04 | HIGH | `serviceDates()` 只展开 `[startLocalDate,endLocalDate)`；同日 DAY_PASS 得到空集合并被拒，且未按 `Asia/Shanghai` 归一服务日 | 已按业务时区和 stayMode 分别计算服务日；DAY_PASS 同日产生1个服务日，并验证跨输入偏移量 | `CreateLodgingOrderCommand`、`BookingApplicationService`、BK-01 测试 | DAY_PASS 核心场景不可用，跨偏移量输入可能计价错日 | 集成测试 TE-20261127-14 | A | REMEDIATED_PENDING_REVIEW；开放规则仍属BK-01 |
| R6-05 | MEDIUM | POM/开发文档宣称默认 `mvn test` 不连数据库，但 `SnowfieldApplicationTests` 激活 `test` profile 并启动 Flyway；无凭据时默认构建失败 | 数据库上下文门禁重命名为 `SnowfieldApplicationIT`，仅 `-Pdb` 纳入；同步 Windows 命令 | 测试类、开发文档 | 新成员和 CI 无数据库时无法执行默认构建，现有文档误导 | 无凭据默认测试13/13；TE-20261127-14 | A | REMEDIATED_PENDING_REVIEW |
| R6-06 | MEDIUM | `DEVELOPMENT.md` 与 `CHANGELOG` Known limitations 仍停留在 S2/仅 V1/无并发结果，落后于当前 V1~V5 与 101 测试事实 | 本轮同步当前阶段，但保留“未形成完整业务闭环”的边界 | 进度文档、Changelog | 交接时可能误判进度或重复工作 | 与任务板、Git log、TE-20261127-13 对照 | A | REMEDIATED_DOCS；代码缺口仍 OPEN |
| R6-07 | HIGH | 契约要求同一创建请求不得重复 `resource_unit_id`，原实现只会在重叠区间时被排斥约束间接拒绝，非重叠重复资源可通过 | application 层在任何写入前对请求资源ID去重，并增加非重叠重复资源反例 | `BookingApplicationService`、BK-02 测试 | 一个购物车可能重复选择同一具体资源，违背多间房语义 | 集成测试 TE-20261127-14 | A | REMEDIATED_PENDING_REVIEW |
| R6-08 | MEDIUM | 候选契约定义了 `resource_open_rule`，但未说明 OVERNIGHT 应校验入住时刻、完整住宿区间还是逐业务日窗口 | D-008：无规则默认关闭；OVERNIGHT只校验到店日入住窗口；DAY_PASS校验同日完整区间；最高优先级并列拒绝 | DB/API/流程/需求、catalog/booking与测试 | 防止跨夜住宿被单日营业窗口错误拒绝，也防止无规则/冲突规则静默放行 | 定向27/27、默认21/21、全量175/175；TE-20261201-04 | 朱承威 | RESOLVED_IN_RC；待集成 |
| R6-09 | HIGH | `BookingApplicationService.toJson` 手写转义未处理 JSON 控制字符，含换行规则描述会令 `::jsonb` 写入失败 | 改用项目既有 Jackson 3 `JsonMapper` 序列化结构化 Map，并用真实 PostgreSQL IT 覆盖换行/引号/反斜杠/中文 | booking 创建订单、价格说明 JSONB | 合法规则描述可能导致整单事务失败 | 单项 IT 与 clean 全量回归 TE-20261127-16 | A | REMEDIATED_PENDING_REVIEW |
| R6-10 | MEDIUM | `item_name_snapshot` 固定为“木屋资源 ID”，没有保存真实 `resource_unit.name` | catalog 快照增加资源名并由 booking 原样写入订单明细；不改数据库/API契约 | catalog/booking、订单历史快照 | 非木屋资源名称错误，历史订单与报表失真 | 单项 IT 与 clean 全量回归 TE-20261127-16 | A | REMEDIATED_PENDING_REVIEW |
| R6-11 | HIGH | Auth/User/Order/Cancel DTO不完整，无法无歧义实现HTTP | D-009完成Auth/User，D-010完成Order/Cancel及联系人快照 | API/DB契约、identity/booking/order API | 防止前端形成第二套DTO或提交客户端userId | 认证4/4、订单3/3、全量182/182；TE-20261201-05/06 | 朱承威 | RESOLVED_IN_RC；待集成 |
| R8-01 | MEDIUM | ENUM声明`UserStatus.LOCKED`，但V1检查约束和认证代码只支持ACTIVE/DISABLED | D-011移除未实现且未使用的LOCKED | ENUM、身份消费者 | 避免前端/API发送数据库必拒绝的状态 | 全仓库业务值搜索；默认/全量回归 | 朱承威 | RESOLVED_IN_RC |
| R6-12 | MEDIUM | 安全配置只校验 issuer 非空，未拒绝相对/非HTTP URI；CORS Origin 也未拒绝通配、非HTTP或带路径值 | 启动时统一校验绝对 HTTP(S) URI；CORS Origin 额外限制为纯 origin；增加配置单测及错误issuer/签名/角色真实HTTP反例 | identity security、部署配置 | 错误配置可能在运行期才暴露，或扩大跨域访问边界 | 默认18项、定向14项、全量152项；TE-20261128-02 | A | REMEDIATED_PENDING_REVIEW |
| R6-13 | MEDIUM | Swagger UI 与 OpenAPI 在部署配置中默认开启，且应用未显式配置 CSP、Referrer Policy、Permissions Policy | 保留Spring默认缓存/nosniff/Frame/HSTS防护，补CSP、Referrer/Permissions Policy；文档端点改为环境变量显式开启，test profile单独开启 | identity security、application配置、Web IT | 生产误暴露接口结构，浏览器响应缺少纵深防护 | 文档启用/禁用10项、HSTS secure/HTTP对照、默认18项、全量157项；TE-20261128-04/05 | A | REMEDIATED_PENDING_REVIEW；真实TLS/代理验收NOT RUN |
| R6-14 | MEDIUM | 支付幂等请求头原先只校验非空，而 V4 的 `payment.idempotency_key` 为 `varchar(128)`；129字符会触发数据库异常并由HTTP返回500 | application 在锁定订单和写库前按Unicode code point校验最多128字符；新增application与真实HTTP正反例，保留修复前失败 | payment application/API、V4既有列约束 | 合法客户端错误被误报为服务器错误，且异常请求进入数据库事务 | 128 ASCII及128非BMP字符成功；129字符返回`VALIDATION_FAILED`且零写入；全量161项；TE-20261128-06 | 朱承威 | REMEDIATED；API契约公开长度说明待负责人统一补齐 |
| R6-15 | MEDIUM | `GlobalExceptionHandler` 未处理 `HttpMediaTypeNotSupportedException`，支付接口收到 `text/plain` 时落入通用500 `INTERNAL_ERROR` | 映射到既有400 `VALIDATION_FAILED`；增加单元及真实HTTP测试，并同时覆盖畸形JSON、缺失请求体、非法路径ID与零写入 | common web、payment HTTP | 客户端协议错误被误报为服务端故障，污染告警与重试判断 | 修复前20项中1失败；修复后定向24/24、默认19/19、全量166/166；TE-20261128-07 | A | REMEDIATED_PENDING_REVIEW |
| R6-16 | HIGH | 支付映射未声明`produces`，`Accept: text/plain`会先成功写支付再在响应序列化阶段返回406；错误HTTP方法也被通用处理器误报500 | 显式声明JSON consumes/produces，让406在Controller前发生；405保留标准状态并使用既有`VALIDATION_FAILED`信封；406因客户端拒绝JSON而无响应体 | payment API、common web | 客户端收到失败但支付已落库，可能错误重试并造成状态认知不一致 | 修复前22项2失败，过渡复测发现payment=1；修复后定向28/28、默认21/21、全量170/170；TE-20261128-08 | A | REMEDIATED_PENDING_REVIEW |
| R6-17 | HIGH | Spring Security 使用 `anyRequest().permitAll()`，未来新 Controller 若遗漏路径规则会默认公开 | 保留健康、认证和文档的显式白名单，其余路由默认需认证；新增匿名401/已认证404真实HTTP边界 | identity security、Web IT | 遗漏配置的新端点可能未授权暴露 | 定向24/24、默认21/21、全量172/172；TE-20261128-09 | A | REMEDIATED_PENDING_REVIEW |
| R6-18 | MEDIUM | 启动类已有 `@EnableScheduling`，但只有直接调用过期服务的IT，无法证明调度器真实触发 | 新增独立 `OrderExpirySchedulingIT`，用短首次延迟+长固定间隔验证一次真实后台扫描，避免污染其他测试上下文 | 调度配置、订单/住宿过期IT | 生产若未实际触发，到期占用不会释放 | 真实PostgreSQL中订单/明细转`EXPIRED`、住宿转`RELEASED`且历史各一条；全量172/172；TE-20261128-09 | A | REMEDIATED_PENDING_REVIEW |
| R6-19 | HIGH | 第五次独立审计确认47个提交仍为单一作者，且前端工程尚未创建 | 2026-12-01 项目负责人改为独立完成全部范围；第二作者不再是项目目标。2026-12-02 经明确授权完成 INF-05 工程初始化 | `frontend/`、Issue #10、任务板 | 前端起点已建立；真实业务页面仍未完成，且不以第二作者或队友在线状态衡量进度 | Issue #10 改派记录；TE-20261202-02 lint/build 与前端 PR 证据 | 朱承威 | CLOSED；INF-05完成，业务功能仍按INF-06/UI任务跟踪 |
| R7-01 | HIGH | `develop` 分支保护曾要求 1 个 approving review 且 `enforce_admins=true`，与单人主责且不依赖队友批准的流程冲突 | 经项目负责人明确授权，仅把 required approving review count 从1改为0；保留管理员保护、禁止强推/删除、PR自审与测试门禁 | GitHub `develop` 分支保护、PR #2~#9 | 单人现可在满足其他门禁后集成；平台不再提供第二人独立审查 | 修改后 API 读回 count=0、enforce_admins=true、force-push/delete=false；TE-20261201-02 | 朱承威 | CLOSED；保护规则读回验证通过 |
| R7-02 | MEDIUM | R6-17 已把未登记路由改为默认需认证，但 `WebContractIT` 仍以匿名请求期待404；当前全量回归稳定得到401并失败 | 按 fail-closed 契约把该用例改为匿名401 `AUTH_REQUIRED`；保留 `SecurityPaymentWebIT` 的有效JWT后404 `RESOURCE_NOT_FOUND` 反例 | Web契约测试、安全边界说明 | 测试期待与真实安全策略冲突会阻断全量门禁，误导匿名路由行为 | 修复前172/173；定向54/54、最终全量173/173；TE-20261201-03 | 朱承威 | REMEDIATED；测试与既有R6-17语义一致 |
| R8-02 | HIGH | 装备取件未校验订单已支付，且未把订单项转为IN_USE；资产已取走后整单仍可能取消 | D-028要求订单/订单项CONFIRMED；取件转IN_USE、归还转FULFILLED并写状态历史 | rental/order application、Mapper、API测试 | 产生未支付履约或取消后资产仍在外的事实分裂 | 未支付取件400、已取件取消400、归还FULFILLED；TE-20261201-14 | 朱承威 | REMEDIATED；全量249/249 |
| R8-03 | HIGH | 维修与资产预订只有跨表查询、没有共同锁；并发时可能两边同时通过，损坏返还也可能覆盖未来租赁 | 预订/维修统一锁equipment_model，锁资产后检查另一表；损坏维修冲突整次回滚 | booking/rental事务、并发测试 | 同一资产同时被租和维修，或归还破坏后续订单 | 预订/维修并发恰好一个201一个409；未来租赁冲突回滚；TE-20261201-14 | 朱承威 | REMEDIATED；全量249/249 |
| R8-04 | MEDIUM | 手工维修不写MAINTENANCE_IN，且没有完成维修端点，资产可能永久停留MAINTENANCE | 手工建维修写入流水；新增完成端点及OPEN/IN_PROGRESS→COMPLETED、MAINTENANCE_OUT和条件恢复AVAILABLE | rental API/application/persistence、契约 | 审计流水不完整、资产无法恢复可租 | 进出流水、重复状态、资产恢复真实HTTP测试；TE-20261201-14 | 朱承威 | REMEDIATED；全量249/249 |
| R8-05 | MEDIUM | 装备管理端点虽公开幂等键≤128，但Controller只校验非空 | 四个端点统一`@Size(max=128)`，在业务写入前返回400 `VALIDATION_FAILED` | rental Controller、HTTP测试 | 129字符请求可能进入持久层或产生不一致错误 | 129字符零维修/零流水；TE-20261201-14 | 朱承威 | REMEDIATED；全量249/249 |
| F-01 | P2 | `GET /orders/me` 无状态/关键字筛选参数，契约无订单过滤DTO | 前端先做当前页客户端筛选；是否增加`status`/`orderNo`参数待负责人批准，不自行改契约 | API_CONTRACT、订单查询 | C-09 无法服务端筛选 | 契约审查；前端方案CONTRACT_AUDIT §5 | 朱承威 | OPEN（设计阶段登记） |
| F-02 | P1 | `OrderResponse`不含核销码，明文仅在支付成功响应中出现一次；刷新/换设备后用户无法再查看自己的核销码 | 待负责人决定：接受“仅一次”并强化现场核验提示，或走`contract-change`增加不含明文的令牌状态查询 | API_CONTRACT、payment/verification | C-08/C-10 用户体验与现场核销 | 契约审查；CONTRACT_AUDIT §2.7/§5 | 朱承威 | OPEN；本阶段未改契约 |
| F-03 | P1 | `GET /admin/statistics/overview`只有路径，无DTO；FR-G五类指标无字段；`v_*`视图仍为候选 | 待统计口径确定后再定DTO并实现前端图表，不编造字段 | API_CONTRACT、reporting、FR-G | B-02/B-13不可实现 | 契约审查；CONTRACT_AUDIT §2.9 | 朱承威 | OPEN |
| F-04 | P1 | `/admin/resources`、`/admin/resource-open-rules`、`/admin/price-rules`、`/admin/orders`、`/admin/ski-sessions`、`/admin/lift-slots`只有路径，方法/请求体/响应/分页未定义 | 需先走`contract-change`定义DTO，再实现B-05/B-07/B-08/B-09/B-03 | API_CONTRACT、admin端点 | 管理端CRUD不可实现 | 契约审查；CONTRACT_AUDIT §5 | 朱承威 | OPEN |
| F-05 | P2 | 无“按资源查询占用/维修区间”接口，房态日历无法区分HELD/CONFIRMED/维修 | 建议新增管理端占用查询端点；期间B-06标记BLOCKED | API_CONTRACT、catalog/booking | B-06不可实现 | 契约审查；CONTRACT_AUDIT §5 | 朱承威 | OPEN |
| F-06 | P1 | 装备管理只有写动作，无租赁列表/资产列表查询接口，前端无法获得`rentalId`/`assetId` | 建议新增`GET /admin/equipment/rentals`、`/assets`等查询端点 | API_CONTRACT、rental | B-10/B-11取件归还不可操作 | 契约审查；CONTRACT_AUDIT §5 | 朱承威 | OPEN |
| F-07 | P3 | 资源/商品/装备型号均无图片字段，C端无法展示真实图片 | 本期用自绘分类插画并标注“示意图”，不使用第三方图片 | DATABASE_CONTRACT、catalog | C-01~C-06视觉表现 | 设计取舍记录；CONTRACT_AUDIT §2.2 | 朱承威 | ACCEPTED_DESIGN_TRADEOFF |
| F-08 | P2 | `OrderItemResponse`只有`lodging/ski/lift`子对象，缺少`equipment` | 2026-12-23 按 **D-029** 补充 `OrderItemResponse.equipment`：`modelId/modelCode/modelName/trackingMode`、`rentalPeriod{startAt,endAt}`、`rentalStatus`、`quantity`、`depositAmount`、`assetCodes`、`pickedUpAt/overdueAt/returnedAt`；只读投影 `equipment_rental`+`equipment_model`，不新增枚举/表/第二套库存事实 | `docs/API_CONTRACT.md`、`OrderResponse`、`OrderQueryPort`、`OrderController`、`OrderWebIT` | C-10/B-04 可看到装备租期与状态 | 契约审查 + 真实 PostgreSQL HTTP 断言（TE-20261223-05） | 朱承威 | CLOSED（PR 合并后生效） |
| F-09 | P3 | 装备租赁可能为`OVERDUE`，但用户订单详情无装备子对象，看不到逾期提示 | 随 F-08 一并解决：`equipment.rentalStatus` 直接暴露 `RentalStatus`（含 `OVERDUE`）与 `overdueAt` | `docs/API_CONTRACT.md`、`OrderResponse` | 用户可自行判断逾期 | 同上，含 OVERDUE 断言 | 朱承威 | CLOSED（PR 合并后生效） |
| F-10 | P2 | `POST /quotes`只接受住宿数组，滑雪/缆车/装备无报价接口；而`POST /orders`要求必填`expectedTotal` | 前端暂按已知单价求和并提示以服务端重算为准；建议增加四类报价或允许`expectedTotal`为空 | API_CONTRACT、booking | C-07可能频繁触发`PRICE_CHANGED` | 契约审查与代码核对；CONTRACT_AUDIT §5 | 朱承威 | OPEN |
| F-11 | P3 | `GET /price-calendar`契约定义但未实现 | 随F-04一并处理 | API_CONTRACT、pricing | B-07预览不可用 | 代码端点检索；CONTRACT_AUDIT §1 | 朱承威 | OPEN |
| F-12 | P3 | `GET /packages`契约定义但未实现 | 随PKG-01处理 | API_CONTRACT、pricing | 套餐入口暂不做 | 代码端点检索；CONTRACT_AUDIT §1 | 朱承威 | OPEN |
| F-13 | P2 | `GET /equipment/models` 已实现，但 `API_CONTRACT.md` 未写 Controller 实际要求的 `campgroundId/from/to`、时间窗口校验及数组响应语义 | 后续走 `contract-change` 同步既有实现，不在前端猜字段；实现前沿用代码事实并显式标注契约缺口 | API_CONTRACT、rental API | C-06 无法仅凭公共契约无歧义联调 | Controller/API 契约交叉核对；FRONTEND_DESIGN_RESEARCH §12.2 | 朱承威 | OPEN；本阶段未改契约 |

关闭规则：`RESOLVED_IN_RC` 不是正式关闭；项目负责人批准、适用测试及合并证据齐全后才可改为 `CLOSED`。独立第二人 Review 可作为附加证据，但不是必要条件。


## P2：`GET /resource-types` 缺少必填参数时返回 500 而非 400

- 编号：ISSUE-20261222-01 | 严重度：P2 | 状态：IN_REVIEW
- 发现时间：2026-12-22 14:15 +08:00
- 来源：干净库主流程验证（TE-20261222-01）
- 现象：`GET /api/v1/resource-types`（不带 `campgroundId`）返回 `500 INTERNAL_ERROR`；契约（`docs/API_CONTRACT.md` D-012）要求该参数为必需正整数，缺参应返回 400 `VALIDATION_ERROR`。
- 已带参数时行为正确：`?campgroundId=N` 返回 200 与 5 类资源。
- 推断原因：缺失必填 `@RequestParam` 抛出的 `MissingServletRequestParameterException` 未被全局异常处理器映射为 400，落入兜底 500。
- 影响：仅影响错误响应语义，不影响正常查询；前端始终携带该参数，未造成功能故障。
- 建议方案：在全局异常处理中补充 `MissingServletRequestParameterException` / `MethodArgumentTypeMismatchException` → 400 `VALIDATION_ERROR`，并加一条接口契约测试。
- 关联：PR #20 发布范围内未修复；需单独 FIX 任务。
- 2026-12-23 本地修复：为 `MissingServletRequestParameterException` 增加 HTTP 400 映射，采用公共错误码 `VALIDATION_FAILED`（此条历史描述中的 `VALIDATION_ERROR` 属笔误）。类型不匹配已有 400 映射。修复前后证据见 TE-20261223-01，待审查与合并。

### 2026-12-23 状态更新

- `Janovo2117` 提交 PR #24 `fix(api): handle missing request parameters`（提交 `92b6b1a`，基于 `5db0b4f`，目标 `develop`），补充缺参→400 映射并新增 2 个回归用例。
- `kamiweiwei12` 于 2026-12-23T05:06:09Z 对该 PR 给出 APPROVED；随后 PR 于 2026-12-23T06:38:52Z 被关闭，`mergedAt=null`，修复未进入 main 或 develop。
- 2026-12-23 收口：按用户指令重开 PR #24，负责人在分支内合并最新 `develop` 解决日志冲突（双方记录全保留）后本地复核：默认测试 23/23 PASS（含新增 `CatalogControllerTest` 2 例），错误码 `VALIDATION_FAILED` 与 API 契约 400 约定一致。合并证据见 TE-20261223-03，本条随之关闭。
- 状态：**CLOSED**（2026-12-23，PR #24 合并后生效）。

### 2026-12-23 D-031 进度
F-05 查询接口与房态月历已实现，待浏览器验收。F-04 部分完成（订单、资源状态、价格）；资源新建、开放规则维护、冬季容量、F-11 独立价格预览不在本轮。F-08/F-09 已接入订单详情，实际浏览器展示待验收。PR #24 已于 08:16:28Z 合并，历史关闭状态以 OP-20261223-D031 为准。

### 2026-12-24 D-031 §7.1 验收后续

`TE-20261224-01` 六步浏览器人工验收功能通过（查单/日历/价格规则/取消释放/维修/403）。F-05 的浏览器验收已执行；本轮不改产品代码、契约或迁移，以下为验收中发现的文档/环境问题：

## P2：手册 §4 fixture 在 PowerShell 5.1 管道中中文名乱码

- 编号：ISSUE-20261224-01 | 严重度：P2 | 状态：OPEN
- 发现时间：2026-12-24 14:10 +08:00
- 来源：按 `MANUAL_ACCEPTANCE_GUIDE.md` §4 执行 fixture（TE-20261224-01）
- 现象：Windows PowerShell 5.1 中执行 `Get-Content -Raw .\scripts\jmeter\create-order-fixture-setup.sql | docker exec -i snowfield-db psql -X -U snowfield -d snowfield_test`，UTF-8 文件经管道按 ANSI 代码页转码后写入，`campground`/`resource_type`/`resource_unit` 的中文 name 变成 `鍒涘缓璁㈠崟...` 等乱码；之后 §7.1 第 3 步无法按中文名「创建订单压测营地」选择营地。
- 影响：仅显示名，资源/库存/下单功能本身正常；但阻断按手册用中文名操作与对照页面。
- 本轮处理：只读确认 UTF-8 字节被 GBK 二次编码；在 `snowfield_test` 对 4 行 name 做 UPDATE 并显式 COMMIT 恢复；未改 fixture 文件、手册或产品代码。
- 建议：手册 §4 改为 `cmd /c "docker exec -i snowfield-db psql -X -U snowfield -d snowfield_test < scripts\jmeter\create-order-fixture-setup.sql"` 以按字节直传，或先设置 `[Console]::OutputEncoding`/`$OutputEncoding` 为 UTF-8。需负责人裁定后单独修复文档。
- 关联证据：TE-20261224-01、`docs/testing/results/2026-12-24/manual-d031/SUMMARY.md`。

## P3：验收指南 §10「Console error」与预期业务 4xx 自动 log-error 的判定冲突

- 编号：ISSUE-20261224-02 | 严重度：P3 | 状态：OPEN
- 发现时间：2026-12-24 14:30 +08:00
- 现象：按 §7.1 做反向用例时，Chrome DevTools 对 409/404/403 响应自动输出 `Failed to load resource: ...`（console 类型 error）；页面无 JS 异常、无白屏、无 5xx，错误由页面 ErrorAlert 正确展示。§10 字面要求「Console error」必须记 FAIL。
- 影响：不澄清会把所有通过业务反向验证的验收项判为 FAIL，或诱使验收者跳过反向用例。
- 建议：手册区分「未捕获 JS error / 非预期 console error」与「预期业务拒绝 4xx 的浏览器自动网络日志」并规定后者记录口径；产品无需修改。
- 关联证据：TE-20261224-01。

### 2026-12-24 | D-031 验收后续（TE-20261224-02）
- ISSUE-20261224-01 CLOSED（手册命令修复）。§4、§9 改为原始字节输入并指定 UTF-8；PowerShell 5.1 到容器的两个文件摘要一致。未重写保留中的验收库。
- ISSUE-20261224-02 CLOSED（判定口径澄清）。按负责人确认接受 §7.1 六步。10 条预期拒绝及 1 条独立工具误探分别保留；应用主动请求错误地址仍判 FAIL。

### F-03 进度 | D-030
负责人已确认统计口径，管理员 overview 和看板已接入。待浏览器复核。现有库存及运营状态无法还原完整历史供给，页面披露估算边界。

### D-032 | F-10 / F-13
F-13 已按 RentalController 补足参数与非分页返回。F-10 使用目录重查预估与服务端订单重算，仍无独立冬季 /quotes。变价需主动确认；待 §7.3 浏览器验收。

### D-034 | 住宿价格可见性
预览 main 营地没有启用的价格规则，列表此前仅展示基础价。已补演示数据与逐房合计。正式节日表仍需运营配置。D-032 的混合购物车未提供套餐与多日折扣，分别交 D-035、D-036。

### D-035-A | 2026-12-25 | P1 OPEN | 负责人 | PKG-01
API_CONTRACT 已声明组合选择，运行时 DiscoveryController、OrderController 仍拒绝非空套餐。V10 quantity 无法同时表达房间数与晚数。先确认 D-035，再以混购成交、押金、并发与失败回滚实测关闭。

### D-035-A | IN_REVIEW | 2026-12-25
已按方案 A 接入实际接口与交易。见 TE-20261225-D035B。待集成与负责人验收。开发或演示环境仅在隔离的 snowfield_test 迁移到 V12 且 main 目录满足脚本要求时，在同一 psql 会话先 SET snowfield.preview = on 再执行 scripts/demo/stay-ski-packages.sql。脚本只新增，重复编码回滚。

### D-036-A | 2026-12-26 | P1 OPEN | 负责人
D-035 仍按住宿与套餐计价，单独冬季选择未接 /quotes。多日优惠需先确认连住与日票范围，特别是同日多份与人数变化。候选规则和金额验收见[设计稿](../design/MULTI_DAY_PRICING.md)。

### D-036-A | IN_REVIEW | 2026-12-26
负责人批准 A。独立分支验证见 TE-20261226-D036B。待集成时注意 Alpine 七日比价应显示单晚原价，不能直接取整周连住折后价。

### AB-01 | 2026-12-26 | RESOLVED | D-034–036
七晚连住分摊金额不能用作独立单晚价格。改为逐晚询价，每批最多三晚，跨年与移动端回归见 TE-20261226-AB。

### D-037-A | 2026-12-26 | P1 RESOLVED | 朱承威
并发修改可能覆盖已发布套餐。更新检查原 updated_at，写入新版本，冲突返回 409，见 TE-20261226-D037。

### A38-01 | 2026-12-26 | P1 RESOLVED（修复分支）
审计复现已使用票码与整单退款同时存在。取消现检查整单 USED 票码，核销和取消先锁主单。见 TE-20261226-A38-FIX。无历史数据修复。A38-02 仍待决，明细为 CONFIRMED 时界面可能仍显示取消入口，后端拒绝退款。

### A38-02 | 2026-12-26 | RESOLVED（修复分支）
负责人已确认聚合规则，票务与装备履约同步更新主单。见 TE-20261226-A3802。住宿尚未提供独立完成入口，含未履约住宿的订单保持使用中。
### A38-02-UI | OPEN | D-033 集成待办
独立分支 feature/admin-fulfillment 的 fulfillmentRules.ts 仍只接受 CONFIRMED 主单。集成时放行 IN_USE 并验证其余取件限制和混单操作。

### A38-02-UI | 2026-12-26 | RESOLVED（修复分支）
已按 A38-02 放行使用中主单的合格租赁，浏览器实测见 TE-20261226-D033UI。原独立分支保留作为来源，未同步修改。

### D-038-A | 2026-12-27 | P1 RESOLVED（任务分支）
原住滑套餐住宿无完成入口。现按项进出并聚合，后端限制前客仍在住时重复入住。见 TE-20261227-D038。未到店、未用票过期不自动结单，沿用人工判断边界。

### A39-P1 | 2026-12-27 | P1 RESOLVED（任务分支）
A39 审计复现未归还单件重复发放、批量可发 4 件却累计发放 8 件、租期结束后首次取件。现按型号锁、实物余量、已绑定资产及数据库时钟核验，见 TE-20261227-A39P1。仅约束新取件，既有异常记录未追溯修正。

### ISSUE-20261230-ROOM | P1 OPEN
同房同晚 HTTP 抢订偶发 500，首次 49 次异常，复跑 49 次正常冲突。数据库记录排斥检查期间死锁。独立副本的初步验证见 TE-20261230-ROOM。

2027-01-01 更新：test/room-race 已应用行锁修复并完成定向回归，待评审。即使日期不同，同房下单也会短暂排队。见 TE-20270101-ROOM-LOCK。

2027-01-02 | ISSUE-20261230-ROOM CLOSED | #37 e98fc8b。两次 PostgreSQL 16 全量回归各含三轮同房争抢，未见异常响应，见 TE-20270102-3739。长稳态未测。

2027-01-02 | CONTACT-ER | 本地修正两处图示基数和结算电话格式，待评审。既有非标准联系电话需在下次结算时更正，旧订单读取不受影响。见 TE-20270102-CONTACT。
