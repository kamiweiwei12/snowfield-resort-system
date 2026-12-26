# 主要业务流程

## 0. 注册、登录与当前用户

注册先规范化并校验邮箱与BCrypt输入边界，在单事务中创建用户并授予`CUSTOMER`角色，随后签发30分钟访问令牌；邮箱冲突返回稳定409且不产生第二个账号。登录对未知邮箱、错误密码和停用账号统一返回`INVALID_CREDENTIALS`。`/users/me`只从JWT `sub`取得用户ID并重新读取活动用户，不接受客户端提交用户ID。

## 1. 住宿/日营预订

```mermaid
sequenceDiagram
    actor C as 顾客
    participant UI as React
    participant API as BookingService
    participant DB as PostgreSQL
    C->>UI: 选择多间住宿、套餐和单选商品
    UI->>API: 查询可用资源/报价
    API->>DB: 开放规则+维修+有效占用+价格规则（NULL维度为营地级通配）
    DB-->>API: 可用资源和逐日价格
    API-->>UI: 价格预览+逐项解释
    C->>UI: 确认下单
    UI->>API: POST /orders
    API->>DB: BEGIN; 按固定顺序锁定全部资源; 重算价格
    API->>DB: 插入联系人快照/订单/套餐快照/明细/全部占用
    DB-->>API: 全部成功或任一冲突
    API->>DB: COMMIT
    API-->>UI: 待支付订单/过期时间
```

并发最终防线是住宿/资产排斥约束和容量/库存行锁，不依赖“查询时显示可用”。任一购物车项目失败则整单回滚。

开放规则按 `D-008` 处理：无规则默认关闭；最高优先级必须唯一且 `is_open=true`。`OVERNIGHT` 只校验到店日入住窗口，避免把跨夜住宿错误要求为整段都落在单日营业时间内；`DAY_PASS` 则要求同日完整区间位于开放窗口。可用性查询、报价和创建订单必须复用该语义。

## 2. 模拟支付

```mermaid
flowchart TD
    A[收到支付请求+调用方生成的Idempotency-Key] --> B{本订单已有相同键和请求指纹?}
    B -- 是 --> C[返回原结果]
    B -- 否 --> D[锁定订单]
    D --> E{PENDING_PAYMENT且未过期?}
    E -- 否 --> F[业务错误]
    E -- 是 --> G[写模拟支付记录]
    G --> H{模拟结果}
    H -- 成功 --> I[支付SUCCEEDED/订单CONFIRMED]
    H -- 失败 --> J[支付FAILED/订单保持待支付]
```

## 3. 取消与释放

```mermaid
flowchart TD
    A[锁订单] --> B{可取消?}
    B -- 否 --> X[INVALID_STATE_TRANSITION]
    B -- 是 --> C[状态改CANCELLED]
    C --> D[释放住宿/容量/装备占用]
    D --> E[写状态历史和库存流水]
    E --> F{已支付?}
    F -- 是 --> G[模拟退款记录]
    F -- 否 --> H[提交]
    G --> H
```

重复取消读取到终态并返回相同结果，不再次递减容量。

## 4. 票务/缆车容量预约

```text
BEGIN
SELECT session/slot ... FOR UPDATE
校验 OPEN、时间、capacity - reserved_quantity >= request_quantity
插入 order_item 与 ski_booking/lift_booking
reserved_quantity += request_quantity
COMMIT
```

锁的顺序固定为订单→场次/时段（按ID升序），减少死锁。

D-015实现状态：`POST /orders`在同一事务内按滑雪场次ID、缆车时段ID升序执行上述锁定与递增；整单取消/待支付过期先由订单锁和状态迁移保证只执行一次，再按同样顺序精确递减。混合订单任一容量、价格或住宿占用失败均整单回滚。

## 5. 装备取还和维修

