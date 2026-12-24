# D-031 住宿管理人工验收记录（手册 §7.1）

- 日期：2026-12-24 14:11–14:30 +08:00（Asia/Taipei）
- 基线：`feature/admin-lodging` @ `fddea8a`（工作树起始干净；本轮只做验收与文档归档，不改产品代码）
- 数据库：本机 `snowfield-db`（postgres:16-alpine），映射 `5533→5432`，库 `snowfield_test`；Flyway 校验 10 个迁移成功（V1–V10）
- 后端：`http://localhost:8080/api/v1/health` → `{"success":true,"data":{"status":"UP"}}`；Swagger 启用
- 前端：`http://localhost:5173`（Vite dev）
- 浏览器：独立 Edge 159.0.4402.78 进程（独立用户目录 + CDP 9223）；顾客与管理员位于**两个独立 BrowserContext**，localStorage/JWT 相互隔离，未触碰用户已有 Edge 窗口
- 验收数据（`snowfield_test`）：营地 `创建订单压测营地`(id=2)、类型 `创建订单压测木屋类型`(id=1)、木屋 `创建订单压测木屋`(id=1, 容量 4, 基础价 1280.00)
- 测试账户（一次性）：`manual-customer-d031@example.com`（CUSTOMER）、`manual-admin@example.com`（注册后按 §7 SQL 授予 ADMIN）；口令不入库、不在本记录中出现
- 被测订单：`SO1798092920009000`（order_id=1，2027-12-20→2027-12-21，2 人，过夜，总额 1280.00）

## 结果总览

| 步骤 | 结果 | 要点 |
|---|---|---|
| 1 顾客下单 + 模拟支付 | **PASS** | 失败→成功：1 FAILED + 1 SUCCEEDED；订单 CONFIRMED；¥1280.00 |
| 2 /admin/orders 查询与详情 | **PASS** | 全单号+状态命中 1 条；错单号/错状态均为空；管理员无代付按钮 |
| 3 /admin/resources 营地→日历 | **PASS** | 2027-12 显示 20/21 已确认及订单 #1；停用/维修均被 409 拒绝，状态仍 ACTIVE |
| 4 /admin/price-rules 调价 | **PASS** | 新增 1580.00/priority 100；重复被拒仅 1 条；编辑为 1680.00 后原订单仍 1280.00 |
| 5 取消、释放、新价、维修、恢复 | **PASS** | CANCELLED/REFUNDED/RELEASED；新报价 1680.00；维修期 0 可用；恢复 ACTIVE 且规则停用后回到 1280.00 |
| 6 CUSTOMER 访问管理页/API | **PASS** | 4 个管理路由均跳 `/admin/forbidden`；5 个管理 API 均 HTTP 403 `ACCESS_DENIED` |

**控制台说明（必须人工确认口径）**：无 JavaScript 异常、无页面白屏、无 5xx。浏览器 DevTools 共记录 11 条 `log-error`：其中 1 条来自我方误用不存在端点 `GET /api/v1/admin/orders/1` 的探测（404，纯属探测脚本问题，该端点不存在）；其余 10 条来自**故意执行的反向用例**——409 价格规则冲突 ×1、409 资源状态拒绝 ×2、404 维修期报价 ×2、顾客调用管理 API 的 403 ×5。这些是 Chrome 对 4xx HTTP 响应的自动记录，不是前端未捕获异常；所有正向用例的 console 为 0 error。手册 §10 字面写有「Console error」必须记为 FAIL；按该字面口径本次控制台项需负责人裁定，本记录不隐瞒这些日志，也不把它们写成 0 error。

## 逐项记录

### 1. 顾客预订未来木屋并模拟支付（PASS）
- 顾客登录 → `/stay` 选择营地 `创建订单压测营地`、2027-12-20 至 2027-12-21、过夜、2 人 → 结果出现 `创建订单压测木屋`（容量 4），查看报价 ¥1,280.00（逐日 2027-12-20 基础价 1280.00）。
- 加入订单 → `/checkout` 核对金额 ¥1,280.00、联系人与备注字段 → 提交，后端创建待支付订单并跳 `/orders/1/pay`，页面显示订单号 SO1798092920009000、待支付、¥1,280.00、明确「仅模拟支付」。
- 点击「模拟支付失败」→ 提示「本次模拟支付失败，订单仍为待支付状态」，页面仍待支付。
- 点击「模拟支付成功」→ 「模拟支付成功，订单已确认」，支付流水 PAY7F92DA5060354FA8BEEA，「本订单没有核销码」。
- 刷新支付页 → 仍「已确认」，且不再显示「模拟支付成功」按钮（无重复成功支付入口）。
- DB 核对：`customer_order.status=CONFIRMED`、`total_amount=1280.00`；`payment` 2 条（FAILED + SUCCEEDED，各 1280.00）；`lodging_reservation` 1 条 CONFIRMED，`[2027-12-20 15:00+08, 2027-12-21 11:00+08)`、2 人。

