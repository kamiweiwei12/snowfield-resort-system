# 人工决策日志

## 已批准

### D-001：price_rule.stay_mode关系约束

- 状态：`APPROVED_IN_RC`，2026-11-25（Asia/Taipei）。
- 最终决定：方案B。
- 批准证据：仓库所有者/项目负责人 `kamiweiwei12` 在本项目Codex任务中回复“批准”，承接上一消息明确列出的D-001=B、D-002=A。
- 原因：现有历史只确认单规则胜出，没有证据决定是否允许“全营地+住宿模式”的宽范围价格规则。
- 方案A（较严格）：`stay_mode`非空时必须同时有 `resource_type_id`，并以 `(resource_type_id, stay_mode)` 外键引用 `resource_type_stay_mode`。优点是数据库可强制兼容；缺点是不支持全营地DAY_PASS/OVERNIGHT规则。
- 方案B（较灵活）：允许 `resource_type_id` 为空、`stay_mode`非空；`stay_mode`使用公共枚举/CHECK，资源类型级规则在发布时检查兼容。优点是支持宽范围规则；缺点是完整性部分依赖发布服务。
- 影响：数据库约束、价格规则管理API、冲突检测和测试。
- 落地约束：允许全营地住宿模式规则；`stay_mode`受枚举/CHECK约束。资源类型兼容性由发布服务校验，报价查询再次限制支持模式；不建立会排除宽范围规则的复合外键。
- 审批边界：已进入v1.0-rc，但仍须 `Janovo2117` 在正式PR中Review；当前不得创建Flyway。

### D-002：RentalStatus.OVERDUE写入执行器

- 状态：`APPROVED_IN_RC`，2026-11-25（Asia/Taipei）。
- 最终决定：方案A。
- 批准证据：同D-001。
- 原因：历史定义了OVERDUE状态，但没有确认由定时任务还是访问时惰性校正。
- 方案A：Spring定时任务按 `Asia/Shanghai` 扫描并幂等更新。优点是状态及时；缺点是需要调度与时钟测试。
- 方案B：读取、取还或管理员对账时惰性更新。优点是实现简单；缺点是数据库状态可能晚于真实截止时刻。
- 共同不变量：逾期不自动释放库存；归还后转RETURNED并写流水。
- 影响：后台执行方式、运维语义、API展示和时间测试。
- 落地约束：后端按可配置周期幂等扫描并写入OVERDUE；逾期不释放库存，实际归还才释放。需要可控时钟、重复扫描和并发扫描测试。
- 审批边界：已进入v1.0-rc，但尚无代码或测试，仍须正式PR Review；当前不得实现执行器。

### D-003：住宿占用状态的枚举归属

- 状态：`APPROVED_IN_RC`，2026-11-26（Asia/Shanghai）。
- 最终决定：方案A，新建独立 `OccupancyStatus` 枚举（`HELD/CONFIRMED/IN_USE/RELEASED`），不复用 `OrderItemStatus`。
- 批准证据：项目负责人于 2026-11-26 10:19 +08:00 回复“全按推荐”，对应执行计划的决策1推荐项A。
- 原因：第二次审计P2-3指出 `lodging_reservation.occupancy_status` 的取值不在任何公共枚举中，`ENUMS.md` 规定枚举必须在DB/Java/OpenAPI/TypeScript完全一致，DDL无从生成CHECK。
- 方案A：独立枚举，占用只表达“是否仍占用资源时间区间”，不混入 `FULFILLED/EXPIRED` 等履约语义；待支付占用统一为 `HELD`，补 `RELEASED` 终态。
- 方案B（未采纳）：复用 `OrderItemStatus`，改动更小但混淆两套语义。
- 影响：`DATABASE_CONTRACT` 排斥谓词由 `PENDING_PAYMENT` 改为 `HELD`；后续DDL与DTO按新枚举生成。
- 审批边界：已进入v1.0-rc，仍须 `Janovo2117` 在PR #1中Review；当前不得创建Flyway。

### D-004：核销“同一令牌至多一次成功”的数据库约束

- 状态：`APPROVED_IN_RC`，2026-11-26（Asia/Shanghai）。
- 最终决定：方案A，增加部分唯一索引 `UNIQUE(token_id) WHERE result='ACCEPTED'`，并定义 `VerificationResult` 枚举（`ACCEPTED/REJECTED`）。
- 批准证据：同D-003，对应执行计划的决策2推荐项A。
- 原因：第二次审计P2-1指出核销仅有操作级幂等键 `UQ(operator_id, idempotency_key)`，不同管理员用不同键并发核销同一令牌时，最终防线仍落在应用层行锁，与“数据库负责不可绕过的完整性”冲突。
- 方案A：数据库层强制单次成功；`REJECTED` 事件不受限，可多次记录用于审计。
- 方案B（未采纳）：仅服务层行锁，无数据库约束。
- 影响：`verification_event` DDL、并发核销测试用例；测试当前`NOT RUN`。
- 审批边界：已进入v1.0-rc，仍须PR Review。

## 已有确认的引用

18项业务确认的追加式证据见 `../PHASE2_CONFIRMATIONS.md`。本文件不重复改写历史提案。

### D-006：单人主责与名义协作者边界

