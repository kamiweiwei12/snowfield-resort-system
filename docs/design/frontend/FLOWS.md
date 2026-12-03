# 前端交互流程（Mermaid）

状态：`ACCEPTED / FLOW SOURCE OF TRUTH`（2026-12-02）。所有流程图描述**拟实现的交互**，其中标注的接口均来自 `docs/API_CONTRACT.md`；尚不存在的接口以 `BLOCKED` 标出，不在此图内虚构。

## 1. 用户端预订主流程

### 1.1 首页 → 滑雪业务 → 日期 → 票种 → 购物车 → 订单 → 支付 → 订单 → 核销

```mermaid
flowchart TD
    A["首页 /"] --> B{"选择业务入口"}
    B -- "夏季住宿" --> S1["/stay 住宿列表"]
    B -- "冬季滑雪" --> W1["/ski 滑雪票"]

    W1 --> W2["选择日期区间<br/>(from / to, Asia/Shanghai)"]
    W2 --> W3["GET /ski/products<br/>按 SKI_TICKET / SKI_LESSON 分组"]
    W3 --> W4["GET /ski/sessions<br/>场次 + remainingCapacity"]
    W4 --> W5{"剩余容量 > 0 ?"}
    W5 -- "否" --> W6["灰显已售罄<br/>不可加入购物车"]
    W5 -- "是" --> W7["选择票种与数量"]
    W7 --> W8["加入购物车<br/>(cartStore)"]
    W8 --> CART["购物车抽屉<br/>查看/删除/改数量"]

    S1 --> S2["选择日期 + 人数 + 模式<br/>OVERNIGHT / DAY_PASS"]
    S2 --> S3["GET /availability/resources"]
    S3 --> S4{"有可用资源?"}
    S4 -- "否" --> S5["空状态: 该日期无可售营位<br/>保留筛选可改日期"]
    S4 -- "是" --> S6["ResourceCard 网格<br/>类型 / 容量 / 起价"]
    S6 --> S7["/stay/:resourceUnitId 详情"]
    S7 --> S8["POST /quotes 逐日报价<br/>dailyPrices 解释"]
    S8 --> S9{"报价成功?"}
    S9 -- "RESOURCE_NOT_OPEN /<br/>PRICE_RULE_CONFLICT" --> S10["行内错误提示<br/>改日期或换资源"]
    S9 -- "是" --> S11["加入购物车"]
    S10 --> S2
    S11 --> CART

    CART --> CHK["/checkout 订单确认"]
    CHK --> CHK1{"已登录?"}
    CHK1 -- "否" --> LOGIN["/login?returnTo=/checkout"]
    LOGIN --> CHK
    CHK1 -- "是" --> CHK2["填写联系人姓名 / 电话 / 备注"]
    CHK2 --> CHK3["显示总额 expectedTotal"]
    CHK3 --> CHK4["确认提交<br/>生成并缓存 Idempotency-Key"]
    CHK4 --> CHK5["POST /orders"]
    CHK5 --> R1{"HTTP 结果"}
    R1 -- "201 创建成功" --> PAY["/orders/:orderId/pay"]
    R1 -- "200 幂等重放" --> PAY
    R1 -- "409 PRICE_CHANGED" --> R2["展示新报价 details<br/>接受后换新键重提"]
    R2 --> CHK4
    R1 -- "409 BOOKING_CONFLICT /<br/>CAPACITY_EXCEEDED /<br/>INVENTORY_INSUFFICIENT" --> R3["高亮冲突项<br/>回列表换资源"]
    R1 -- "422 RESOURCE_NOT_OPEN / ORDER_EXPIRED" --> R4["行内提示, 不自动重试"]
    R3 --> S1

    PAY --> PAY1["展示金额 + 15 分钟倒计时<br/>明确标注『模拟支付』"]
    PAY1 --> PAY2["选择 SUCCESS / FAILURE"]
    PAY2 --> PAY3["POST /orders/:orderId/payments/simulate"]
    PAY3 --> P1{"desiredOutcome"}
    P1 -- "SUCCESS" --> P2["订单 CONFIRMED<br/>返回 verificationCodes[]"]
    P1 -- "FAILURE" --> P3["支付 FAILED<br/>订单仍 PENDING_PAYMENT<br/>换新键可重试"]
    P3 --> PAY2
    P2 --> P4["显著提示: 明文核销码仅此一次<br/>一键复制 / 打印"]
    P4 --> ORD["/me/orders/:orderId 订单详情"]

    MY["/me/orders 我的订单"] --> ORD
    ORD --> O1["订单项列表 + 状态"]
    O1 --> O2["核销码展示<br/>(仅本次会话内存中的明文)"]
    O2 --> O3["查看核销有效期<br/>validFrom - validUntil"]
    O3 --> FIN["到店由管理员核销<br/>(见 §2 核销流程)"]
```

### 1.2 关键判定：为什么游客会在哪一步被拦截

