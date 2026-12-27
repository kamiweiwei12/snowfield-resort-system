# 公共 ENUM 契约

状态：`CANDIDATE v1.0-rc / OWNER-AUTHORIZED FOR IMPLEMENTATION`。D-011已将未被数据库支持且从未使用的`LOCKED`移除，UserStatus与V1统一。枚举值在数据库、Java DTO、OpenAPI和TypeScript中必须完全一致。

| 枚举 | 值 |
|---|---|
| UserRole | `CUSTOMER`, `ADMIN` |
| UserStatus | `ACTIVE`, `DISABLED` |
| StayMode | `OVERNIGHT`, `DAY_PASS` |
| ResourceKind | `GRASS_SITE`, `PLATFORM_SITE`, `RV_SITE`, `HOMESTAY_ROOM`, `CABIN` |
| ResourceStatus | `ACTIVE`, `MAINTENANCE`, `INACTIVE`, `RETIRED` |
| OrderStatus | `PENDING_PAYMENT`, `CONFIRMED`, `IN_USE`, `COMPLETED`, `CANCELLED`, `EXPIRED` |
| OrderItemStatus | `HELD`, `CONFIRMED`, `IN_USE`, `FULFILLED`, `CANCELLED`, `EXPIRED` |
| OrderItemType | `LODGING`, `SKI_TICKET`, `SKI_LESSON`, `LIFT_SLOT`, `EQUIPMENT_RENTAL` |
| SkiProductKind | `SKI_TICKET`, `SKI_LESSON` |
| SkiProductStatus | `ACTIVE`, `INACTIVE` |
| LiftStatus | `ACTIVE`, `INACTIVE` |
| PaymentStatus | `PENDING`, `SUCCEEDED`, `FAILED`, `REFUNDED` |
| PriceRuleType | `WEEKEND`, `SEASON`, `HOLIDAY`, `SPECIAL_DATE`, `MANUAL_OVERRIDE` |
| PriceOperation | `FIXED`, `MULTIPLIER`, `ADDITION` |
| PackagePricingMode | `FIXED_TOTAL`, `DISCOUNT_AMOUNT`, `DISCOUNT_RATE` |
| CapacityStatus | `OPEN`, `CLOSED`, `CANCELLED` |
| OccupancyStatus | `HELD`, `CONFIRMED`, `IN_USE`, `RELEASED` |
| VerificationStatus | `UNUSED`, `USED`, `VOID` |
| VerificationResult | `ACCEPTED`, `REJECTED` |
| EquipmentTrackingMode | `BULK`, `ASSET` |
| EquipmentAssetStatus | `AVAILABLE`, `RESERVED`, `RENTED`, `MAINTENANCE`, `RETIRED` |
| RentalStatus | `RESERVED`, `PICKED_UP`, `RETURNED`, `CANCELLED`, `OVERDUE` |
| InventoryMovementType | `RESERVE`, `RELEASE`, `PICK_UP`, `RETURN`, `MAINTENANCE_IN`, `MAINTENANCE_OUT`, `ADJUSTMENT` |
| MaintenanceStatus | `OPEN`, `IN_PROGRESS`, `COMPLETED`, `CANCELLED` |

## 订单状态转换

```text
PENDING_PAYMENT -> CONFIRMED | CANCELLED | EXPIRED
CONFIRMED       -> IN_USE | CANCELLED
IN_USE          -> COMPLETED
COMPLETED       -> (terminal)
CANCELLED       -> (terminal)
EXPIRED         -> (terminal)
```

退款是支付状态，不新增“REFUNDED订单状态”。订单取消后若已付款，支付记录转为 `REFUNDED`。

订单项独立履约；整单 `IN_USE` 表示至少一个订单项处于 `IN_USE`，只有全部非取消项均为 `FULFILLED` 时整单进入 `COMPLETED`。v1只允许整单取消，不提供部分取消状态。

## 资源与资产状态说明