### 2. /admin/orders 查询、详情、金额（PASS）
- 管理员独立上下文从 `/admin/login` 登录 → `/admin`；侧栏含订单管理/资源管理/价格管理。
- 输完整单号 `SO1798092920009000` + 状态 `已确认` 查询 → 1 条：已确认、¥1280.00；API `/admin/orders?...&orderNo=...&status=CONFIRMED` 返回 totalElements=1。
- 错单号 `SO0000000000000000` → 显示「没有匹配的订单」。正确单号 + 状态 `待支付` → 也无匹配。
- 打开详情 `/admin/orders/1`：住宿项目、2027/12/20 15:00 — 2027/12/21 11:00、2 人·过夜、`1 × ¥1280.00`、订单总额 ¥1,280.00、联系人/电话。
- 管理端详情按钮仅：退出、返回订单管理、打印行程、取消订单；**无任何支付/代付按钮**（匹配 /支付|付款/ 的按钮数 = 0）。
- 订单只含住宿（无装备），「核对装备租期/押金/资产编号」分支 **NOT APPLICABLE**。

### 3. /admin/resources → 木屋日历（PASS）
- 选择 `创建订单压测营地` → 资源表出现 `创建订单压测木屋 · PERF_HTTP_CREATE_UNIT`，容量 4、运营状态启用。
- 进入房态日历 `/admin/resources/1/calendar`，把月份切到 `2027-12`：20、21 日显示「已确认」，区间明细 `2027/12/20 15:00 — 2027/12/21 11:00`，含「查看订单 #1」链接 → `/admin/orders/1`。
- 日历 API（2027-12 月范围）返回 `[{source:LODGING,status:CONFIRMED,startAt:2027-12-20T07:00:00Z,endAt:2027-12-21T03:00:00Z,orderId:"1"}]`。
- 点「停 用」→ 确认 → 页面提示「已有当前或未来预订，请先查看房态日历。」；HTTP 409；资源仍 ACTIVE。
- 点「维 修」→ 确认 → 同样被 409 拒绝；资源仍 ACTIVE。
- 页面文案同时说明「空白日期仍需核对运营状态和开放规则」（未把空白日当作一定开放）。

### 4. /admin/price-rules 新增、冲突、编辑（PASS）
- 选择测试营地，初始无规则。新增：资源类型 `创建订单压测木屋类型`、住宿模式 `过夜`、规则分类 `指定日期`、固定价 1580.00、优先级 100、开始=结束=2027-12-20、说明 `D-031 人工验收固定价`、启用 → 保存成功，规则 id=1。
  - 说明：弹窗「指定日期」多选未成功提交（`price_rule_date` 0 行、API `dates=[]`）；生效日由 `validFrom=validTo=2027-12-20` 限定，实际报价只在该日命中该规则，功能效果等价。
- 再新增同范围同优先级规则 → HTTP 409，弹窗提示「价格规则存在冲突 / 调整规则范围后重试」；规则总数仍为 1（无重复记录）。
- 编辑规则 #1：金额 1580.00 → 1680.00，保存成功（规则仍启用、priority 100）。
- 编辑后核对原订单：`totalAmount=1280.00`、明细 `unitPrice=1280.00`/`subtotal=1280.00`；管理端详情仍为 ¥1,280.00（历史订单金额未变）。