- 状态：`APPROVED`，2026-12-01（Asia/Taipei）。
- 最终决定：朱承威（`kamiweiwei12`）独立负责数据库、后端、前端、滑雪/缆车、装备、测试、报告和集成；袁顺熙（`Janovo2117`）仅保留名义队友与 GitHub 协作者身份。
- 批准证据：项目负责人在本项目 Codex 任务中明确要求“自己独立完成”，并说明可不通过队友 Review 或批准执行全部范围。
- 审批边界：负责人可独立裁定公共契约并实施，但必须保留决策、测试、完整 diff 和审计证据；负责人自审不得写成独立 Review，任何代理不得冒用 `Janovo2117`。
- GitHub 边界：用户随后明确授权执行修改；2026-12-01 已将 `develop` 的 required approving review count 从1调整为0，同时保留 `enforce_admins=true`、禁止强推和禁止删除。
- 影响：AGENTS、项目 Skills、契约状态、团队流程、任务板、开发计划、README、审计记录和 Issue #10 归属；Issue #10 已改派给 `kamiweiwei12` 并保留变更评论。

### D-007：price_rule 两个范围维度同时为空的语义

- 状态：`APPROVED_IN_RC`，2026-12-01（Asia/Taipei）。
- 最终决定：`resource_type_id IS NULL AND stay_mode IS NULL` 表示同一 `campground_id` 下全部资源类型、全部住宿模式的通用规则。
- 批准边界：项目负责人已授权单人继续所有非前端交互/审美开发；本决定属于既有后端价格语义澄清，不决定页面呈现。
- 理由：V3 已允许该数据，报价 SQL 已把两个 NULL 维度作为通配，既有创建订单测试也使用此类规则；正式定义现状避免迁移校验变化和隐式行为。
- 不变量：先确认资源类型支持请求住宿模式；规则不可跨营地；宽范围不自动优先，仍按显式 `priority`；最高优先级并列继续返回 `PRICE_RULE_CONFLICT`。
- 影响：数据库/API契约、业务流程、需求、价格查询说明、PostgreSQL/创建订单测试；不修改V3迁移内容或表结构。

### D-008：resource_open_rule 对住宿与日营的校验语义

- 状态：`APPROVED_IN_RC`，2026-12-01（Asia/Taipei）。
- 最终决定：无匹配规则默认关闭；最高优先级必须唯一且 `is_open=true`。OVERNIGHT只校验到店业务日入住时刻位于半开窗口；DAY_PASS要求同一业务日完整区间位于窗口，结束时刻可等于关闭时刻。
- 理由：住宿开放时间用于办理入住，不应要求跨夜期间每一时刻均落在单日营业窗口；日营没有跨夜含义，必须完整受营业窗口约束。冲突配置采用失败关闭，避免隐式ID胜出。
- 兼容性：不改V2表结构或迁移checksum；此前未实现开放规则的创建订单现在会拒绝无规则资源，测试fixture同步加入显式规则。
- 影响：DB/API契约、业务流程、需求、catalog查询、booking创建订单和PostgreSQL回归；ENUM与ER关系无需修改。

### D-009：注册、登录与当前用户HTTP契约

- 状态：`APPROVED_IN_RC`，2026-12-01（Asia/Taipei）。
- 最终决定：注册成功即签发30分钟Bearer token；邮箱trim并小写；密码8~64个Unicode字符且UTF-8不超过72字节；未知邮箱、错误密码和停用账号统一返回`INVALID_CREDENTIALS`。
- 理由：减少注册后重复登录步骤；遵守BCrypt输入上限；不通过响应泄漏账号存在/停用状态。
- 兼容性：新增`EMAIL_ALREADY_REGISTERED`和`INVALID_CREDENTIALS`稳定错误码；不改V1迁移或表结构。
- 影响：API/认证流程/需求/身份application与HTTP；R6-11认证部分关闭，Order/Cancel DTO仍待下一决定。

### D-010：订单创建/查询/取消HTTP契约

- 状态：`APPROVED_IN_RC`，2026-12-01（Asia/Taipei）。
- 最终决定：订单持久化联系人/备注快照；创建新单201、同键重放200；我的订单使用统一分页；详情和取消对非所有者返回404，ADMIN可操作；取消返回`refunded/replayed`。
- 数据迁移：新增V6，只追加三列与非空检查；既有订单从用户资料回填，缺失手机号使用`UNSPECIFIED`；V1~V5不修改。
- 分阶段边界：当前只启用住宿数组，其他数组非空则在写库前返回`PACKAGE_NOT_AVAILABLE`；后续模块复用同一DTO和订单主表。
- 验证：真实HTTP 3/3、默认21/21、PostgreSQL全量182/182，专用空库V1→V6成功。

### D-011：UserStatus与数据库约束一致性

- 状态：`APPROVED_IN_RC`，2026-12-01（Asia/Taipei）。
- 最终决定：从ENUM契约移除`LOCKED`，只保留V1数据库和现有认证实际支持的`ACTIVE/DISABLED`。
- 理由：全仓库业务值搜索仅ENUM出现`LOCKED`；引入新状态会扩大数据库、认证和管理流程，本轮不需要第二套账号锁定语义。

### D-012：公共目录、可用性与报价响应

