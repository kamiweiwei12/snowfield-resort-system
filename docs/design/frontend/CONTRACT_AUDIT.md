# 前端设计 × 数据库 / API 契约核对

状态：`PROPOSED / PROBLEMS RECORDED, CONTRACTS UNCHANGED`（2026-12-01）。

**本次核对没有修改任何公共契约。** 发现的问题全部登记在 §5，并同步到 `docs/audit/ISSUES.md`。冻结契约 `v1.0-rc` 的现有语义与已实现接口保持不变；下文所有“建议”均为待项目负责人批准的候选变更，不是已生效的决定。

核对依据（逐条对照，而非凭记忆）：

| 依据文件 | 用途 |
|---|---|
| `docs/API_CONTRACT.md` | 端点、DTO、错误码、认证与时效 |
| `docs/DATABASE_CONTRACT.md` | 表结构、约束、事务与锁顺序 |
| `docs/ENUMS.md` | 全部枚举与状态转换 |
| `docs/design/BUSINESS_FLOWS.md` | 业务流程与并发语义 |
| `docs/REQUIREMENTS.md` | FR-A~FR-G 与验收场景 |
| `backend/src/main/java/edu/sysu/snowfield/**` | 已实现的 Controller 映射、DTO 记录、`SecurityConfig` 白名单、`ErrorCode` |
| `docs/audit/TEST_EVIDENCE.md` | 已实现接口的真实 HTTP/PostgreSQL 证据 |

## 1. 已实现接口清单（代码核对结果）

通过检索全部 `@RequestMapping/@GetMapping/@PostMapping` 与 `SecurityConfig` 白名单得到：

| # | 方法 | 路径 | 鉴权 | 实现 | 证据 |
|---|---|---|---|---|---|
| 1 | GET | `/api/v1/health` | 公开 | `HealthController` | TE-20261128-04 |
| 2 | POST | `/api/v1/auth/register` | 公开 | `IdentityController` | TE-20261201-05 |
| 3 | POST | `/api/v1/auth/login` | 公开 | `IdentityController` | TE-20261201-05 |
| 4 | GET | `/api/v1/users/me` | 认证 | `IdentityController` | TE-20261201-05 |
| 5 | GET | `/api/v1/campgrounds` | 公开 | `CatalogController` | TE-20261201-07 |
| 6 | GET | `/api/v1/resource-types` | 公开 | `CatalogController` | TE-20261201-07 |
| 7 | GET | `/api/v1/resources/{resourceUnitId}` | 公开 | `CatalogController` | TE-20261201-07 |
| 8 | GET | `/api/v1/availability/resources` | 公开 | `DiscoveryController` | TE-20261201-07 |
| 9 | POST | `/api/v1/quotes` | 公开 | `DiscoveryController` | TE-20261201-07 |
| 10 | POST | `/api/v1/orders` | 认证 | `OrderController` | TE-20261201-06 |
| 11 | GET | `/api/v1/orders/me` | 认证 | `OrderController` | TE-20261201-06 |
| 12 | GET | `/api/v1/orders/{orderId}` | Owner/Admin | `OrderController` | TE-20261201-06 |
| 13 | POST | `/api/v1/orders/{orderId}/cancel` | Owner/Admin | `OrderController` | TE-20261201-06 |
| 14 | POST | `/api/v1/orders/{orderId}/payments/simulate` | Owner | `PaymentController` | TE-20261201-06 |
| 15 | GET | `/api/v1/ski/products` | 公开 | `WinterCatalogController` | TE-20261201-09 |
| 16 | GET | `/api/v1/ski/sessions` | 公开 | `WinterCatalogController` | TE-20261201-09 |
| 17 | GET | `/api/v1/lifts/slots` | 公开 | `WinterCatalogController` | TE-20261201-09 |
| 18 | GET | `/api/v1/equipment/models` | 公开 | `RentalController` | TE-20261201-13 |
| 19 | POST | `/api/v1/verifications` | ADMIN | `VerificationController` | TE-20261201-11 |
| 20 | POST | `/api/v1/admin/equipment/rentals/{id}/pickup` | ADMIN | `RentalController` | TE-20261201-13/14 |
| 21 | POST | `/api/v1/admin/equipment/rentals/{id}/return` | ADMIN | `RentalController` | TE-20261201-13/14 |
| 22 | POST | `/api/v1/admin/equipment/assets/{id}/maintenance` | ADMIN | `RentalController` | TE-20261201-13/14 |
| 23 | POST | `/api/v1/admin/equipment/maintenance/{id}/complete` | ADMIN | `RentalController` | TE-20261201-13/14 |

