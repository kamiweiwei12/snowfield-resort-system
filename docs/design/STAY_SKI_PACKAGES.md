# D-035 双人住滑套餐

2026-12-25 · PKG-01 · ACCEPTED · v1.0-rc

负责人确认采用方案 A，原提案见 b6cbf27，现行接口以 API_CONTRACT 为准。依据为[阶段二确认第 3 项](../PHASE2_CONFIRMATIONS.md)、[统一订单约束](../DATABASE_CONTRACT.md)、[请求结构](../API_CONTRACT.md)及[冻结记录](../CONTRACT_FREEZE.md)。沿用现有价格、库存、订单和模拟支付体系。

## 顾客如何预订

从住宿详情或冬季入口选择套餐、到店日和一间符合要求的木屋，自动填入双人和离店日。按床位、场次余量和装备可用性展示选项。拆开展示逐晚原价、票或课程、租金、优惠、押金与最终应付，可继续加购其他单品。无可选场次时保留日期供调整。手机单列，键盘可完成选择，改条件时清除过期报价，重报成功前禁用结算。

| 套餐 | 木屋 | 同一场次的双人权益 | 装备 | 优惠率 | 平日应付，含押金 |
|---|---|---|---|---:|---:|
| 双人住滑 | 1 晚 | 2 张日票 | 无 | 10% | 1490.40 |
| 双人两晚住滑 | 2 晚 | 2 张日票，共滑一天 | 2 套 | 15% | 2765.60 |
| 双人入门课 | 1 晚 | 2 个课程名额，不含另购日票 | 2 套 | 12% | 2085.28 |

以上为计算样例。预览 main 的木屋平日基价 1280 元，日票 188 元，课程 388 元，装备每套租金 100 元、押金 50 元。未核实任一具体日期的全套余量，不承诺可售。

## 日期和目录

- V12 新增 package_offer.stay_nights integer，允许 NULL 或正数。旧目录保留 NULL，不自动上架。首批仅发布配置了上述晚数和组件的启用套餐。备选为仅开放固定一晚住滑，无表变更。禁止将两晚写为两间，或从商品名解析时长。
- 时区 Asia/Shanghai。一个套餐实例包含一间 OVERNIGHT 木屋，入住两人，入住日到离店日的日期差必须等于目录晚数。每个住宿服务日及活动日均须落在目录有效期内（含两端）。活动按到店日至离店日（含）任选一天，允许入住前或退房后参加当日活动。装备租期与所选场次起止相同，保留现有未来时段、库存和资产校验。
- pricing 持有目录。开放公共 GET /api/v1/packages?campgroundId=…&arrivalDate=…&page=0&size=20，标准分页。返回字符串 id、campgroundId、code、name、description、stayNights、pricingMode、pricingValue、validFrom、validTo、components。组件含字符串 id、itemType、quantity 及唯一目标 resourceTypeId / skiProductId / equipmentModelId。首批不含缆车，目录可见不保证仍有库存。

## 报价与统一订单

1. 沿用 POST /api/v1/quotes 和 POST /api/v1/orders 的 PackageSelection。packageOfferId 指向目录，components 每行提交 packageComponentId、itemType、quantity 及契约指定的互斥目标信息。客户端不得指定折扣、成交价或具体装备资产。单选数组仅传套餐外项目。
2. 两接口共用服务端展开与校验。逐实例校验同营地、组件归属、目标产品、数量、资源类型、服务日期和租期。首批套餐同一组件的数量由同一场次或型号满足。展开后仍执行既有资源、场次、时段、型号去重规则。无效结构 400 VALIDATION_FAILED，停售、缺件或不符合目录 422 PACKAGE_NOT_AVAILABLE，库存和价格冲突保留原 409。
3. 保留 QuoteResponse.items 为住宿行，补充 packages[] 和 winterItems[]，按 packageIndex 归组，单选无索引。套餐摘要含 packageOfferId、name、subtotalBeforeDiscount（含押金）、depositAmount、discountAmount、payableAmount。totalAmount 覆盖全单。无套餐旧请求保持原语义。订单详情 packages[] 来自 order_package，明细通过 orderPackageId 关联，读取历史无需查询现价。
4. 每晚先走现有单条最高优先级价格规则。首批采用 DISCOUNT_RATE，0.10 表示减 10%。每个套餐以含押金小计减去押金为优惠基数，乘优惠率后 HALF_UP 至分。按各行可优惠金额比例分摊到分，先向下取整，余分按小数余数降序、同余按组件 ID 和行序分配，基数为零时全部为零。分摊写入 price_explanation，只作说明。全单金额等于明细小计之和减各套餐优惠一次，单选与押金不打折。D-036 后续单独决策。
5. 报价不锁库存。下单先沿用幂等重放，再按目录 ID 顺序锁定并校验目录与组件，按原顺序锁房源、场次、缆车与装备。重算 expectedTotal 不符返回 409 PRICE_CHANGED 和新报价。单事务依次写 customer_order、order_package、关联明细、逐日快照和各类占用，任意失败全部回滚。整单模拟支付、取消、过期和退款沿用既有状态机。

## 验收与回退

- 校验上表三笔金额。周末一晚木屋 1472 元加两张日票，九折后 1663.20 元。额外单品原价 100 元时应付 1763.20 元。两晚组合押金 100 元全额计入。
- 校验跨月与离店日活动、重复房源、跨营地、错票种、少一件装备、超晚、过期目录、押金与分摊尾差。空库从 V1 迁移，并验证旧目录 NULL 和非法晚数。
- PostgreSQL 并发争抢最后一间房、最后两个名额或装备。校验失败订单无残留、幂等重试无重复、目录变价后历史快照不变、整单取消释放与退款。
- 旧客户端仍可单买。先后端再前端。回退时先关闭入口并停用新目录，保留已售快照与可读取历史的服务版本，不删成交数据，不改旧迁移。

## 契约检查清单

审批后按下表同步，[任务板](../TEAM_TASK_BOARD.md)记录验收进度。

| 消费者 | 同步内容 |
|---|---|
| DATABASE_CONTRACT | 记录晚数、空值、约束、优惠分摊 |
| API_CONTRACT | 同步目录、混购报价、订单详情、错误码与 DTO、OpenAPI、TypeScript |
| ENUMS | 沿用现有订单项类型及状态，无新增状态。补录 V4 定价模式语义 |
| design/BUSINESS_FLOWS | 补目录校验、统一锁序和回滚 |
| design/DATABASE_DESIGN | 同步晚数属性，ER 关系和候选码不变 |
| CONTRACT_FREEZE | 保留 v1.0-rc，按实际实现追加启用范围 |
| REQUIREMENTS | 增补三套餐及混购、押金、失败验收 |
| TEAM_TASK_BOARD | 按验证结果更新 PKG-01，不提前标为完成 |
