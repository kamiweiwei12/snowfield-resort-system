# REST API 公共契约

状态：`CANDIDATE v1.0-rc / OWNER-AUTHORIZED FOR IMPLEMENTATION`。D-009/D-010已关闭Auth/User/Order/Cancel DTO缺口，D-012固定P0-A公共查询响应；P0-B消费者尚未全部实现验证，因此保留rc状态。基础路径`/api/v1`，媒体类型`application/json`。

## 1. 通用格式

成功：

```json
{
  "success": true,
  "data": {},
  "traceId": "01J...",
  "timestamp": "2026-11-25T10:00:00+08:00"
}
```

失败：

```json
{
  "success": false,
  "error": {
    "code": "BOOKING_CONFLICT",
    "message": "所选资源已被预订",
    "fieldErrors": [{"field": "startAt", "message": "必须早于结束时间"}],
    "details": {}
  },
  "traceId": "01J...",
  "timestamp": "2026-11-25T10:00:00+08:00"
}
```

- ID 为字符串；金额为两位十进制字符串；日期 `YYYY-MM-DD`；时刻为带时区 ISO-8601。
- 分页 `page` 从0开始，`size` 默认20且最大100。
- 认证：`Authorization: Bearer <accessToken>`。
- 创建订单、创建支付、取消、核销必须支持 `Idempotency-Key` 请求头。

## 2. 核心 DTO

```text
RegisterRequest
  email:string, password:string, displayName:string, phone?:string

LoginRequest
  email:string, password:string

UserResponse
  id:string, email:string, displayName:string, phone?:string,
  roles:("CUSTOMER"|"ADMIN")[], createdAt:datetime

AuthResponse
  accessToken:string, tokenType:"Bearer", expiresAt:datetime, user:UserResponse

ResourceAvailabilityQuery
  campgroundId:string, stayMode:enum, startAt:datetime, endAt:datetime,
  guestCount:int, resourceKind?:enum, page:int, size:int

QuoteRequest
  lodgingSelections:LodgingSelection[], packageSelections:PackageSelection[],
  skiSelections:SkiSelection[], liftSelections:LiftSelection[],
  equipmentSelections:EquipmentSelection[]

CampgroundResponse
  id:string, code:string, name:string, timezone:"Asia/Shanghai", currency:"CNY"

ResourceTypeResponse
  id:string, campgroundId:string, code:string, name:string, kind:ResourceKind,
  baseCapacity:int, basePrice:string, stayModes:StayMode[]

ResourceResponse
  id:string, resourceTypeId:string, campgroundId:string, code:string, name:string,
  resourceTypeName:string, kind:ResourceKind, capacity:int, basePrice:string,
  currency:"CNY", stayModes:StayMode[]

QuoteResponse
  currency:"CNY", totalAmount:string, items:QuoteItemResponse[], packages:PackageQuote[], winterItems:WinterQuote[]

QuoteItemResponse
  resourceUnitId:string, resourceName:string, stayMode:StayMode,
  startAt:datetime, endAt:datetime, guestCount:int,
  unitPrice:string, subtotal:string,
  dailyPrices:{serviceDate,amount,ruleId?,explanation}[], packageIndex?:int, multiDayDiscount:string

CreateOrderRequest
  expectedTotal:string, contact:{name,phone}, remark?:string,
  lodgingSelections:LodgingSelection[], packageSelections:PackageSelection[],
  skiSelections:SkiSelection[], liftSelections:LiftSelection[],
  equipmentSelections:EquipmentSelection[]

OrderResponse
  id:string, orderNo:string, status:enum, currency:"CNY",
  totalAmount:string, expiresAt?:datetime, contact:{name,phone}, remark?:string,
  packages:OrderPackageResponse[], items:OrderItemResponse[],
  createdAt:datetime, updatedAt:datetime

OrderSummaryResponse
  id:string, orderNo:string, status:enum, currency:"CNY",
  totalAmount:string, expiresAt?:datetime, createdAt:datetime, updatedAt:datetime

OrderItemResponse
  id:string, orderPackageId?:string, itemType:OrderItemType, itemName:string, status:OrderItemStatus,
  quantity:int, unitPrice:string, subtotal:string, priceExplanation?:object,
  lodging?:{resourceUnitId,stayMode,startAt,endAt,guestCount,occupancyStatus},
  ski?:{skiSessionId,startAt,endAt}, lift?:{liftSlotId,startAt,endAt},
  equipment?:{modelId,modelCode,modelName,trackingMode,rentalPeriod:{startAt,endAt},
    rentalStatus:RentalStatus,quantity:int,depositAmount:string,
    assetCodes:string[],pickedUpAt?:datetime,overdueAt?:datetime,returnedAt?:datetime}

CancelOrderResponse
  id:string, status:"CANCELLED", refunded:boolean, replayed:boolean

LodgingSelection
  resourceUnitId:string, stayMode:StayMode, startAt:datetime, endAt:datetime,
  guestCount:int

SkiSelection
  skiSessionId:string, quantity:int

LiftSelection
  liftSlotId:string, quantity:int

SkiProductResponse
  id:string, campgroundId:string, code:string, name:string,
  productKind:SkiProductKind, basePrice:string, currency:"CNY"

SkiSessionResponse
  id:string, productId:string, productCode:string, productName:string,
  productKind:SkiProductKind, startAt:datetime, endAt:datetime,
  capacity:int, remainingCapacity:int, basePrice:string, currency:"CNY"

LiftSlotResponse
  id:string, liftId:string, liftCode:string, liftName:string,
  startAt:datetime, endAt:datetime, capacity:int, remainingCapacity:int,
  basePrice:string, currency:"CNY"

EquipmentSelection
  equipmentModelId:string, startAt:datetime, endAt:datetime, quantity:int

PackageSelection
  packageOfferId:string, components:PackageComponentSelection[]

PackageComponentSelection
  packageComponentId:string, itemType:OrderItemType, quantity:int,
  resourceUnitId?:string, stayMode?:StayMode, startAt?:datetime, endAt?:datetime,
  guestCount?:int, skiSessionId?:string, liftSlotId?:string,
  equipmentModelId?:string
```