- 状态：`APPROVED_IN_RC`，2026-12-01（Asia/Taipei）。
- 最终决定：公共目录只返回启用对象；ID和金额保持字符串；可用性用统一分页并过滤模式、容量、开放、维修与有效占用；报价返回逐资源/逐服务日金额及规则解释。
- 并发边界：可用性和报价是查询快照，不预占资源；创建订单继续事务内重算，并由PostgreSQL排斥约束裁决并发。
- 分阶段边界：当前报价只启用住宿选择；滑雪/缆车/装备/套餐非空时明确422，不创建平行报价或订单体系。
- 兼容性：不改Flyway、数据库关系或枚举；新增匿名GET目录/可用性与POST报价安全白名单。

### D-013：冬季活动容量与核销数据库地基

- 状态：`APPROVED_IN_RC`，2026-12-01（Asia/Taipei）。
- 最终决定：新增V7，以统一订单项关联滑雪场次和缆车时段；容量投影由数据库强制`0<=reserved_quantity<=capacity`，场次/时段使用`OPEN/CLOSED/CANCELLED`；核销令牌仅保存64位小写SHA-256摘要。
- 并发与幂等：核销事件以`UQ(operator_id,idempotency_key)`保证操作员级重放，以部分唯一索引保证同一令牌至多一条`ACCEPTED`；后续Service仍须锁定容量/令牌行并在单事务中更新状态和事件。
- 兼容性：只追加V7，不编辑V1~V6；新增`SkiProductKind`、`SkiProductStatus`、`LiftStatus`契约值，不改变已有API响应。
- 分阶段边界：本决定只关闭数据库结构与不可绕过约束，不代表滑雪/缆车创建、取消、支付联动、令牌签发或核销HTTP已经完成。

### D-014：缆车时段价格与冬季公共查询

- 状态：`APPROVED_IN_RC`，2026-12-01（Asia/Taipei）。
- 最终决定：以追加V8在`lift_slot`保存非负`base_price`，不修改V7；冻结滑雪商品、滑雪场次和缆车时段公共响应，ID与金额继续使用字符串。
- 筛选语义：只返回启用营地/商品/缆车、`OPEN`且剩余容量大于0的场次/时段；`startAt`位于`[from,to)`；商品类型可选过滤；场次/时段统一分页。
- 并发边界：响应中的`remainingCapacity`是查询快照，不承诺库存；后续创建订单必须在同一事务内锁容量行、重验并递增。
- 前端边界：本决定只保证后端字段可用，没有决定页面分组、筛选控件、购买路径或视觉呈现。

### D-015：冬季项目接入统一订单容量事务

- 状态：`APPROVED_IN_RC`，2026-12-01（Asia/Taipei）。
- 最终决定：不新增票务或缆车订单接口；扩展既有`POST /orders`，允许住宿、滑雪场次和缆车时段单独或混合提交，沿用一个订单、一个支付边界和一个创建幂等键。
- 事务与锁：服务端重算基础价；全部项目必须同营地；滑雪场次ID升序、缆车时段ID升序`FOR UPDATE`，检查OPEN与余量后递增；任一失败整单回滚。
- 释放：整单取消或待支付过期在既有订单锁与唯一状态迁移门禁内，按预约数量精确递减；终态重放不重复释放。
- 边界：本决定不包含令牌签发/核销、装备、套餐或任何前端交互/视觉方案。

### D-016：核销码签发时机、明文交付与作废生命周期

- 状态：`APPROVED_IN_RC`，2026-12-01（Asia/Taipei）。
- 最终决定：文本核销码在**模拟支付成功的事务内**签发；明文码**仅在该首次成功支付的响应**中一次性返回（`PaymentResponse.verificationCodes[]`），数据库只保存 SHA-256 摘要，幂等重放支付因不重签而不返回明文。订单取消或模拟退款时，把该订单全部 `UNUSED` 令牌置为 `VOID`；`PENDING_PAYMENT` 过期订单从未签发令牌，不触发 VOID。
- 批准证据：项目负责人在本轮任务中明确选择“支付响应一次性返回”；签发/VOID 生命周期由负责人按唯一事实源裁定并留痕，自审不等于独立 Review。
- 理由：明文不落库意味着签发后无法重建；只能在签发那一刻交付。订单进入终态后令牌不应继续可用，VOID 提供可审计的失效状态。
- 兼容性：新增 `PaymentResponse.verificationCodes` 可空数组（重放为空）与 `VerificationCodeResponse` DTO；不改 V7 表结构，不新增令牌状态。
- 影响：API 契约、业务流程、支付 application、订单取消 application、支付/取消测试。

### D-017：一个订单项的核销令牌数量

- 状态：`APPROVED_IN_RC`，2026-12-01（Asia/Taipei）。
- 最终决定：按订单项 `quantity` 签发 N 个令牌（买 3 张票即签 3 个），每个令牌独立明文摘要、独立有效期，核销一次消耗一份。
- 批准证据：项目负责人本轮明确选择“按数量签 N 个”。
- 理由：V7 `verification_token` 只有 `uq_verification_token_hash`，`order_item_id` 上仅为普通索引，结构天然支持一项多令牌；无需新迁移。整体核销会让 quantity>1 无法分次使用。
- 兼容性：不改 V7 迁移、`verification_token` 列或约束。
- 影响：签发 application、支付响应 DTO、核销并发测试。