共 **23 个端点**。`SecurityConfig` 的兜底规则为 `anyRequest().authenticated()`，因此契约中列出但**未实现**的路径（`/admin/resources` 等）当前返回 401/404，而不是可用的 CRUD。

## 2. 逐项核对

### 2.1 用户身份与权限

| 检查点 | 契约 | 前端设计 | 结论 |
|---|---|---|---|
| 公开可访问 | `GET campgrounds/resource-types/resources/*/availability/ski/*/lifts/*/equipment/models` + `POST quotes` | 游客浏览/搜索/报价无需登录 | ✅ 一致 |
| 需登录 | `/users/me`、`/orders/**` | 提交订单、支付、我的订单、取消前登录 | ✅ 一致 |
| 需 ADMIN | `/admin/**`、`POST /verifications` | `/admin/*` 路由守卫 + 403 页 | ✅ 一致（守卫是体验层，后端才是权限边界） |
| 角色来源 | `UserResponse.roles: ("CUSTOMER"\|"ADMIN")[]` | 守卫检查 `roles.includes('ADMIN')` | ✅ 一致 |
| 认证失败不泄漏账号存在 | `INVALID_CREDENTIALS` 统一 | 登录/注册页统一“邮箱或密码错误” | ✅ 一致 |
| 令牌寿命 | 30 分钟、无 refresh | `expiresAt` 本地过期 → 登出 + `returnTo` | ✅ 一致；无刷新接口，前端不得自行续期 |
| 密码规则 | 8~64 Unicode 字符且 UTF-8 ≤ 72 字节 | 前端双校验（字符数 + `TextEncoder` 字节数） | ✅ 一致 |
| **无修改资料接口** | 契约只有 `GET /users/me` | `/me/profile` 只读，不做编辑表单 | ✅ 一致（主动收敛页面能力） |

### 2.2 资源分类

| 检查点 | 契约 | 前端设计 | 结论 |
|---|---|---|---|
| 住宿资源类型 | `ResourceKind = GRASS_SITE / PLATFORM_SITE / RV_SITE / HOMESTAY_ROOM / CABIN` | `ResourceFilter` 直接映射 5 项，文案与枚举一一对应 | ✅ 一致 |
| 住宿模式 | `StayMode = OVERNIGHT / DAY_PASS` | 搜索框提供两段切换 | ✅ 一致 |
| 资源状态 | `ResourceStatus = ACTIVE / MAINTENANCE / INACTIVE / RETIRED` | C 端不展示状态，只展示“可预订/未开放”结果 | ✅ 一致（不向游客暴露内部状态） |
| 冬季分类 | `SkiProductKind = SKI_TICKET / SKI_LESSON` | `/ski` 只分两组 | ✅ 一致 |
| 装备追踪 | `EquipmentTrackingMode = BULK / ASSET` | 卡片只展示可用数量，不展示具体资产号 | ✅ 与 D-025（服务端分配）一致 |
| 图片 | **契约与数据库均无图片字段** | 详情/卡片使用按 `kind` 自绘的分类插画 + `alt` 说明“示意图” | ⚠️ 设计取舍，登记为 F-07（见 §5） |

### 2.3 日期与库存