`LodgingSelection` 每项指定一个不同的具体 `resourceUnitId`、住宿模式、起止时刻和人数，因此一次订单可预订多间房。`PackageComponentSelection` 是按 `itemType` 判别的结构，只允许对应目标字段非空；通用模型允许组件拆行，D-035 首批限定每个组件一行，由同一场次或型号满足目录数量。`LodgingSelection` **不提供 `quantity` 字段**，每一行固定生成一个数量为1的订单项，房间数量由数组元素个数表达；装备的具体ASSET由服务端分配，客户端只选择型号。套餐和单选数组可同时非空，独立数组只表达套餐之外的单选项。一个订单内全部项目必须属于同一营地。

`OrderItemResponse` 的子对象按 `itemType` 判别，与主字段互斥：住宿项只有 `lodging`，滑雪项只有 `ski`，缆车项只有 `lift`，装备项只有 `equipment`，其余为 `null`。`equipment` 子对象（D-029）直接投影 `equipment_rental` 及其所属 `equipment_model`，不引入新枚举、新表或第二套库存事实：`modelId/modelCode/modelName/trackingMode` 来自型号，`rentalPeriod` 为半开区间 `[startAt,endAt)` 的 `timestamptz`，`rentalStatus` 为 `equipment_rental.status` 的 `RentalStatus` 值（含 `OVERDUE`，由 D-002 定时任务写入），`quantity` 为该租赁行数量，`depositAmount` 为按件押金（`numeric(12,2)` 映射为字符串），`assetCodes` 仅在 `trackingMode='ASSET'` 时按 `asset_code` 升序给出已分配资产，`BULK` 时为空数组；`pickedUpAt/overdueAt/returnedAt` 为空表示尚未发生。该子对象只读，履约动作仍走既有 `/admin/equipment/rentals/{id}/*` 端点。

系统不使用 `quoteToken`。创建订单必须重算全部价格和库存，`expectedTotal` 只用于发现用户看到的报价是否变化，不能覆盖服务端金额。若不同，返回409 `PRICE_CHANGED`，`error.details`包含新的报价，且不创建订单。

混合购物车在单个事务内原子创建：任何住宿冲突、容量不足或装备不足都会使整单失败。

## 3. 端点初稿

### 认证与用户

| Method | Path | Auth | 说明 |
|---|---|---|---|
| POST | `/auth/register` | Public | 注册 |
| POST | `/auth/login` | Public | 登录 |
| GET | `/users/me` | Customer/Admin | 当前用户 |

