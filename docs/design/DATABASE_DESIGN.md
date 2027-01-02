# ER图、关系模式与3NF分析

状态：`CANDIDATE v1.0-rc / OWNER-AUTHORIZED FOR IMPLEMENTATION`。项目负责人已授权单人实施，不要求另一成员 PR Review。为保持图可读，省略审计字段和部分候选实体；完整字段见数据库契约。

## 概念 ER 图

```mermaid
erDiagram
    APP_USER ||--o{ USER_ROLE : has
    ROLE ||--o{ USER_ROLE : grants
    APP_USER ||--o{ CUSTOMER_ORDER : places
    CAMPGROUND ||--o{ RESOURCE_TYPE : owns
    RESOURCE_TYPE ||--o{ RESOURCE_UNIT : contains
    CAMPGROUND ||--o{ PRICE_RULE : sets
    RESOURCE_TYPE |o--o{ PRICE_RULE : priced_by
    CUSTOMER_ORDER ||--|{ ORDER_ITEM : contains
    CUSTOMER_ORDER ||--o{ ORDER_PACKAGE : purchases
    PACKAGE_OFFER ||--o{ ORDER_PACKAGE : snapshotted_as
    PACKAGE_OFFER ||--|{ PACKAGE_COMPONENT : defines
    ORDER_PACKAGE |o--|{ ORDER_ITEM : groups
    ORDER_ITEM ||--o| LODGING_RESERVATION : reserves
    RESOURCE_UNIT ||--o{ LODGING_RESERVATION : occupied_by
    ORDER_ITEM ||--o| SKI_BOOKING : purchases
    SKI_SESSION ||--o{ SKI_BOOKING : capacity_used_by
    ORDER_ITEM ||--o| LIFT_BOOKING : reserves
    LIFT_SLOT ||--o{ LIFT_BOOKING : capacity_used_by
    ORDER_ITEM ||--o| EQUIPMENT_RENTAL : rents
    EQUIPMENT_MODEL ||--o{ EQUIPMENT_RENTAL : requested_as
    EQUIPMENT_MODEL ||--o{ EQUIPMENT_ASSET : instantiates
    EQUIPMENT_RENTAL ||--o{ EQUIPMENT_RENTAL_ASSET : assigns
    EQUIPMENT_ASSET ||--o{ EQUIPMENT_RENTAL_ASSET : allocated_to
    EQUIPMENT_ASSET ||--o{ EQUIPMENT_MAINTENANCE : maintained_by
    ORDER_ITEM ||--o{ PRICE_SNAPSHOT_LINE : explained_by
    CUSTOMER_ORDER ||--o{ PAYMENT : paid_by
    CUSTOMER_ORDER ||--o{ ORDER_STATUS_HISTORY : transitions
    ORDER_ITEM ||--o{ VERIFICATION_TOKEN : issues
    VERIFICATION_TOKEN ||--o{ VERIFICATION_EVENT : verified_by
    APP_USER ||--o{ VERIFICATION_EVENT : operates
```

## 关系基数说明

- 用户与角色 M:N，经 `user_role` 分解。
- 营地—资源类型—具体资源均为 1:N。
- 每条价格规则属于一个营地，可指定零或一个资源类型。全营地规则的 resource_type_id 为空。
- 订单与明细 1:N；一个订单可包含多间住宿和多类商品，一种明细至多对应一个同类型业务占用。
- 订单与成交套餐快照 1:N；套餐包含多个订单项，单选项不属于套餐。
- 住宿资源与预订 1:N，但有效时间范围不得重叠。
- 场次/时段与购买记录 1:N，数量和不得超过容量。
- 装备型号与资产 1:N；租赁和具体资产 M:N，经分配表分解。
- 订单项与核销令牌 1:N，令牌与核销事件 1:N；同一令牌至多存在一条成功核销事件，由部分唯一索引保证。
- 装备型号 1:1 批量库存、1:N 具体资产；订单项 0..1 租赁，租赁 N:M 具体资产（经 `equipment_rental_asset`，冗余区间+状态建部分 GiST 排斥）；资产 1:N 维修区间（单独排斥）。`package_component` 延迟到 V10 建立，指向四类目标之一（行级 CHECK 单选），完成套餐目录候选码。V10 未改变既有候选码，仅补齐装备实体关系与装备目标外键。

## 关系模式摘要

详细候选模式见 [DATABASE_CONTRACT](../DATABASE_CONTRACT.md)。关键码：

- `APP_USER(user_id)`，候选码 `email`。
- `RESOURCE_UNIT(resource_unit_id)`，候选码 `(resource_type_id, code)`。
- `CUSTOMER_ORDER(order_id)`，候选码 `order_no`、`(user_id, create_idempotency_key)`。
- `ORDER_PACKAGE(order_package_id)`，外码 `order_id/package_offer_id`。
- `ORDER_ITEM(order_item_id)`，外码 `order_id`。
- `LODGING_RESERVATION(reservation_id)`，候选码 `order_item_id`。
- `SKI_SESSION(ski_session_id)`，候选码 `(ski_product_id,start_at)`。
- `LIFT_SLOT(lift_slot_id)`，候选码 `(lift_id,start_at)`。
- `EQUIPMENT_ASSET(asset_id)`，候选码 `asset_code`。
- `PAYMENT(payment_id)`，候选码 `payment_no`、`(order_id, idempotency_key)`。
- `VERIFICATION_TOKEN(token_id)`，候选码 `token_hash`，外码 `order_item_id`。
- `VERIFICATION_EVENT(event_id)`，候选码 `(operator_id, idempotency_key)`，外码 `token_id`、`operator_id`；`result='ACCEPTED'` 时 `token_id` 全局唯一（部分唯一索引）。

## 3NF验证

1. 所有关系属性原子化；多星期、多角色、多资产使用关联表，不保存逗号列表。
2. 复合码关系（如 `user_role`、`price_rule_weekday`）的非键属性若存在，依赖整个复合码。
3. 资源类型属性不重复存入具体资源，角色名称不存入用户，装备型号属性不存入每条租赁，消除传递依赖。
4. 订单商业信息与业务占用分离；所有占用通过 `order_item_id` 回溯同一订单，不建立重复订单主表。
5. 价格快照、套餐快照、订单项目名称快照和容量计数是有理由的历史/性能冗余：分别保证历史不可变和并发更新效率。它们必须由事务维护，并在报告中说明。

## 一致性检查结论

- 用户体系：唯一 `app_user/user_role`。
- 订单体系：唯一 `customer_order/order_item`，各业务只有占用扩展表。
- 库存体系：统一不可变 `inventory_movement`，住宿/容量/装备采用适合各自语义的占用结构。
- 状态枚举：来自单一 `ENUMS.md`。
- 字段/DTO：API使用 camelCase、数据库使用 snake_case，由Mapper明确映射。
- 事务：创建和取消跨订单、占用、支付/流水必须单事务。

### D-030
V11 新增 7 个只读报表视图，不变更 ER 实体和候选键。订单创建、实收、场次和装备分别聚合后按日期对齐，避免一对多连接放大金额。

### D-035 · V12
PACKAGE_OFFER 增加可空正整数 stay_nights。住宿服务日数量由该属性指定，房间数仍由 PACKAGE_COMPONENT.quantity 表示。无新增实体、关系、索引或候选码。

### D-036 · 多日优惠
复用现有订单、套餐、逐日快照和 JSON 价格说明。实体、键、索引与基数不变。