| 检查点 | 契约 | 前端设计 | 结论 |
|---|---|---|---|
| 业务时区 | `Asia/Shanghai` | 日期选择器输出 `+08:00` ISO；展示统一为此时区 | ✅ 一致 |
| 区间语义 | 半开 `[start,end)` | UI 文案写“入住 12-20 → 退房 12-22 共 2 晚” | ✅ 一致，避免用户误以为含 22 日 |
| URL 编码 | `+` 必须编码为 `%2B`，或使用 `Z` | `apiClient` 统一用 URL 参数序列化器；`DateRangePicker` 输出 `toISOString()` | ✅ 已按契约注意点处理 |
| `DAY_PASS` | 必须同一营地业务日内 | `DateRangePicker` 在同日模式下锁定结束日期 | ⚠️ 契约未定义 `DAY_PASS` 的开放窗口具体时刻，前端不猜测，只限制同日 |
| 可用性为快照 | 查询不能代替下单行锁 | 卡片展示“仅剩 N”并加注“以下单结果为准”；不预占 | ✅ 一致 |
| 容量字段 | `remainingCapacity` / `capacity` | `AvailabilityIndicator` 用比值渲染 | ✅ 一致 |
| 无“实时占用日历”接口 | 无 `/availability/calendar` | 管理端 B-06 标记 `BLOCKED_BY_CONTRACT` | ✅ 不伪造 |

### 2.4 动态价格

| 检查点 | 契约 | 前端设计 | 结论 |
|---|---|---|---|
| 价格权威 | `base_price` + 规则，服务端计算 | 前端**不做**金额计算，只展示后端返回 | ✅ 一致 |
| `expectedTotal` | 只用于发现价格变化，返回 409 `PRICE_CHANGED` | 购物车显示报价总额；提交携带 `expectedTotal` | ✅ 一致 |
| 逐日解释 | `QuoteItemResponse.dailyPrices[{serviceDate,amount,ruleId?,explanation}]` | `PriceBreakdown` 面板逐日展示 + 规则说明 | ✅ 一致（契约有数据，设计必须用起来） |
| 规则冲突 | `PRICE_RULE_CONFLICT` | `ErrorAlert` 单独文案“该日期价格规则配置冲突，请联系运营” | ✅ 一致（`ErrorCode` 定为 409，与契约 §4 表格一致） |
| 规则优先级 | 最高优先级并列即冲突，**禁止静默 tie-break** | 前端不提供“自动选最高价”等隐式逻辑 | ✅ 一致 |
| 金额格式 | 字符串十进制 | `PriceDisplay` 解析为展示字符串，`tabular-nums` 右对齐 | ✅ 一致 |
| 押金 | D-024 计入应付，归还时不单独退 | 装备卡片与订单汇总明确标注 | ✅ 一致 |

### 2.5 订单

| 检查点 | 契约 | 前端设计 | 结论 |
|---|---|---|---|
| 混合购物车 | 四类可单独或混合，必须同营地，至少一类非空 | `CartDrawer` 校验“至少一项”并提示营地一致 | ✅ 一致 |
| 住宿行 | **无 `quantity`**，每行一个资源 | 购物车住宿行只有“日期 + 人数”，数量固定 1，用“再选一间”表达多间 | ✅ 一致（易错点，已在组件注释中固化） |
| 联系人 | `contact{name,phone}` 必填，备注 ≤500 | 表单校验长度与契约一致 | ✅ 一致 |
| 创建返回 | 201 新建 / 200 重放 | 两者都跳转支付页 | ✅ 一致 |
| 分页 | `GET /orders/me` `page/size`，`size` 1~100 | `DataTable` 转换 `page=0 ↔ current=1` | ✅ 一致 |
| 列表 DTO | `OrderSummaryResponse` 无 `items` | 列表不展示订单项摘要，只在详情页展示 | ✅ 一致 |
| 详情 404 | 非所有者返回 404 | 前端展示“订单不存在或无权查看” | ✅ 一致 |
| 详情缺核销码 | `OrderResponse` **没有** `verificationCodes` | 明文码只在支付成功响应中出现，`sessionStore` 保存；刷新后走“仅一次”提示 | ⚠️ 契约决定的硬约束，登记为 F-02 |
| 订单项结构 | `OrderItemResponse` 含 `lodging/ski/lift`，**无 `equipment`** | 前端对装备项不渲染装备专属字段，只显示 `itemName/quantity/subtotal` | ⚠️ 登记为 F-08 |
| 订单项 FK | `order_item.item_type` 无 `EQUIPMENT_RENTAL` 专属响应 | 同上 | ⚠️ F-08 |