注册成功返回 `201 + AuthResponse`，登录成功返回 `200 + AuthResponse`，两者都直接签发30分钟访问令牌；`GET /users/me` 返回 `UserResponse`。邮箱在格式校验和唯一性判断前去除首尾空格并转小写。密码须为8至64个Unicode字符，且UTF-8编码不得超过72字节；只保存BCrypt强哈希。重复邮箱返回409 `EMAIL_ALREADY_REGISTERED`；错误密码、未知邮箱和停用账号统一返回401 `INVALID_CREDENTIALS`，不得通过响应区分账号是否存在。

### 公共目录、可用性与报价

| Method | Path | Auth | 说明 |
|---|---|---|---|
| GET | `/campgrounds` | Public | 营地列表 |
| GET | `/resource-types` | Public | 资源类型 |
| GET | `/resources/{id}` | Public | 资源详情 |
| GET | `/availability/resources` | Public | 真实空闲资源分页查询 |
| POST | `/quotes` | Public/Customer | 生成可解释报价 |
| GET | `/packages` | Public | 可购买套餐及组件要求 |
| GET | `/price-calendar` | Public | 给定类型与月份的每日起价 |

可用性、报价和创建订单共享 `D-008` 开放规则：无匹配规则、明确关闭或最高优先级并列的资源均不可售。`OVERNIGHT` 校验到店业务日的入住时刻；`DAY_PASS` 要求同一业务日的完整区间位于开放窗口。可用性结果只是查询快照，创建订单仍在事务内重算价格并依赖数据库占用约束作为最终并发裁决。

`D-012`固定当前公共查询响应：`GET /campgrounds`返回启用营地数组；`GET /resource-types`要求正整数`campgroundId`；资源详情只暴露启用的营地/类型/单元。可用性按`ResourceAvailabilityQuery`返回统一`PageResponse<ResourceResponse>`，同时过滤停用资源、不支持模式、容量不足、D-008关闭/冲突、有效维修和`HELD/CONFIRMED/IN_USE`重叠占用。`POST /quotes`返回逐资源、逐服务日的金额与规则解释；当前只启用住宿数组，其他非空选择返回422 `PACKAGE_NOT_AVAILABLE`。URL查询参数中的时区正号须按标准编码为`%2B`，也可使用等价`Z`时刻。

### 订单与支付

| Method | Path | Auth | 说明 |
|---|---|---|---|
| POST | `/orders` | Customer | 事务化创建订单和占用 |
| GET | `/orders/me` | Customer | 我的订单 |
| GET | `/orders/{id}` | Owner/Admin | 订单详情 |
| POST | `/orders/{id}/payments/simulate` | Owner | 模拟成功/失败 |
| POST | `/orders/{id}/cancel` | Owner/Admin | 幂等取消和释放 |

v1只支持整单模拟支付和整单取消；没有订单项部分支付、部分取消或部分退款接口。一张订单只产生一次应付总额，但订单项分别记录履约状态。只有全部订单项尚未开始履约时允许顾客取消。

创建订单时，`contact.phone` 须含 7 至 15 位数字，可用 `+` 开头，相邻数字之间可加一个半角空格或短横线。结算页提交前去除首尾空白。格式错误返回 HTTP 400 和 `VALIDATION_FAILED`，不创建订单、不占用库存。此规则仅检查格式，不验证号码归属，不更改注册资料和历史订单。

`POST /orders` 新建成功返回201，创建幂等重放返回200；响应均为完整`OrderResponse`。`GET /orders/me`使用统一`page=0&size=20`分页并返回`OrderSummaryResponse`；`size`范围1~100。详情和取消对非所有者统一返回404，避免泄漏订单存在性；ADMIN可查看和取消任意订单。取消响应为`CancelOrderResponse`。创建与取消的`Idempotency-Key`最多128个Unicode字符。

D-035 启用五个选择数组，至少一类非空。同营地的套餐与单选可一起提交，套餐实例及响应约束见本文 D-035。

D-023/D-024 固定装备计价：按次 `rental_price × quantity`，押金 `deposit_amount` 计入应付总额，装备项 `unit_price = rental_price + deposit_amount`、`subtotal = unit_price × quantity`，`price_explanation` 分解租金与押金。v1 押金随整单收取与整单退款，归还时不单独退还。D-025 固定 ASSET 具体资产由服务端按下单时可用性分配，客户端只提交型号。BULK 按型号锁定库存、ASSET 按资产排斥；库存或资产不足返回409 `INVENTORY_INSUFFICIENT`。