```mermaid
stateDiagram-v2
    [*] --> RESERVED
    RESERVED --> PICKED_UP: 核对资产/写PICK_UP流水
    PICKED_UP --> RETURNED: 归还/写RETURN流水
    RESERVED --> CANCELLED: 取消/RELEASE
    PICKED_UP --> OVERDUE: 超过应还时间
    RETURNED --> [*]
```

归还检查发现损坏时，在同一归还事务中创建维修记录，资产进入 MAINTENANCE；若预定七天维修期覆盖后续有效租赁则整次归还回滚。维修完成后写 `MAINTENANCE_OUT`，且同资产无其他有效维修时恢复 AVAILABLE。维修区间与租赁区间都参与资产可用性判断。

创建订单（D-023/D-024/D-025）：装备项按次计价 `rental_price × quantity`，押金 `deposit_amount × quantity` 计入订单总额；BULK 按 `model_id` 升序锁 `equipment_stock` 行汇总重叠有效租赁推导可用量；ASSET 按 `asset_id` 升序分配未被有效租赁/有效维修占用且状态 AVAILABLE 的具体资产，写 `equipment_rental_asset` 冗余区间与状态。任一步失败整单回滚；写 `RESERVE` 流水。取消/过期精确释放并写 `RELEASE` 流水。

D-020 落地：ASSET 模式的有效租期（`RESERVED/PICKED_UP/OVERDUE`）在 `equipment_rental_asset` 冗余区间与状态并由部分 GiST 排斥防同一资产重叠出租，`equipment_maintenance` 的有效维修区间单独排斥。因两表排斥相互独立，租赁/维修事务必须在同一事务内查询另一张表的有效区间协同拒绝（数据库不强制跨表冲突），EQ-02 必须为此写测试。D-021 落地：BULK 模式锁 `equipment_stock` 行汇总重叠租赁，可用量在事务内推导、不落库。库存流水不可变，由触发器禁止 UPDATE/DELETE。

取件/归还/维修（D-028）：ADMIN 端点在同一事务改 `RentalStatus`、同步 `equipment_rental_asset.status`、写不可变流水；只有已支付确认的订单和订单项可取件，订单项依次 `CONFIRMED → IN_USE → FULFILLED`。预订、手工维修和损坏维修都先锁同一型号行，再锁资产并检查跨表区间，消除查询后插入竞态。手工维修与损坏维修均写 `MAINTENANCE_IN`；完成维修执行 `OPEN/IN_PROGRESS → COMPLETED` 并写 `MAINTENANCE_OUT`。押金随整单收退，归还时不单独退押金（v1 无部分退款）。

`D-002` 已批准采用定时扫描：后端按可配置周期查询已到 `rental_period` 上界且状态为 `PICKED_UP` 的租赁，分批锁定后幂等转为 `OVERDUE` 并记录首次逾期时刻。重复或并发扫描不产生第二次转换；失败记录由下次扫描重试。逾期不写释放流水，实际归还后才转 `RETURNED` 并释放库存。

```text
定时触发
  → 查询到期且PICKED_UP的租赁
  → FOR UPDATE SKIP LOCKED分批锁定
  → 再次校验状态和截止时刻
  → 更新OVERDUE/overdue_at
  → 不释放资产或批量库存
```

## 6. 核销

签发：模拟支付成功时，在支付事务内对每个滑雪/缆车订单项按 `quantity` 生成 N 个令牌，有效期取该场次/时段的 `[start_at,end_at)`；数据库只存 SHA-256 摘要，明文仅随首次成功支付响应一次性返回。取消/退款在同事务把 `UNUSED` 令牌置 `VOID`；待支付过期不签发。

核销：读取二维码/文本码 → SHA-256 查找令牌 → `FOR UPDATE` 锁令牌 → 检查有效期、状态（`VOID` 拒绝、非 `UNUSED` 已用拒绝）和适用时段 → 写核销事件 → 状态改 USED。三步在同一事务；唯一约束和行锁保证重复扫描只能一次成功。