- `ResourceStatus` 是运营可售状态；真实可用性还要结合开放规则和订单时间占用。
- `EquipmentAssetStatus` 用于当前快速展示；资产历史以租赁占用、维修记录和库存流水为准。
- 状态改变必须由后端用例完成，前端不得直接提交任意目标状态。
- `RentalStatus` 转换：`RESERVED -> PICKED_UP | CANCELLED`，`PICKED_UP -> RETURNED | OVERDUE`，`OVERDUE -> RETURNED`；`RETURNED/CANCELLED` 为终态。
- `OVERDUE` 表示已取件且达到或超过应还时刻但尚未归还。依据已批准的D-002方案A，由后端定时任务幂等写入；逾期不释放库存，只有实际归还才释放。
- V10 装备表使用本契约既有枚举：`EquipmentTrackingMode` 对应 `equipment_model.tracking_mode`，`EquipmentAssetStatus` 对应 `equipment_asset.status`，`RentalStatus` 同时约束 `equipment_rental.status` 与冗余的 `equipment_rental_asset.status`，`MaintenanceStatus` 对应 `equipment_maintenance.status`，`InventoryMovementType` 对应 `inventory_movement.movement_type`。未新增枚举值；各表以 `varchar + CHECK` 落库并与 Java/OpenAPI/TypeScript 同源。

## 占用与核销状态说明

- `OccupancyStatus` 是 `lodging_reservation.occupancy_status` 的取值域，**与 `OrderItemStatus` 解耦**：它只表达“是否仍占用资源的时间区间”，不表达履约进度。`HELD` 对应订单的 `PENDING_PAYMENT`（待支付占用）；`RELEASED` 为终态，释放后不再参与住宿排斥约束。
- 住宿排斥约束只在 `HELD/CONFIRMED/IN_USE` 三个状态下生效；`RELEASED` 必须从排斥谓词中排除，否则已取消订单将永久阻塞同一资源。
- `OccupancyStatus` 转换：`HELD -> CONFIRMED | RELEASED`，`CONFIRMED -> IN_USE | RELEASED`，`IN_USE -> RELEASED`；`RELEASED` 为终态。
- `VerificationResult` 是 `verification_event.result` 的取值域。同一 `token_id` 至多存在一条 `ACCEPTED` 事件，由部分唯一索引 `UNIQUE(token_id) WHERE result='ACCEPTED'` 在数据库层强制；`REJECTED` 事件不受该约束，可多次记录用于审计。
- `VerificationStatus` 转换：`UNUSED → USED | VOID`，`USED` 与 `VOID` 为终态。支付成功签发为 `UNUSED`；成功核销改 `USED`；订单取消/退款把 `UNUSED` 改 `VOID`。`PENDING_PAYMENT` 过期订单不签发令牌。没有新增枚举值；V9 的 `failure_code` 是事件列，不是枚举。

### D-035 · 套餐计价
沿用 V4 pricing_mode 的 FIXED_TOTAL、DISCOUNT_AMOUNT、DISCOUNT_RATE。双人住滑首批只开放 DISCOUNT_RATE，0.10 表示减 10%。复用 LODGING、SKI_TICKET、SKI_LESSON、EQUIPMENT_RENTAL 以及现有支付与订单状态。

### D-036 · discountSource
优惠来源 PACKAGE 表示套餐，MULTI_DAY 表示连续日优惠。仅用在报价和成交说明中，不增加数据库状态。无优惠的单选和历史订单可省略。

### A38-02 · 履约聚合（更新 §订单状态转换）
首张票核销或首次取件即 CONFIRMED → IN_USE。混单已有履约且仍有未完成项时，主单保持 IN_USE，包括已履约项与已确认项并存的情况。全部非取消项均 FULFILLED 才转 COMPLETED。单份票一次核销完成时主单在同一事务记录上述两步。票务明细按购买份数汇总 USED，部分使用为 IN_USE，全部为 FULFILLED。

### D-038
住宿入住时占用和明细 CONFIRMED → IN_USE。退房时占用 IN_USE → RELEASED，明细 IN_USE → FULFILLED。主单复用 A38-02，取消释放不代表退房。