滑雪票/课程价格取下单时`ski_product.base_price`，缆车价格取`lift_slot.base_price`；`expectedTotal`与服务端重算不一致返回409 `PRICE_CHANGED`。创建事务按滑雪场次ID、缆车时段ID升序锁行并检查OPEN和剩余容量，容量不足返回409 `CAPACITY_EXCEEDED`；取消或待支付过期会在同一订单事务内精确释放容量，幂等重放不重复释放。

模拟支付请求与响应：

```text
SimulatePaymentRequest
  desiredOutcome:"SUCCESS"|"FAILURE"

PaymentResponse
  id:string, paymentNo:string, orderId:string, status:PaymentStatus,
  amount:string, method:"SIMULATED", paidAt?:datetime,
  verificationCodes:VerificationCodeResponse[]

VerificationCodeResponse
  tokenId:string, orderItemId:string, tokenCode:string,
  validFrom:datetime, validUntil:datetime
```

订单和支付的 `Idempotency-Key` 均由调用方生成，但作用域独立：创建订单按“已认证用户+键”，模拟支付按“订单+键”。同键同规范化请求返回原结果；同键不同请求返回409 `IDEMPOTENCY_CONFLICT`。支付失败后可使用新键重试；一旦成功，后续新键请求返回既有成功支付，不新建记录。

### 滑雪、课程和缆车

| Method | Path | Auth | 说明 |
|---|---|---|---|
| GET | `/ski/products` | Public | 票种/课程产品 |
| GET | `/ski/sessions` | Public | 可用课程/票务场次 |
| GET | `/lifts/slots` | Public | 缆车时段及剩余容量 |
| POST | `/verifications` | Admin | 核销票/预约码 |

公共查询参数：`/ski/products`要求`campgroundId`，可选`productKind`；`/ski/sessions`和`/lifts/slots`要求`campgroundId/from/to`并使用统一`page/size`分页，场次查询另可选`productKind`。`from/to`为带偏移量时刻且`to>from`。只返回营地/商品/缆车启用、场次/时段为`OPEN`且`remainingCapacity>0`的数据；时间窗口按`startAt >= from AND startAt < to`筛选。查询结果是快照，不能替代下单事务的容量行锁。

核销契约：

```text
VerificationRequest
  tokenCode:string, liftSlotId?:string

VerificationResponse
  verificationEventId:string, tokenId:string, orderItemId:string,
  status:"USED", result:"ACCEPTED", verifiedAt:datetime,
  liftSlotId?:string, operatorId:string
```

D-016/D-017/D-018/D-019 固定核销生命周期：文本码在模拟支付成功事务内按订单项 `quantity` 签发 N 个，明文仅在该首次成功支付的 `PaymentResponse.verificationCodes[]` 中一次性返回，数据库只保存 SHA-256 摘要；有效期等于适用 `ski_session`/`lift_slot` 的 `[startAt,endAt)`。支付幂等重放不重签，`verificationCodes` 为空数组。订单取消或模拟退款时把该订单 `UNUSED` 令牌置 `VOID`；待支付过期订单从未签发令牌，不触发 VOID。

调用方必须提供 `Idempotency-Key`。作用域为“已认证管理员+键”（≤128 字符）；服务端保存请求指纹。同键同请求返回原响应（成功重放 `ACCEPTED`，失败重放原 `REJECTED` 错误码），同键不同请求返回 `IDEMPOTENCY_CONFLICT`。不同键重复核销同一令牌返回 `ALREADY_VERIFIED`；令牌行锁、有效期/状态/适用时段校验、状态改 `USED` 和成功事件写入必须在同一事务中完成。令牌已 `VOID`、当前时刻不在有效期或 `liftSlotId` 与实际适用时段不符时写 `REJECTED` 事件并返回对应错误；明文无法匹配任何令牌时返回 `VERIFICATION_CODE_NOT_FOUND`，因无 token_id 关联而不写事件。同一令牌至多一条 `ACCEPTED` 事件由数据库部分唯一索引兜底。

### 装备