### 2.6 订单状态与订单项状态

| 检查点 | 契约 | 前端设计 | 结论 |
|---|---|---|---|
| 订单状态 | 6 值，转换见 `ENUMS` | `OrderStatusTag` 完整映射 6 值 | ✅ 一致 |
| 订单项状态 | 6 值（含 `FULFILLED`） | `OrderStatusTag.Item` 完整映射 | ✅ 一致 |
| 不可取消条件 | 仅当全部订单项尚未履约 | `CancelOrderModal` 依据 `items[].status` 判定，`IN_USE/FULFILLED` 时禁用并说明 | ✅ 一致 |
| 退款是支付状态 | 无 `REFUNDED` 订单状态 | 前端不显示“已退款订单”，只显示 `PaymentStatus.REFUNDED` | ✅ 一致 |
| `CANCELLED.refunded` | `CancelOrderResponse.refunded` | 取消成功 toast 区分“已退款/未扣款” | ✅ 一致 |
| 状态修改入口 | 前端不得直接提交目标状态 | 前端无任何“改状态”下拉 | ✅ 一致 |

### 2.7 模拟支付

| 检查点 | 契约 | 前端设计 | 结论 |
|---|---|---|---|
| 请求 | `{desiredOutcome: SUCCESS\|FAILURE}` | 两个明确按钮语义，失败场景标注“模拟失败（演示用）” | ✅ 一致 |
| 响应码 | 代码核对：`simulate` **无 `@ResponseStatus`，恒返回 200**，幂等重放亦为 200 | 前端以 `data.status`（`SUCCEEDED`/`FAILED`）判断结果，**不把 HTTP 200 当作支付成功** | ✅ 一致，易错点已固化 |
| 标识 | 必须清晰标识不真实扣款 | 页面顶部警示条 + 按钮文案 | ✅ `AGENTS.md §10` 强制要求 |
| 幂等 | `(order_id, idempotency_key)`；成功后再用新键返回既有成功结果 | `IdempotencyActionButton` 管理生命周期 | ✅ 一致 |
| 失败重试 | 新键可重试 | 失败后自动换新键 | ✅ 一致 |
| 过期 | `ORDER_EXPIRED` 422，过期不可支付 | `CountdownTimer` 到点禁用按钮 | ✅ 一致 |
| 核销码 | 首次成功返回 `verificationCodes[]`，重放为空数组 | 重放（200）时提示“本次无可显示的核销码”，引导到订单详情 | ✅ 一致 |

### 2.8 核销

| 检查点 | 契约 | 前端设计 | 结论 |
|---|---|---|---|
| 请求 | `{tokenCode, liftSlotId?}` | 文本框 + 可选时段选择器 | ✅ 一致 |
| 响应 | `VerificationResponse` | `VerifyResultCard` 显示全部字段 | ✅ 一致 |
| 幂等 | 管理员+键；同键同请求重放原结果 | 网络重试复用键；新码生成新键 | ✅ 一致 |
| 错误码 | `ALREADY_VERIFIED`/`VERIFICATION_CODE_EXPIRED`/`..._VOID`/`..._SLOT_MISMATCH`/`..._NOT_FOUND` | 逐一映射文案 | ✅ 一致 |
| 核销码图形 | P0 用文本码，二维码是 P1 | 输入框支持扫码枪（等同键盘输入） | ✅ 一致 |
| 用户侧查看 | 无“重新获取核销码”接口 | 明示“仅显示一次”，提供打印/截图引导 | ✅ 一致 |

### 2.9 统计