### D-018：令牌有效期取值

- 状态：`APPROVED_IN_RC`，2026-12-01（Asia/Taipei）。
- 最终决定：`valid_from = ski_session.start_at / lift_slot.start_at`，`valid_until = ski_session.end_at / lift_slot.end_at`，即令牌有效窗口等于其适用场次/时段半开区间。
- 批准证据：项目负责人本轮明确选择“取关联场次/时段窗口”。
- 理由：与“检查适用场次/时段”语义一致，避免固定时长与场次错配；V7 `ck_verification_token_time (valid_until > valid_from)` 自然满足。
- 兼容性：不改表结构；有效期由签发服务从场次/时段权威时间写入。
- 影响：签发 application、核销校验、边界测试。

### D-019：无效令牌处理与 REJECTED 审计

- 状态：`APPROVED_IN_RC`，2026-12-01（Asia/Taipei）。
- 最终决定：令牌状态为 `VOID`、当前时刻不在 `[valid_from, valid_until)` 或 `liftSlotId` 与适用时段不符时，写 `REJECTED` 事件并返回新错误码；完全无法定位到令牌的明文码返回 `VERIFICATION_CODE_NOT_FOUND` 且不写事件（无 token_id 可关联）。新增 V9 为 `verification_event` 增加可空 `failure_code varchar(64)`，保存 REJECTED 的业务错误码，使同键重放能重现原失败；不改 V1~V8。
- 批准证据：项目负责人本轮明确选择“写 REJECTED + 新错误码”；V9 列属于负责人裁定的小型缺口，已留决策与测试记录。
- 新错误码：`VERIFICATION_CODE_NOT_FOUND`(404)、`VERIFICATION_CODE_EXPIRED`(409)、`VERIFICATION_CODE_VOID`(409)、`VERIFICATION_SLOT_MISMATCH`(409)；复用既有 `ALREADY_VERIFIED`(409) 与 `IDEMPOTENCY_CONFLICT`(409)。
- 理由：既有 `TOKEN_INVALID/TOKEN_EXPIRED` 是认证令牌语义且为 401，不可复用；REJECTED 不占用“同一令牌至多一条 ACCEPTED”的部分唯一索引，可多次审计。
- 影响：API 错误码表、V9 迁移、核销 application、错误映射与 HTTP 测试。

### D-020：ASSET 模式资产+时间排斥的数据库落地

- 状态：`APPROVED_IN_RC`，2026-12-01（Asia/Taipei）。
- 最终决定：在 `equipment_rental_asset` 增加冗余 `rental_period tstzrange` 与 `status varchar(16)` 两列，对有效租期（`RESERVED/PICKED_UP/OVERDUE`）建部分 GiST 排斥约束 `(asset_id WITH =, rental_period WITH &&)`；`equipment_maintenance` 单独对 `OPEN/IN_PROGRESS` 维修区间建同形排斥。不新增统一 `asset_reservation` 表。
- 批准证据：项目负责人本轮明确选择“rental_asset 冗余区间列”。
- 已知限制（如实登记）：两张表的排斥彼此独立，数据库不能强制“维修中的资产绝不被租”。租赁事务和维修事务必须在同一 Service 层查询另一张表的有效区间并协同拒绝；该限制由 EQ-02 业务与测试覆盖，不能宣称数据库层已完全禁止跨表冲突。
- 理由：结构改动小、无需同步一张额外权威表；冗余列由租赁事务在写入时从 `equipment_rental.rental_period/status` 同步，订单取消/归还时同步更新。
- 兼容性：新增 V10 迁移，不改 V1~V9；`equipment_rental_asset` 复合主键 `(rental_id, asset_id)` 不变。
- 影响：DATABASE_CONTRACT、BUSINESS_FLOWS、DATABASE_DESIGN、V10 迁移、约束反例与并发测试、EQ-02 业务协同。

### D-021：BULK 模式可用库存的数据库强制程度

- 状态：`APPROVED_IN_RC`，2026-12-01（Asia/Taipei）。
- 最终决定：不把可用量落库为真值列。预留时锁 `equipment_stock` 行，汇总时间重叠的有效租赁数量，`available = total_quantity - maintenance_quantity - overlapping_reserved` 在事务内计算；数据库以 CHECK 保证 `0 <= maintenance_quantity <= total_quantity` 与 quantity 正值。
- 批准证据：项目负责人本轮明确选择“行锁 + 汇总，不落库投影”。
- 理由：遵守契约“不把可用量作为独立真值列”；避免投影列与租赁真值漂移。
- 兼容性：V10 的 `equipment_stock` 只有 `total_quantity`、`maintenance_quantity` 两列，与契约一致。
- 影响：DATABASE_CONTRACT、BUSINESS_FLOWS、V10 迁移、EQ-02 库存锁定与并发测试。

### D-022：V10 补建 package_component 与装备外键策略