| Method | Path | Auth | 说明 |
|---|---|---|---|
| GET | `/equipment/models` | Public | 型号和时段可用量 |
| POST | `/admin/equipment/rentals/{id}/pickup` | Admin | 取件 |
| POST | `/admin/equipment/rentals/{id}/return` | Admin | 归还 |
| POST | `/admin/equipment/assets/{id}/maintenance` | Admin | 建维修记录 |
| POST | `/admin/equipment/maintenance/{id}/complete` | Admin | 完成维修 |

装备租赁响应中的 `status` 使用公共 `RentalStatus`。`OVERDUE` 由后端定时任务写入，不由客户端提交目标状态，也不提供“手工标记逾期”接口；逾期不会释放库存，实际归还后响应才变为 `RETURNED`。调度间隔内读取到的 `PICKED_UP` 可能尚未完成状态投影更新，权威逾期事实仍由 `rental_period` 截止时刻判断。

```text
PickupRequest                (可选，ASSET 与 BULK 共用)
ReturnRequest
  damage?:{description:string, cost?:string}   // D-026，cost 为十进制字符串
MaintenanceRequest
  startAt:datetime, endAt:datetime, description:string, cost?:string
MaintenanceResponse
  maintenanceId:string, assetId:string, status:"OPEN"|"COMPLETED"

EquipmentRentalResponse
  id:string, orderItemId:string, modelId:string, modelName:string,
  trackingMode:"BULK"|"ASSET", rentalPeriod:{startAt,endAt}, quantity:int,
  status:RentalStatus, pickedUpAt?:datetime, overdueAt?:datetime, returnedAt?:datetime,
  assets?:string[]                                  // ASSET 模式分配的具体资产ID

EquipmentModelResponse
  id:string, campgroundId:string, code:string, name:string,
  trackingMode:EquipmentTrackingMode, rentalPrice:string, depositAmount:string,
  currency:"CNY", availableQuantity:int, status:string
```

四个管理端点要求 ADMIN 与 `Idempotency-Key`（1~128字符）。D-027 裁定：取件、归还、建维修与完成维修的幂等由状态机和数据库约束保证——重复状态转换返回 400 `INVALID_STATE_TRANSITION`，维修区间与有效租赁/维修冲突返回 409 `INVENTORY_INSUFFICIENT`，均不会产生第二条库存流水或第二次状态变更；因此 v1 不引入独立幂等结果表，也不承诺“同键重放返回原响应”。`ck_equipment_rental_pickup` 要求 `picked_up_at >= lower(rental_period)`，早于租期开始的取件由服务端前置校验返回 400 `INVALID_STATE_TRANSITION`，不把数据库约束错误暴露为 500。

D-028 固定装备履约闭环：只有订单和对应订单项均为 `CONFIRMED` 才可取件，取件把订单项改为 `IN_USE`，归还把它改为 `FULFILLED`，因此已取件装备会阻断整单取消。归还 damage 与手工建维修都在同一事务创建 `OPEN` 维修、把资产转为 `MAINTENANCE` 并写 `MAINTENANCE_IN`；damage 维修若覆盖后续有效租赁则整次归还回滚。预订与维修先锁同一 `equipment_model` 行，再检查另一张区间表，避免查询后写入竞态。完成维修只允许 `OPEN/IN_PROGRESS → COMPLETED`，写 `MAINTENANCE_OUT`；同资产无其他有效维修时恢复 `AVAILABLE`。`assets` 返回 ASSET 模式已分配的具体资产ID（BULK 为空数组），`modelName` 取自 `equipment_model.name`。

### 管理端

管理资源、价格、场次、时段、装备和订单统一放在 `/admin/**`，CRUD 使用复数名词；删除有历史的主数据改为停用。

`/admin/price-rules` 允许 `resourceTypeId` 为空而 `stayMode` 非空，以表达全营地指定住宿模式规则；两者都为空时表达同营地全部资源类型、全部住宿模式的通用规则。当两者均非空时，发布服务必须确认该组合存在于 `resource_type_stay_mode`。报价端始终先确认目标资源类型支持请求模式，再匹配宽范围规则，并继续执行 `PRICE_RULE_CONFLICT` 检查。宽范围规则不具有隐式优先权，仍以显式 `priority` 为准。

```text
/admin/resources
/admin/resource-open-rules
/admin/price-rules
/admin/orders
/admin/ski-sessions
/admin/lift-slots
/admin/equipment/models
/admin/equipment/assets
/admin/statistics/overview
```