| 检查点 | 契约 | 前端设计 | 结论 |
|---|---|---|---|
| 端点 | 仅 `GET /admin/statistics/overview` | B-02/B-13 使用该端点 | ⚠️ **DTO 未定义**，F-03 |
| 指标 | `FR-G`：收入、订单量、入住率、票务/缆车核销、装备利用率 | `StatTile` + `DashboardCard` 预留 6 个位置 | ⚠️ 字段与口径未定，F-03 |
| 视图 | `v_daily_revenue` 等为**候选** | 前端不做假设，等待后端确定口径 | ✅ 一致（不虚构） |
| 口径说明 | `FR-G` 要求页面标注口径 | `DashboardCard` 强制“口径脚注”插槽 | ✅ 一致 |

### 2.10 数据库约束对前端设计的影响

| 数据库事实 | 前端必须遵守的设计约束 |
|---|---|
| `lodging_reservation` 部分排斥约束（`HELD/CONFIRMED/IN_USE`） | 冲突只能在下单时发现 → 设计必须有清晰的“整单失败”反馈路径，不能假装“先占座” |
| `ski_session.reserved_quantity` 行锁 | 展示剩余量必须注明“快照” |
| `inventory_movement` 不可变、无更新接口 | 管理端不提供“修改流水”，只提供追加型动作（取件/归还/维修） |
| `equipment_asset` 无 `updated_at` | 管理端资产页不显示“最后更新时间”列，改显示流水 |
| `verification_token` 只存 SHA-256 | 没有任何“查询明文码”的可能，前端不能设计查询功能 |
| `customer_order.create_idempotency_key` UQ(user,key) | 同一购物车提交只能有一个幂等键，改价后必须换键 |
| `payment` 至多一条 `SUCCEEDED` | 支付成功后不得再展示“再次支付”入口 |
| `contact_name/phone` 为快照 | 订单详情显示下单时联系人，而不是当前用户资料 |

## 3. 前端与契约一致的设计决定（记录以免后人误改）

1. **历史限制，D-035 已解除，见 API_CONTRACT 末节**：`packageSelections` 当前必须为空，页面出现套餐选择会让用户提交必然 422 的请求。
2. **不做身份拆分人数**：`guestCount` 是单整数。
3. **不做年龄组票种**：无对应字段。
4. **不做图片上传/相册**：`resource_unit` 无图片列，也没有上传端点。
5. **不做“房间数量”**：住宿用数组元素表达。
6. **不做批量操作**：无批量接口。
7. **不做订单部分取消/部分退款**：v1 仅整单。
8. **不做真实支付表单**：只做模拟。
9. **不做刷新令牌**：无 refresh 端点。
10. **不做消息中心/通知**：无通知端点。

## 4. 契约核对结论

- 已实现接口与前端 P0 主流程**可以完整闭环**：浏览 → 搜索 → 报价 → 下单 → 支付 → 核销码 → 我的订单 → 管理员核销/取消。
- **管理端 CRUD、统计和装备查询**在契约层面只有路径没有 DTO，或完全没有查询接口，前端无法在不猜测的前提下实现。这些页面在本文档中被明确标记为 `BLOCKED_BY_CONTRACT`，**不会**用假数据填充。
- 不存在与契约**冲突**的前端设计；存在的都是契约**缺口**。

## 5. 登记的问题（不自行修改契约）