- 状态：`APPROVED_IN_RC`，2026-12-01（Asia/Taipei）。
- 最终决定：V4 因 ski_product/lift/equipment_model 未建而故意延后 `package_component`，V7 已补前两者、V10 补齐 `equipment_model` 后再建 `package_component`，使契约中四处目标外键（resource_type/ski_product/lift/equipment_model）全部可建，且一行只有一个目标外键非空的 CHECK 生效。
- 外键策略：所有有交易历史的主数据/资产/订单项引用统一 `ON DELETE RESTRICT`（租赁与库存流水都是履约/审计事实，不允许靠删主数据清除）；唯一例外是 `equipment_rental_asset` 对 `rental_id` 用 `CASCADE`，它是纯从属关联，随租赁删除不丢事实。
- 理由：数据库负责不可绕过的完整性；流水不可变通过触发器禁止 UPDATE/DELETE 实现，因此 `inventory_movement.order_item_id` 也必须 RESTRICT 而非 SET NULL（SET NULL 会修改流水，与不可变冲突）。
- 影响：V10 迁移、DATABASE_DESIGN、约束反例测试。

### D-023：装备租赁定价公式

- 状态：`APPROVED_IN_RC`，2026-12-01（Asia/Taipei）。
- 最终决定：按次计价，`subtotal = equipment_model.rental_price × quantity`；租期 `[startAt,endAt)` 只用于库存/资产占用判断和逾期截止，不改变金额。
- 批准证据：项目负责人本轮明确选择“按次：单价×数量”。
- 影响：订单重算、`price_explanation`、报价一致性、EQ-02 测试。不改 V10 表结构。

### D-024：押金在 v1 的处理

- 状态：`APPROVED_IN_RC`，2026-12-01（Asia/Taipei）。
- 最终决定：`deposit_amount` 计入订单应付总额，即装备订单项 `unit_price = rental_price + deposit_amount`，`subtotal = unit_price × quantity`，`price_explanation` 分别保存租金与押金。因 v1 只有整单支付/整单退款，**押金随整单收取、整单取消时随整单退款，归还时不单独退还押金、不引入部分退款接口**。
- 批准证据：项目负责人本轮明确选择“计入应付总额”；“归还时不单独退押金”为负责人据 v1 冻结边界的裁定，已留痕。
- 风险：押金实际退还时机晚于归还，报告须如实说明；不宣称实现押金部分退款。
- 影响：订单重算、DTO 不变（金额仍在 total_amount）、价格说明、测试。

### D-025：ASSET 具体资产分配时机

- 状态：`APPROVED_IN_RC`，2026-12-01（Asia/Taipei）。
- 最终决定：下单时服务端按 `asset_id` 升序为 ASSET 型号分配未被有效租赁/有效维修占用且状态为 `AVAILABLE` 的具体资产并写 `equipment_rental_asset`；客户端只在 `EquipmentSelection` 提交型号，取件端点不接受指定资产。
- 批准证据：项目负责人本轮明确选择“下单时服务端分配”。
- 影响：创建订单事务、跨表冲突查询、取消释放、取件简化、测试。

### D-026：归还损坏与维修触发

- 状态：`APPROVED_IN_RC`，2026-12-01（Asia/Taipei）。
- 最终决定：归还端点请求体可选 `damage:{description,cost}`；提供时归还事务成功后写 `equipment_maintenance(OPEN)`、资产转 `MAINTENANCE`、写 `MAINTENANCE_IN` 流水；不提供则只写 `RETURN` 流水。独立 `/admin/equipment/assets/{id}/maintenance` 继续可用于非归还场景。
- 批准证据：项目负责人本轮明确选择“归还请求可选 damage 字段”。
- 影响：归还 DTO、归还事务、库存流水、跨表冲突协同、测试。

### D-027：装备履约端点的幂等语义与取件时间边界

- 状态：`APPROVED_IN_RC`，2026-12-01（Asia/Taipei）。
- 最终决定：
  1. `POST /admin/equipment/rentals/{id}/pickup`、`.../return`、`/admin/equipment/assets/{id}/maintenance` 仍要求 ADMIN 与 `Idempotency-Key`（≤128），但幂等由**状态机 + 数据库约束**保证，不引入独立幂等结果表：重复取件/归还第二次返回 400 `INVALID_STATE_TRANSITION`，维修与有效租赁冲突返回 409 `INVENTORY_INSUFFICIENT`，均不产生第二条 `inventory_movement` 或第二次状态变更。
  2. 不承诺“同键重放返回原响应”，改为如实描述为“重放返回稳定业务错误且无重复副作用”。
  3. `ck_equipment_rental_pickup`（`picked_up_at >= lower(rental_period)`）保留为不可绕过的数据库边界；服务端在锁内前置校验，早于租期开始的取件返回 400 而非 500。
- 理由：履约端点是单向状态转换，天然具备“重复执行无副作用”的幂等语义；为实现响应重放而新增响应快照表会引入第二套事实并与 v1 冻结边界不符。如实收敛契约优于承诺未实现能力。
- 限制（须如实报告）：契约此前草拟的“同键重放原结果 / 同键异请求 `IDEMPOTENCY_CONFLICT`”在装备履约端点**未实现**，已改为上述语义；装备下单仍复用既有订单创建幂等（请求指纹 + 同键重放），不受影响。
- 影响：`API_CONTRACT.md` 装备段、履约测试、报告的风险说明。

### D-028：装备订单项、租赁与维修生命周期闭环