| 阶段 | 游客是否可用 | 依据 |
|---|---|---|
| 浏览营地/资源/详情 | ✅ | `GET /campgrounds`、`/resources/*` 公开 |
| 可用性查询 | ✅ | `/availability/resources` 公开 |
| 报价 | ✅ | `POST /quotes` 公开 |
| 加入购物车 | ✅（纯前端） | 浏览器本地状态 |
| 提交订单 | ❌ → 登录 | `POST /orders` 需 Customer |
| 支付 / 我的订单 / 取消 | ❌ → 登录 | Owner 校验 |

这样设计让游客先获得完整的“看价格”体验，只在真正需要身份时打断——与参考站点（Campspot 需登录完成预订）一致。

## 2. 管理端核销流程

```mermaid
flowchart TD
    A["管理员登录 /admin/login"] --> A1{"roles 含 ADMIN?"}
    A1 -- "否" --> A2["提示无管理权限<br/>清除会话"]
    A1 -- "是" --> B["/admin 仪表盘"]
    B --> V["/admin/verify 核销工作台"]
    V --> V1["扫码枪或手输核销码"]
    V1 --> V2["生成新 Idempotency-Key"]
    V2 --> V3["POST /verifications<br/>{tokenCode, liftSlotId?}"]
    V3 --> V4{"结果"}
    V4 -- "200 ACCEPTED" --> V5["核销成功<br/>显示 tokenId / orderItemId / verifiedAt"]
    V4 -- "409 ALREADY_VERIFIED" --> V6["该码已被核销"]
    V4 -- "409 VERIFICATION_CODE_EXPIRED" --> V7["不在有效期内<br/>有效期 = 场次/时段窗口"]
    V4 -- "409 VERIFICATION_CODE_VOID" --> V8["码已作废<br/>(订单取消或退款)"]
    V4 -- "409 VERIFICATION_SLOT_MISMATCH" --> V9["缆车时段不符"]
    V4 -- "404 VERIFICATION_CODE_NOT_FOUND" --> V10["码不存在, 不写核销事件"]
    V4 -- "网络异常" --> V11["复用原幂等键重试<br/>避免重复事件"]
    V5 --> V12["清空输入, 连续核销"]
    V6 --> V12
    V7 --> V12
    V8 --> V12
    V9 --> V12
    V10 --> V12
    V11 --> V3
```

## 3. 管理端运营流程（订单、取还、容量）

```mermaid
flowchart TD
    L["/admin/login"] --> D["/admin 仪表盘<br/>GET /admin/statistics/overview"]
    D --> M{"选择管理域"}

    M -- "订单" --> O1["/admin/orders"]
    O1 --> O2["查看订单详情 /admin/orders/:orderId<br/>GET /orders/{id} (Admin 可读)"]
    O2 --> O3{"需要取消?"}
    O3 -- "是" --> O4["ConfirmDialog 二次确认"]
    O4 --> O5["POST /orders/{id}/cancel<br/>Idempotency-Key"]
    O5 --> O6{"订单项已 IN_USE / FULFILLED?"}
    O6 -- "是" --> O7["400 INVALID_STATE_TRANSITION<br/>禁用按钮并说明原因"]
    O6 -- "否" --> O8["CANCELLED + 模拟退款<br/>UNUSED 核销码 → VOID"]

    M -- "住宿资源" --> R1["/admin/resources"]
    R1 --> R2["新增 / 编辑 / 停用<br/>停用代替删除"]
    R2 --> R3["BLOCKED: /admin/resources 未定义 DTO"]

    M -- "价格" --> P1["/admin/price-rules"]
    P1 --> P2["规则列表 + 优先级 + 有效期"]
    P2 --> P3["发布前冲突检查<br/>同优先级并列 → PRICE_RULE_CONFLICT"]
    P3 --> P4["GET /price-calendar 预览月历价"]
    P4 --> P5["BLOCKED: /admin/price-rules 未定义 DTO"]

    M -- "容量" --> C1["/admin/ski-sessions<br/>/admin/lift-slots"]
    C1 --> C2["容量进度条 reserved / capacity"]
    C2 --> C3["BLOCKED: 写接口 DTO 未定义"]

    M -- "装备" --> E1["/admin/equipment/models"]
    E1 --> E2["取件 POST /admin/equipment/rentals/{id}/pickup"]
    E2 --> E3{"订单与订单项 CONFIRMED?"}
    E3 -- "否" --> E4["400 INVALID_STATE_TRANSITION"]
    E3 -- "是" --> E5["订单项 → IN_USE<br/>写 PICK_UP 流水"]
    E5 --> E6["归还 POST /admin/equipment/rentals/{id}/return"]
    E6 --> E7{"有损坏 damage?"}
    E7 -- "是" --> E8["建维修 + 资产 MAINTENANCE<br/>冲突则整次归还回滚"]
    E7 -- "否" --> E9["订单项 → FULFILLED<br/>写 RETURN 流水"]
    E8 --> E10["完成维修<br/>POST /admin/equipment/maintenance/{id}/complete"]
    E10 --> E11["写 MAINTENANCE_OUT<br/>资产恢复 AVAILABLE"]
    E9 --> E12["BLOCKED: 无租赁/资产列表查询接口<br/>前端拿不到 rentalId / assetId"]

    M -- "统计" --> S1["/admin/statistics"]
    S1 --> S2["收入 / 订单量 / 入住率 / 核销 / 装备利用率"]
    S2 --> S3["BLOCKED: overview DTO 未定义"]
```