## 4. HTTP状态和业务错误

| HTTP | 典型错误码 |
|---|---|
| 400 | `VALIDATION_FAILED`, `INVALID_TIME_RANGE`, `INVALID_STATE_TRANSITION` |
| 401 | `AUTH_REQUIRED`, `INVALID_CREDENTIALS`, `TOKEN_INVALID`, `TOKEN_EXPIRED` |
| 403 | `ACCESS_DENIED` |
| 404 | `RESOURCE_NOT_FOUND`, `ORDER_NOT_FOUND`, `VERIFICATION_CODE_NOT_FOUND` |
| 409 | `BOOKING_CONFLICT`, `CAPACITY_EXCEEDED`, `INVENTORY_INSUFFICIENT`, `ALREADY_VERIFIED`, `IDEMPOTENCY_CONFLICT`, `PRICE_CHANGED`, `PRICE_RULE_CONFLICT`, `EMAIL_ALREADY_REGISTERED`, `VERIFICATION_CODE_EXPIRED`, `VERIFICATION_CODE_VOID`, `VERIFICATION_SLOT_MISMATCH` |
| 422 | `ORDER_EXPIRED`, `RESOURCE_NOT_OPEN`, `PACKAGE_NOT_AVAILABLE` |
| 500 | `INTERNAL_ERROR` |

数据库唯一/排斥约束必须映射成稳定业务错误，不能把SQL细节直接返回前端。

## 5. 认证契约

- 注册和登录成功均返回短期 access token 和用户摘要；第一版不实现refresh token或第三方登录。
- 密码不出现在响应或日志。
- `/admin/**` 要求 ADMIN；资源所有权在服务层二次校验。
- CORS 只允许配置的前端源。

## 6. 候选认证和时效

- access token有效期30分钟，v1不实现refresh token。
- 游客可查询和报价，创建订单必须登录。
- 待支付订单及其资源占用15分钟后过期。

### D-031 · 住宿运营（v1.0-rc，2026-12-23）

以下路径相对 `/api/v1/admin`。统一成功包装，ADMIN 专用，未认证 401、非管理员 403，参数错误 400。列表 page 从 0 起，默认 size=20（1～100），返回 PageResponse。ID 在响应中为十进制字符串。Springdoc 从控制器生成 OpenAPI。

| 方法及路径 | 输入 | data |
|---|---|---|
| GET /orders | 可选 orderNo 完整匹配、status 为 OrderStatus | PageResponse<OrderSummaryResponse>，按 createdAt、ID 倒序，不返回联系方式 |
| GET /resources | campgroundId | 分页 {id,resourceTypeId,typeName,code,name,capacity,status}，含停用与退役 |
| GET /resources/{id}/calendar | 带偏移的 startAt、endAt，半开区间，0 < 时长 ≤ 31 天 | 数组 {source:LODGING 或 MAINTENANCE,status,startAt,endAt,orderId?}；保留原区间，维修无订单，开放端点可空。仅 HELD/CONFIRMED/IN_USE 和 OPEN/IN_PROGRESS |
| PATCH /resources/{id}/status | {status:ACTIVE 或 INACTIVE 或 MAINTENANCE} | {status}，退役不可改，存在当前或未来占用时停用或维修返回 409 BOOKING_CONFLICT |
| GET /price-rules | campgroundId | 分页规则含 id，priority、ID 倒序 |
| POST /price-rules、PUT /price-rules/{id} | 新建或全量替换，规则字段如下 | {id}，找不到目标或营地不符 404；并列最高优先级 409 PRICE_RULE_CONFLICT |

规则体包含 campgroundId、resourceTypeId?、stayMode?、ruleType、operation、value（非负十进制字符串，最多十位整数及两位小数）、priority（整数）、validFrom、validTo（含首尾）、enabled、description?（≤255）、weekdays（ISO 1～7）、dates（有效期内业务日期）。两个数组均必传，空表示该维度不限，两者取交集。类型和模式遵循 D-001/D-007。详情与取消继续调用已有 /orders/{id} 和 /orders/{id}/cancel。

### D-030 · 全站统计（2026-12-24，v1.0-rc）