调用方生成 `Idempotency-Key`，作用域为管理员+键（≤128），并保存请求指纹；同键同请求重放原结果（含 REJECTED 错误码），同键不同请求报 `IDEMPOTENCY_CONFLICT`，不同键重复使用令牌报 `ALREADY_VERIFIED`。无法定位令牌的明文码返回 `VERIFICATION_CODE_NOT_FOUND` 且不写事件；`VOID`/过期/时段不符写 `REJECTED` 事件并返回对应新错误码。

## 7. 混合购物车锁顺序

```text
幂等键/用户请求
  → 住宿资源ID升序（排斥约束）
  → 滑雪场次ID升序（FOR UPDATE）
  → 缆车时段ID升序（FOR UPDATE）
  → 批量装备型号ID升序（FOR UPDATE）
  → 单件资产ID升序（排斥约束）
  → 价格与套餐优惠快照
  → 订单提交
```

固定顺序降低混合订单并发死锁风险。v1只允许整单取消；各明细可在不同日期分别履约，但共享一次付款。

## D-031 · 住宿运营

创建订单先按资源 ID 升序获取共享行锁，再读取在售状态。管理员修改状态先取得同一行的排他锁，再检查与当前至未来相交的有效占用。禁止绕过已有订单停用或维修。运营状态不代替区间维修，日历空白不表示可售。日历从订单项关联订单，跳转详情复用 ADMIN 入口，整单取消按原事务释放。

保存价格规则按营地锁串行化，在一个事务中写主记录和星期、日期。按所有支持的资源类型和模式验证最高优先级唯一性，冲突回滚。有效期开端、结束次日、指定日及其次日是变化边界，两边界间按周重复，因此每段首周足以覆盖各星期。历史成交金额不回算。

## D-030 · 统计
ADMIN 查询使用单条只读 SQL，以北京时间切日。全站订单按创建日含取消和过期，模拟实收含押金，退款后原支付日不再计入。预订率计确认、使用中、已履约的过夜间夜；按资源日去重。分母取已订间夜与当前可售间夜的并集，后者要求营地、类型、单元启用，支持过夜，当日最高开放规则唯一且开放，当天无非取消维修相交。未按实际到店计数。
票务和缆车以未取消场次开始日归属，预约使用当前 reserved_quantity（含待支付），核销只计 ACCEPTED。装备按取件至归还或当前时间裁剪到每日，乘件数；分母按完整自然日可租件秒。历史状态和批量库存无完整快照，分母为估计，不能据此推断历史精确入住或财务收入。

## D-032 · 顾客混合行程
购物车按同一营地组合，重复选择按类别与 ID 更新。结算重查目录并对比时刻、余量与单价，失效项须移除；报价变化或下单 409 PRICE_CHANGED 后须主动确认新金额。空住宿数组跳过 /quotes。复用整单提交、模拟支付、一次性核销码与整单取消，不落盘核销码。

### D-035 · 双人住滑
以北京时间校验过夜晚数、到店日至离店日（含）的场次以及等长同起止租期。每个服务日及活动日均须在有效期内。报价只读，创建先幂等重放，再按 ID 顺序锁目录和组件，之后按原序处理住宿、滑雪、缆车、装备。逐日计价后，每个套餐以扣除押金的金额乘优惠率，四舍五入至分，按比例向下取分，余分按余数降序、组件 ID 升序分派。单品独立计价。成交快照、订单项、占用同事务，失败整单回滚。支付、过期、取消、退款复用整单流程。

### D-036 · 连续服务优惠
先应用每日价格规则，再按[已确认的范围](MULTI_DAY_PRICING.md)计算。单选房间独立，票按产品和北京时间服务日分组，同日按场次开始时间与 ID 排序，按连续份数计算。套餐内按金额择优，平手保留套餐，不重复扣减。幂等和退款沿用原流程。

### D-037
ADMIN 选营地读取套餐，按原 updatedAt 和营地条件更新折扣、有效期、启停。下单仍锁定套餐并重算，停用后不可新购。历史订单、支付、整单退款以成交快照为准。