## 4. 页面跳转总图

```mermaid
flowchart LR
    subgraph PUB["C 端 · 公开"]
        HOME["/ 首页"]
        STAY["/stay"]
        DETAIL["/stay/:resourceUnitId"]
        SKI["/ski"]
        LIFT["/ski/lifts"]
        RENTAL["/ski/rental"]
        ABOUT["/about"]
    end

    subgraph AUTH["身份"]
        LOGIN["/login"]
        REG["/register"]
        PROFILE["/me/profile"]
    end

    subgraph ORDER["订单"]
        CHECKOUT["/checkout"]
        PAY["/orders/:orderId/pay"]
        MYORDERS["/me/orders"]
        MYDETAIL["/me/orders/:orderId"]
    end

    subgraph ADMIN["B 端 · ADMIN"]
        ALOGIN["/admin/login"]
        DASH["/admin"]
        AORDERS["/admin/orders"]
        AORDERD["/admin/orders/:orderId"]
        ARES["/admin/resources"]
        ACAL["/admin/resources/:id/calendar"]
        APRICE["/admin/price-rules"]
        ASKI["/admin/ski-sessions"]
        ALIFT["/admin/lift-slots"]
        AMODEL["/admin/equipment/models"]
        AASSET["/admin/equipment/assets"]
        AVERIFY["/admin/verify"]
        ASTAT["/admin/statistics"]
        AFORBID["/admin/forbidden"]
    end

    HOME --> STAY
    HOME --> SKI
    HOME --> ABOUT
    STAY --> DETAIL
    SKI --> LIFT
    SKI --> RENTAL
    STAY --> CHECKOUT
    DETAIL --> CHECKOUT
    SKI --> CHECKOUT
    LIFT --> CHECKOUT
    RENTAL --> CHECKOUT

    CHECKOUT -. "未登录" .-> LOGIN
    LOGIN --> CHECKOUT
    LOGIN --> REG
    REG --> LOGIN
    HOME --> LOGIN
    LOGIN --> MYORDERS
    LOGIN --> DASH
    PROFILE --> MYORDERS

    CHECKOUT --> PAY
    PAY --> MYDETAIL
    MYORDERS --> MYDETAIL
    MYDETAIL -. "未登录" .-> LOGIN

    ALOGIN --> DASH
    ALOGIN -. "非 ADMIN" .-> AFORBID
    DASH --> AORDERS
    DASH --> ARES
    DASH --> APRICE
    DASH --> ASKI
    DASH --> ALIFT
    DASH --> AMODEL
    DASH --> AASSET
    DASH --> AVERIFY
    DASH --> ASTAT
    AORDERS --> AORDERD
    ARES --> ACAL
    AASSET --> AMODEL
```

## 5. 状态渲染规则（前端唯一事实来源）

| 订单状态 | 前端展示文案 | 可用操作 | 依据 |
|---|---|---|---|
| `PENDING_PAYMENT` | 待支付（剩余 mm:ss） | 去支付、取消 | `OrderStatus` |
| `CONFIRMED` | 已确认 | 取消（全部订单项未履约）、查看核销码 | D-028 |
| `IN_USE` | 使用中 | 不可取消 | `ENUMS` 订单项聚合 |
| `COMPLETED` | 已完成 | 无 | — |
| `CANCELLED` | 已取消 | 无 | 终态 |
| `EXPIRED` | 已过期 | 无（不可支付） | `ORDER_EXPIRED` |

订单项状态与订单状态**分别渲染**：整单 `IN_USE` 只表示至少一项在使用中，未履约项仍可显示 `CONFIRMED`。

## 6. 幂等键的产生与生命周期

```mermaid
stateDiagram-v2
    [*] --> Generated: 用户点击提交
    Generated --> InFlight: 发送请求
    InFlight --> Success: 2xx, 清除键
    InFlight --> Retryable: 网络异常 / 5xx, 保留键
    Retryable --> InFlight: 用户重试(同一键)
    InFlight --> Rejected: 4xx 业务错误, 清除键
    Success --> [*]
    Rejected --> [*]
```

规则：

- 创建订单键作用域 `(user, key)`；支付键作用域 `(order, key)`；核销键作用域 `(admin, key)`。
- **PRICE_CHANGED 后必须换新键**：请求体已改变，同键会得到 `IDEMPOTENCY_CONFLICT`。
- 支付失败（`FAILURE`）后重试必须换新键。
- 取消订单可复用同一键（请求语义未变），重放返回同一结果。