GET /api/v1/admin/statistics/overview，仅 ADMIN，401/403 沿用统一错误。可选 start、end 为 YYYY-MM-DD，北京时间含首尾，end 默认今天，start 默认 end 前 29 天。单次 1～366 天，逆序、超长或非法日期返回 400。统一响应 data 为按日升序数组，无业务日期也补齐零值。
- date 业务日期，orders 创建单数，revenue 两位小数字符串（人民币，含押金，当前仍 SUCCEEDED 的支付按支付日归属）。
- bookedNights、availableNights 为确认及履约过夜间夜与估算供给间夜。skiBooked、skiUsed（含课程）、liftBooked、liftUsed 为场次日预约和核销人次。
- rentalSeconds、capacitySeconds 分别是实际租用、供给的件秒。除 date、revenue 外均为非负整数。比率按区间分子合计除以分母合计，分母为零显示“—”。

### D-032 · 冬季目录与混合结算
GET /api/v1/equipment/models 为公开接口，campgroundId 正整数、from 和 to 为必填带偏移时刻，to > from，否则 400 INVALID_TIME_RANGE（缺参或类型错误按通用校验）。返回 data 为 EquipmentModelResponse 数组，无分页，按型号 ID 排序，仅 ACTIVE 型号，availableQuantity 为查询区间快照，可为零。字段 id、campgroundId、code、name、trackingMode、rentalPrice、depositAmount、currency、availableQuantity、status 沿用现有 DTO。
POST /quotes 仍仅支持住宿。冬季结算通过目录重读时段与余量，滑雪及缆车按 basePrice，租赁按 rentalPrice 加每件 depositAmount，按数量计入 expectedTotal。POST /orders 是最终计价和库存裁决入口。每种场次、时段、型号 ID 在各自数组中唯一。

## D-035 · 双人住滑套餐（v1.0-rc）

- 公共 GET /api/v1/packages 必传 campgroundId 和 arrivalDate。page 默认 0，size 默认 20、最大 100。分页 content 为 {id,campgroundId,code,name,description?,stayNights,pricingMode,pricingValue,validFrom,validTo,components}。组件含 id、itemType、quantity 和 resourceTypeId / skiProductId / equipmentModelId 之一。日期按北京时间，ID 和金额均为字符串。仅展示覆盖住宿日期的启用比例套餐，目录不保证资源余量。
- POST /quotes 传 lodgingSelections（可为 []）和非空 packageSelections 时允许同时带冬季单选。D-036 起无套餐也可报价冬季单选。POST /orders 使用同一选择结构。每单最多 20 个套餐，每个包含一间双人过夜住宿、同场两张票或两份课程、可选同型号两套装备。各组件只传对应字段，租期严格等于活动区间。单选不得重复套餐已占的房间、场次或型号。
- QuoteResponse 的 items 为住宿行。winterItems 为 {itemType,targetId,name,quantity,subtotal,packageIndex?}[]。两类行中 packageIndex 为请求数组零基索引，单选为空。packages 按请求顺序返回 {packageOfferId,name,subtotalBeforeDiscount,depositAmount,discountAmount,payableAmount}[]。总额已减优惠。OrderResponse.packages 为 {id,packageOfferId,code,name,pricingMode,pricingValue,discountAmount,subtotalBeforeDiscount}[]，items.orderPackageId 可关联，priceExplanation.packageDiscount 为分摊金额。
- 字段互斥或格式错误 400 VALIDATION_FAILED，停售、组件或日期要求不符 422 PACKAGE_NOT_AVAILABLE，库存和占用冲突沿用 409。409 PRICE_CHANGED 的 details.newTotal 提供最新金额，客户端重调 /quotes 确认。旧端无套餐调用保留。

## D-036 · 连住与连续日票
- POST /quotes 保留必传 lodgingSelections（允许 []），五类选择至少一项。无套餐也支持冬季选择。与 /orders 共用日期与库存校验、金额计算。金额为 CNY 两位小数字符串。
- items 与 winterItems 新增 multiDayDiscount。单选 subtotal 与住宿 dailyPrices.amount 为优惠后金额，折前为 subtotal 加 multiDayDiscount。套餐内两类行保持原价，multiDayDiscount 为 0.00，packages[].discountSource 为 PACKAGE 或 MULTI_DAY，discountAmount 只扣一次。
- 成交项 priceExplanation 内记录 discountSource 及 multiDayDiscount（单选）或 packageDiscount（套餐分摊），历史数据允许缺省。日票 unitPrice 为原单价，同一场次的部分份数可优惠，subtotal 以实际成交为准。