- 状态：`APPROVED_IN_RC`，2026-12-01（Asia/Taipei）。
- 批准证据：负责人审阅当前进度与缺陷后明确回复“同意，继续”，授权按已报告的P1装备一致性修复方案实施；不包含合并PR、修改仓库设置或重写历史。
- 最终决定：
  1. 取件要求订单与订单项均为`CONFIRMED`；取件把订单项转`IN_USE`，归还转`FULFILLED`，状态历史、租赁与库存流水同事务写入。
  2. ASSET预订、手工维修和损坏维修先锁同一`equipment_model`行，再锁资产并检查另一张有效区间表；损坏维修覆盖后续有效租赁时整次归还回滚。
  3. 手工维修也写`MAINTENANCE_IN`；新增`POST /admin/equipment/maintenance/{id}/complete`，只允许`OPEN/IN_PROGRESS → COMPLETED`，写`MAINTENANCE_OUT`，无其他有效维修时恢复`AVAILABLE`。
  4. 四个装备管理端点的`Idempotency-Key`统一Bean Validation为1~128字符；不改变D-027“不提供响应快照重放”的边界。
- 兼容性：增加一个管理端点并收紧原有错误行为；不改V1~V10、公共枚举或金额公式。此前未支付取件会被拒绝，属于缺陷修复。
- 消费者核对：DB/API/业务流程/冻结/需求/任务板已同步；ENUMS与ER/数据库设计不变，因为未新增状态、表或关系；前端尚不存在，无类型消费者可同步。

### D-029：订单详情暴露装备子对象（F-08/F-09）

- 状态：`APPROVED_IN_RC`，2026-12-23（Asia/Taipei）。
- 批准证据：用户在 2026-12-23 明确指令「走 contract-change 做 F-03→RPT-01，或 F-06+F-08」，授权在两项中择一实施；负责人选择 F-08（附 F-09），因它可由既有数据库结构与已批准语义直接推导、无统计口径歧义。此为负责人自审批准，**不是**独立第二人 Review。
- 最终决定：`OrderItemResponse` 新增可空 `equipment` 子对象，按 `itemType` 判别，与 `lodging/ski/lift` 互斥。字段为 `modelId/modelCode/modelName/trackingMode`（来自 `equipment_model`）、`rentalPeriod{startAt,endAt}`（`equipment_rental.rental_period` 半开区间）、`rentalStatus`（既有 `RentalStatus`，含 `OVERDUE`）、`quantity`、`depositAmount`（`em.deposit_amount`，按件）、`assetCodes`（仅 `trackingMode='ASSET'` 时给出已分配 `asset_code`，`BULK` 为空数组）、`pickedUpAt/overdueAt/returnedAt`（空表示未发生）。只读投影，不新增端点、不新增枚举、不新增表。
- 理由：F-08 与 F-09 的根因是订单详情缺少装备子对象；装备事实已在 `equipment_rental`/`equipment_rental_asset`/`equipment_model` 中权威存在，暴露投影即可，不需要第二套库存或价格体系。`OVERDUE` 由 D-002 定时任务写入，直接透出即可让用户自行判断逾期。
- 兼容性：**向后兼容的纯增量**——新字段可空，既有字段名与类型不变，前端与既有客户端不受影响。不改 V1~V10 迁移、不改数据库结构、不改公共枚举。
- 实现注意（如实记录）：PostgreSQL `array_agg` 返回 `character varying[]`，MyBatis 无法映射为 `List<String>`，曾导致全部订单详情 500。改为 `string_agg(code, ',' ORDER BY code)` 后在适配层拆分；该失败与修复过程保留在 TE-20261223-05。
- 消费者核对（8 项）：
  1. `DATABASE_CONTRACT.md`：**无需修改**，未改表/列/约束/索引，仅新增只读投影查询。
  2. `API_CONTRACT.md`：已修改 `OrderItemResponse` 定义并新增字段语义段。
  3. `ENUMS.md`：**无需修改**，复用既有 `RentalStatus` 与 `EquipmentTrackingMode`，未新增枚举值。
  4. `design/BUSINESS_FLOWS.md`：**无需修改**，未改事务边界或状态转换；履约动作仍走既有管理端点。
  5. `design/DATABASE_DESIGN.md`：**无需修改**，ER 关系与基数不变（仍是订单项 1:0..1 租赁）。
  6. `CONTRACT_FREEZE.md`：**无需修改**，版本仍为 `v1.0-rc`，本条属候选期增量；未升级正式冻结版。
  7. `REQUIREMENTS.md`：**无需修改**，未新增业务规则，仅使既有「用户可查看订单装备状态」可被观测。
  8. `TEAM_TASK_BOARD.md`：已更新 F-08/F-09 对应问题状态与 FIX 任务。
- 验证：`RentalWebIT` 22/22（原 19 + 新增 3：BULK 投影、ASSET 资产编码、OVERDUE 状态与时间戳）；全量 PostgreSQL **254/254 PASS**（TE-20261223-05）。
- 未纳入本决定的相邻缺口：`F-10`（非住宿报价接口）、`F-13`（`/equipment/models` 参数未入契约）、`F-03`（统计 DTO，见 D-030）。

### D-030：统计 Dashboard 契约口径（PENDING，暂缓实现）