| ID | 严重度 | 问题 | 影响的前端页面 | 建议（待批准） |
|---|---|---|---|---|
| **F-01** | MEDIUM | `GET /orders/me` 无状态/关键字筛选参数；契约 §4 的 `QueryRequest` 没有定义订单过滤 DTO | C-09 | 前端先做客户端筛选（当前页内）；后续契约增加 `status`、`orderNo` 可选参数 |
| **F-02** | HIGH | `OrderResponse` **不含核销码**，明文只在支付成功响应中出现一次；用户刷新或换设备后无法再看到自己的核销码 | C-08、C-10 | 这不是前端能绕过的。需评估是否在契约层面增加“用户可查看订单项核销令牌状态（不含明文）”，或接受“仅显示一次”并强化现场核验流程。**本阶段不改契约** |
| **F-03** | HIGH | `GET /admin/statistics/overview` 只有路径，**没有 DTO**；`FR-G` 的五类指标无字段定义；`v_*` 视图仍为候选 | B-02、B-13 | 需先确定指标口径与字段，再实现前端图表；否则任何图表都是编造 |
| **F-04** | HIGH | `/admin/resources`、`/admin/resource-open-rules`、`/admin/price-rules`、`/admin/orders`、`/admin/ski-sessions`、`/admin/lift-slots` 只有路径，**方法、请求体、响应 DTO、分页参数全部未定义** | B-03、B-05、B-07、B-08、B-09 | 在前端实现这些页面前，必须先完成 DTO 契约变更（`contract-change` 流程） |
| **F-05** | MEDIUM | 不存在“按资源查询占用/维修区间”的接口，管理端无法做房态日历 | B-06 | 可复用 `GET /availability/resources` 反向推导“不可用”，但无法区分 HELD/CONFIRMED/维修。建议新增管理端占用查询端点 |
| **F-06** | HIGH | 装备管理只有**写动作**（取件/归还/维修/完成维修），**没有租赁列表、资产列表接口**；前端无法获得 `rentalId`、`assetId` | B-10、B-11 | 需新增 `GET /admin/equipment/rentals`、`GET /admin/equipment/assets` 等查询端点 |
| **F-07** | LOW | `resource_unit`、`ski_product`、`equipment_model` 均无图片字段，C 端无法展示真实图片 | C-01~C-06 | 本期用自绘分类插画 + “示意图”标注；不做假照片 |
| **F-08** | MEDIUM | `OrderItemResponse` 只有 `lodging/ski/lift` 三个子对象，**没有 `equipment`**；装备订单项在详情中只有通用字段 | C-10、B-04 | 建议契约补充装备子对象（型号、租期、数量、状态），否则用户看不到装备租期与状态 |
| **F-09** | LOW | `equipment_rental.status` 可能是 `OVERDUE`，但用户订单详情无装备子对象，看不到逾期提示 | C-10 | 依赖 F-08 一并解决 |
| **F-10** | MEDIUM | `POST /orders` 的 `expectedTotal` 为必填字符串，但若用户尚未报价（例如只加购了滑雪票，前端无法获得票务报价接口），前端需要自行求和才能提交 | C-07 | 目前 `POST /quotes` 只接受住宿数组（其他非空返回 422），滑雪/缆车/装备**没有报价接口**。前端只能用“单项已知价格 × 数量”求和，属于**客户端估值**，与服务端重算可能不一致，进而触发 `PRICE_CHANGED`。建议增加覆盖四类的报价能力或明确“expectedTotal 可为空” |
| **F-11** | LOW | `GET /price-calendar` 在契约中有定义但**未实现**，B-07 的预览功能不可用 | B-07 | 随 F-04 一并处理 |
| **F-12** | LOW | `GET /packages` 契约定义但未实现 | 无（页面暂不做套餐） | 随 PKG-01 处理 |
| **F-13** | MEDIUM | `GET /equipment/models` 已实现且 Controller 要求 `campgroundId/from/to`，但 `API_CONTRACT.md` 只列端点与响应 DTO，没有请求参数、时间窗口校验和“数组非分页”语义 | C-06 | 后续走 `contract-change` 把已实现行为同步为公共请求契约；前端开工前不得自行改名为 `startAt/endAt` |

严重度口径与 `docs/audit/ISSUES.md` 一致：`P0` 安全/数据损坏、`P1` 核心正确性/阻塞、`P2` 功能/质量、`P3` 优化。上表使用 `HIGH/MEDIUM/LOW` 表示对**前端可交付性**的阻塞程度，映射关系：HIGH→P1、MEDIUM→P2、LOW→P3。

## 6. 明确未核对的项

- **前端与后端的真实联调**：`NOT RUN`，前端工程尚不存在。
- **CORS 实际行为**：`SecurityConfig` 与 `ContractCorsProcessor` 已实现，但前端 origin 未配置，联调时需先确认 `SNOWFIELD_ALLOWED_ORIGIN`。
- **OpenAPI 生成类型**：`SNOWFIELD_OPENAPI_ENABLED` 默认关闭，未生成，故 TS 类型目前只能人工对照。