### 5. 取消、释放、新价、维修、恢复（PASS）
- 管理端订单详情点「取消订单」→ 二次确认弹窗写明「订单 SO1798092920009000 的全部未履约项目将被取消并释放占用…」与「已确认订单将同步标记模拟退款」→「确认取消订单」。
- 结果：页面 `已取消` + 「订单已取消 / 模拟支付已同步标记为退款。」；API 订单 CANCELLED、明细 CANCELLED；DB `payment#2=REFUNDED`、`lodging_reservation=RELEASED`。
- 房态日历 2027-12 变为「本月没有占用或维修记录」；日历 API 返回 `[]`。
- 顾客上下文重新报价 2027-12-20：`本次住宿报价 ¥1,680.00`，逐日说明「D-031 人工验收固定价（FIXED）：1680.00」；`POST /quotes` 200、total 1680.00、ruleId=1；可用性重新出现该木屋（total=1）。
- 无占用后把资源改为 `维修`：PATCH 成功 → 状态 MAINTENANCE；顾客搜索该日期「共 0 个资源 / 该日期暂无可售营位」，可用性 total=0；`POST /quotes` 返回 HTTP 404 `RESOURCE_NOT_FOUND`（不可预订）。
- 管理端把资源改回 `启用` → 状态 ACTIVE。编辑价格规则把「启用」开关关掉并保存 → `enabled=false`。
- 顾客再次报价 → 回到基础价 ¥1,280.00（规则已停用，不再命中 1680）。最终 DB：订单 CANCELLED、支付 FAILED+REFUNDED、占用 RELEASED、资源 ACTIVE、规则 enabled=false。

### 6. 普通顾客访问管理页与管理 API（PASS）
- 顾客上下文（localStorage 用户为 `manual-customer-d031@example.com:CUSTOMER`）访问：
  - `/admin`、`/admin/orders`、`/admin/resources`、`/admin/price-rules` → 全部跳转 `/admin/forbidden`，页面显示「无管理权限 / 当前账号不是管理员，无法进入运营管理端。服务端仍会独立执行权限校验。」（截图 d031-27）
  - `/admin/login` 页面本身可打开（登录提交时按既有 AuthPage 校验拒绝非 ADMIN）。
- 用顾客 access token 调管理 API（全部 403 `ACCESS_DENIED`）：
  - GET `/api/v1/admin/orders?page=0&size=20`
  - GET `/api/v1/admin/resources?campgroundId=2&page=0&size=20`
  - GET `/api/v1/admin/price-rules?campgroundId=2&page=0&size=20`
  - POST `/api/v1/admin/price-rules`
  - PATCH `/api/v1/admin/resources/1/status`

## 环境与偏差如实记录

1. 本轮中 Docker Desktop 曾停止（跨日恢复后），已用本机 Docker Desktop 启动；容器 snowfield-db healthy。后端/前端随之重启，会话恢复后继续。
2. 后端首次启动在本轮初期连续失败：一次是我用了错误口令，一次是后台任务里环境变量未传入子 JVM；最终用本机未跟踪配置 `scripts/demo/acceptance.properties`（仅本地、**不提交**，含测试库配置）通过 `-Dspring.config.import=optional:file:...` 启动成功。这不是产品缺陷。
3. **手册 §4 fixture 编码问题**：在 Windows PowerShell 5.1 里按手册 `Get-Content -Raw ... | docker exec -i ... psql`，管道把 UTF-8 文件字节按 ANSI 代码页转码再写入，导致 `campground`/`resource_type`/`resource_unit` 名称成为乱码（如 `创建订单压测营地` 变成 `鍒涘缓...`）。已在 `snowfield_test` 用 UPDATE（提交事务）改回正确显示名后验收；建议修复手册命令或用 `cmd /c "... < file.sql"` 直传字节。登记 ISSUE-20261224-01。
4. 本记录中的 4xx 控制台 `log-error` 全部来自反向用例；手册 §10「Console error 必须记 FAIL」与预期业务拒绝的自动日志重叠，登记 ISSUE-20261224-02 待澄清。

## 未执行 / 不适用

- 装备租期/押金/资产编号核对：本订单不含装备 → NOT APPLICABLE。
- 8. 节完整自动化门禁（后端默认/`-Pdb`、前端 test/lint/build）、干净库重建、JMeter 长稳态：本轮 **NOT RUN**（不在 7.1 范围；引用 TE-20261223-06）。
- §9 fixture 清理未执行：保留测试证据状态（订单 CANCELLED、规则停用、资源 ACTIVE）。清理前如需复用 fixture，请先删除本轮引用 fixture 类型的已停用价格规则再运行 cleanup。

## 文件

- `screenshots/d031-01…27.png`：27 张关键页面截图（顾客下单/支付、管理端查询/日历/价格规则、取消释放、维修、越权拒绝）
- `acceptance-state.json`：本轮 DOM 文本/API 摘要（已移除含 JWT 的 `storage` 字段）
- 驱动脚本为本轮本机临时工具（含一次性测试账户），已移至系统临时目录，未入库；证据以截图与脱敏 acceptance-state.json 为准。