- 状态：`PENDING`，2026-12-23（Asia/Taipei）。**未批准，未实现。**
- 背景：用户指令允许「F-03→RPT-01 或 F-06+F-08」二选一；本轮选择 F-08 后，F-03 与 RPT-01 继续搁置。
- 无法直接实施的原因：`docs/REQUIREMENTS.md` FR-G 只给出方向（「至少显示收入、订单量、住宿入住率、票务/缆车核销和装备利用率」），未定义各指标的计算口径；至少存在两组合理解：
  - 方案A：以「支付成功的 `payment.amount` 之和」为收入，按 `paid_at` 落在统计窗口。
  - 方案B：以「订单 `total_amount`」为收入，按订单状态 ∈ `{CONFIRMED, IN_USE, FULFILLED}` 统计，剔除已退款。
  - 入住率亦有两种口径：按「已确认占用 / 总可售资源」，或按「入住间夜 / 可售间夜」。
- 影响差异：方案A与B在含取消/退款订单时会给出不同数字；口径不同会直接影响报告结论与验收，必须由负责人明确选择后才能冻结 DTO。
- 待决事项：①收入口径（A/B/其他）；②入住率分母与时间粒度（按日/按月）；③核销「预约人数 vs 实际核销人数」是否需要并列展示（`REQUIREMENTS.md` 第 55 行已要求缆车区分两者）；④统计窗口默认值（近 7 天/30 天/自定义）。
- 后续步骤：负责人明确选择后，按 `contract-change` 定义 `GET /admin/statistics/overview` 的 DTO 与错误码，再实现 `v_*` 视图、报表模块与前端 Dashboard。

### D-031 | 住宿管理增量接口 v1.0-rc | PENDING

2026-12-23，F-04/F-05。现有 Owner/Admin 详情与幂等取消可直接接入，D-029 可直接消费。以下新增接口须负责人确认，均位于 /api/v1/admin，仅 ADMIN。
- A：GET /orders 按订单号精确匹配、状态可选过滤，创建时间及 ID 倒序，复用 Page<OrderSummaryResponse>。GET /resources 按营地分页，返回 ID、类型、代码、名称、容量、状态。GET /resources/{id}/calendar 按带偏移起止时间 [startAt,endAt) 查询重叠占用和维修，最多 31 天；返回原区间、来源、状态、关联订单 ID（仅占用），不含联系人。排除 RELEASED 和已结束状态的维修，空白不推断可订。
- B：在 A 上增加 PATCH /resources/{id}/status（ACTIVE、INACTIVE、MAINTENANCE，退休资源只读；未来或当前有效占用阻止停用、维修，冲突 409）；GET/POST /price-rules 和 PUT /price-rules/{id}，沿用数据库契约价格字段、星期和指定日期，发布时拒绝最高优先级冲突，历史订单不改。资源变更与预订共用锁，规则及关联表事务更新。
- 兼容性：仅新增，不改原订单、定价体系、表与枚举。批准后同步 API、OpenAPI、前端类型、流程、门禁及测试。验证 ADMIN/403、分页、相邻区间、取消释放、维修冲突、调价前后快照及并发。替代方案为保留现有按 ID 查询，不扩展接口。
D-031 追加批准（2026-12-23）：负责人在本轮选择「批准 B，含 A 和写操作」，同意使用并按需启动 snowfield_test。状态 ACCEPTED，非独立 Review。

### D-030 追加决定 | 2026-12-24 | ACCEPTED
负责人本轮明确「批准，按此设计统计接口和看板」。全站 ADMIN 只读 GET /api/v1/admin/statistics/overview，默认北京时间近 30 日，支持自选起止日期。按支付日汇总当前 SUCCEEDED（含押金，不重复扣退款），按创建日计订单，确认过夜间夜 / 可售间夜，按场次并列预约与核销，装备实际取件件时 / 可租件时。新建 V11 只读视图，不改原表与枚举，沿用 v1.0-rc。验证权限、边界、空数据、退款与重复计数。缺少历史供给快照，按现有规则估算并在页面披露。

### D-032 | 2026-12-24 | ACCEPTED
负责人回复「确认」，采用已说明的现有接口方案。住宿仍走 /quotes，冬季结算重新查目录，装备含按件押金，预估总额以分精确相加；创建订单服务端重算，变价后重新确认。F-13 补录实际查询参数，不改后端、数据库、枚举或价格模型。替代方案扩展 /quotes 本轮不实施。

### D-034 | 2026-12-25 | ACCEPTED
负责人回复「同意，开始实行，要按照skill和约定来做」。延续 Alpine 住宿流程，用现有 /quotes 展示逐房合计和过夜价格日历。演示副本按优先级 10/20/30/40 应用周末、旺季、节假日、特殊日倍率 1.15/1.25/1.60/1.80，每天只用最高项。日期是示例。沿用 v1.0-rc，DATABASE_CONTRACT、API_CONTRACT、ENUMS、CONTRACT_FREEZE、REQUIREMENTS、BUSINESS_FLOWS、DATABASE_DESIGN 所定结构、接口与算法均不变，TEAM_TASK_BOARD 跟踪分期。套餐与多日折扣另行设计，不以客户端改价。