### D-037 管理住滑套餐（ADMIN）
- GET /api/v1/admin/packages?campgroundId=1&page=0&size=20，标准分页，size 1–100。按 id 升序含停用和过期行，限 stay_nights 非空的 DISCOUNT_RATE。content 每项含字符串 id、campgroundId、code、name、pricingValue，整数 stayNights，日期 validFrom、validTo，布尔 enabled，带偏移时刻 updatedAt。
- PUT /api/v1/admin/packages/{id} 必填 campgroundId、pricingValue（减免比例字符串 0.00–1.00，0.10 表示省 10%）、validFrom、validTo（含首尾，覆盖至少 stayNights 天）、enabled、updatedAt（原样回传）。成功返回 {id}，重新列表获取版本。参数无效 400 VALIDATION_FAILED，营地或套餐不匹配 404 RESOURCE_NOT_FOUND，版本过期 409 PRICE_CHANGED，需刷新重编。沿用统一 401/403。

### A38-01 · 整单取消边界
POST /api/v1/orders/{id}/cancel 沿用既有权限。任一票码已成功使用即属于已开始履约，顾客或管理员取消均返回 HTTP 400 INVALID_STATE_TRANSITION，保留原支付和全部占用。取消成功后首次尝试核销已作废码仍返回 HTTP 409 VERIFICATION_CODE_VOID。无新字段或错误码。

### A38-02 · 订单履约进度
沿用现有核销、取还和订单详情 DTO。订单详情和列表返回最新主单状态，详情按明细展示进度。D-028 的取件条件更新为主单 CONFIRMED 或 IN_USE，装备明细仍须为 CONFIRMED，租赁须为 RESERVED 且已到取件时间。核销与取还不改变成交金额或原退款限制。

## D-033 管理端装备查询

仅 ADMIN。GET 路径相对 /api/v1/admin/equipment。沿用 ApiResponse<PageResponse<T>>，content、page、size、totalElements、totalPages。page 默认 0 且非负，size 默认 20，范围 1～100。筛选参数可省略，传入时按完整值精确匹配，最多 64 字符。全站按对应主键降序，空结果 200，参数错误 400，未认证 401，权限不足 403。

| 路径 | 筛选 | 行字段 |
|---|---|---|
| /rentals | orderNo | id、orderId、orderNo、modelName、trackingMode、quantity、status、orderStatus、itemStatus、startAt、endAt、assetLabels |
| /assets | assetCode | id、assetCode、modelName、status |
| /maintenance | assetCode | id、assetCode、modelName、status、startAt、endAt、description、cost |

id 分别为租赁、资产、维修 ID，所有 ID 用十进制字符串。status 分别沿用租赁、资产、维修状态。起止时刻含偏移，quantity 为整数，assetLabels 是按编码升序以顿号连接的展示文本，无分配时为空。description 和十进制字符串 cost 可空。无联系方式、票码或用户凭据。写操作沿用原路径。核销拒绝时若请求的时段不存在，事件时段外键留空，保留请求指纹与失败码。

### D-038 · 住宿前台
仅 ADMIN。GET /api/v1/admin/orders 可选 stayFilter=ARRIVALS（北京时间今日开始且已确认待入住）、IN_HOUSE（在住，含逾期）、DEPARTURES（在住且今日结束）。含日间，按主单去重，与原条件相交后分页。未指定保持原行为。
POST /api/v1/admin/lodging/items/{itemId}/check-in 和 /check-out（同前缀），正整数住宿订单项 ID，无请求体。200 data 为 {itemId,occupancyStatus}，ID 为字符串。业务唯一键为订单项和动作，重复成功操作返回当前占用状态，无重复历史。不存在或非住宿 404 RESOURCE_NOT_FOUND，未授权 401/403，非法状态或房间仍在住 400 INVALID_STATE_TRANSITION，入住时间不符 400 INVALID_TIME_RANGE。

### A39-P1 · 更新 D-033 取件规则
ADMIN 取件仅在 [startAt,endAt) 内允许，提前或到期返回 400 INVALID_STATE_TRANSITION。批量可发数量不足或绑定实物无法发放返回 409 INVENTORY_INSUFFICIENT，保留原预订。归还无截止限制，接口、幂等头与 DTO 不变。