### D-035 | 2026-12-25 | PROPOSED | PKG-01
[住滑套餐候选设计](../design/STAY_SKI_PACKAGES.md)。2882736 已定混购和一次付款，70b581d 仍限制非空套餐。现有数量表示房间或票数。选项 A 拟增加套餐晚数，支持双人一晚、两晚与课程组合。选项 B 仅做一晚双人住滑，不改表，后续扩展再迁移。推荐 A，可由数据库约束晚数，避免按商品名称猜测。负责人已同意继续工作，具体契约待确认。沿用 v1.0-rc，不升级冻结状态。

### D-035 | 2026-12-25 22:59 +08:00 | ACCEPTED
负责人在 b6cbf27 三套餐设计及推荐第一项后明确回复「同意，继续」。采用 A，批准 V12 晚数、套餐目录、混购报价及统一下单、快照分摊。折扣不含押金，旧接口保留原行为。实施依据为 design/STAY_SKI_PACKAGES.md，版本 v1.0-rc，非独立审查。

### D-036 | 2026-12-26 | PROPOSED | 多日优惠
依据 D-035 后的四档方案及负责人「继续」指示，先验证按连续日期计算优惠及与套餐择优的纯领域逻辑。d684d38 的前端调研曾因契约缺失暂缓多日票。当前 v1.0-rc 尚需确认 A 连住与同款日票、B 仅连住、C 仅同款日票。推荐 A，按同房间或同款票分组，人数变化时仅连续份数享受对应优惠。课程、缆车、装备租金与押金排除。详见后续范围确认，未确认前不改变实付。

### D-036 | 2026-12-26 12:30 +08:00 | ACCEPTED
负责人在 d71ff77 推荐第一项后明确「确认，继续」。采用方案 A，连续过夜与同款滑雪日票按 2/3–4/5–6/7+ 天分别省 5/10/15/20%，按份计算连续日票，套餐内择优，不跨套餐、不叠加。课程、缆车、租金、押金不计多日优惠。同步报价和成交说明，无表变更，维持 v1.0-rc。

### D-037 | 2026-12-26 | PROPOSED
已有 /admin/price-rules 负责日期价。建议仅 ADMIN 分页查询现有比例套餐并更新折扣、有效期和启停，复用 package_offer.updated_at 校验并发修改，保留原有组件和成交快照。固定多日档位只读。若改为动态档位需另审迁移及报价一致性。未冻结接口或授权实施。

### D-037 | 2026-12-26 | ACCEPTED
393e97d 的候选范围经负责人回复「同意，继续」批准。现有运营人员无法维护套餐。沿用 ADMIN、package_offer 和统一报价链路，仅分页、修改已有住滑比例套餐，固定多日档位只读。并发校验、启停及成交快照通过 PostgreSQL HTTP 测试验收。v1.0-rc 兼容增量，无迁移、无新枚举，非正式冻结。

### A38-01 | 2026-12-26 | ACCEPTED · 核销与整单退款互斥
负责人在审计指出已核销可退款后回复「同意，继续」。执行现有仅未履约整单可取消的规则。核销与取消先锁主单，已用票码与已履约明细任一存在都禁止退款，兼容历史仍显示 CONFIRMED 的明细。不回写历史订单，不改 API 形状、错误码、表和枚举，仍为 v1.0-rc。通过 PostgreSQL HTTP 正反例、竞态及套餐占用测试验证。

### A38-02 | 2026-12-26 | PENDING · 履约状态聚合
选项一，部分核销后明细使用中，全部核销后该项已履约，主单从首次使用至全部完成前为使用中，并允许领取混单中剩余已付款装备。此方案需明确 ENUMS 和 D-028 的取件条件。选项二，保持当前状态显示，先完成退款互斥。两者均不得退回已使用票款。

### A38-02 | 2026-12-26 | ACCEPTED · 取代同号 PENDING
负责人选定「首张核销即进入使用中，该项全部核销后显示已履约，整单全部履约后显示已完成。混单仍可领取其余已付款装备」。修正早前 D-028 的整单取件限制。复用主单和明细状态、履约历史、已有顾客和管理员订单接口。v1.0-rc 兼容增量，无新表、迁移、枚举或 DTO。按订单串行验证核销、取还、回滚、历史和并发。

### D-033 | 2026-12-24 | ACCEPTED
负责人明确「批准 D-033，完成核销与装备管理」。F-06 增加仅 ADMIN 分页查询租赁、资产、维修，分别支持完整订单号或资产编码。只读运营字段，不返回联系方式和票码；原核销、取还、报损与维修写接口不变。替代方案手工录入内部 ID 不便核对实物，未采用。无表、迁移、状态变更。验证权限、筛选、分页和履约状态。

### D-038 | 2026-12-27 | ACCEPTED · 住宿履约
负责人确认方案 B，复用 A38-02 聚合和订单管理，按订单项办理住宿及日间进出。省去独立工作台、自动分房、清扫和夜审。兼容 v1.0-rc，无新表或迁移。验证多房、混单、过期、权限、并发与回滚。

### A39-P1 | 2026-12-27 | ACCEPTED · 逾期装备
负责人同意先修复 A39 重复发放与租期结束后首次取件。保留后续预订，实物交付时按型号串行重查，不把原租期无限延长。复用 D-002、D-028、A38-02 状态和错误码。未到店、退款截止和未用票归后续决策。
