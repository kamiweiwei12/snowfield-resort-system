# 开发计划、环境与风险

## 当前仓库状态（2026-12-01 更新）

- 公共契约仍是 `v1.0-rc`，但项目负责人已授权按当前基线独立实施；R5-04/R6-08 已由 D-007/D-008 关闭，R6-11 仍需负责人裁定，因此尚不能称为无缺口正式冻结。2026-12-01 已将 `develop` 的必需批准数从1调整为0，独立第二人 Review 不再是平台或项目门禁；PR仍须负责人自审、测试和文档闭环。
- 后端 S1/S2 及当前住宿/支付/安全已按历史提交拆为 7 层堆叠 PR：#4 基础架构 → #5 数据库/HTTP基础设施 → #6 V4/V5 schema → #7 创建订单 → #8 支付/取消/过期 → #9 JWT/部署安全 → #3 HTTP边界/性能；#4 已请求 `Janovo2117` 按顺序 review，尚未集成到 `develop`。
- 数据库已实现 V1~V5；Spring Security/JWT 边界、Swagger/OpenAPI Bearer 声明和模拟支付 HTTP 入口已接入；支付幂等键、协议错误、错误方法及不接受JSON的内容协商均有写库前HTTP门禁；未显式白名单路由默认需认证，安全响应头与HSTS secure/HTTP分支已有过滤链验证，Swagger/OpenAPI部署默认关闭；真实 PostgreSQL `-Pdb` 回归175个测试通过（TE-20261201-04）。
- BK-02 application 生命周期已完成，支付 HTTP 已验证从 JWT `sub` 获取用户并执行对象所有权/幂等检查；注册/登录、当前用户、创建/查询/取消订单 HTTP 因 DTO 契约不完整暂缓（R6-11）。BK-01 已接入维修与 D-008 开放规则阻断；独立可用性查询仍未实现。
- 前端工程尚未创建；INF-05 及后续全部前端、滑雪/缆车、装备任务由朱承威接管。Issue #10 已从 `Janovo2117` 改派给 `kamiweiwei12` 并留下方案变更评论；仍为 OPEN，不能写成已开工或完成。
- 默认测试保持无数据库构建：21 个单元/架构/安全配置测试通过；数据库上下文门禁仅在 `-Pdb` 运行，并已实测定时过期与占用释放（TE-20261128-09）。
- PERF-01 已建立SQL规模矩阵、80% 占用集中到单一热点资源的偏斜数据场景、健康HTTP基线和支付数据库业务JMeter场景：偏斜场景在1万条占用下仍命中住宿 GiST，完整 psql 输出已入库；同键成功重放、同键失败重放及失败后新键成功重试均以100线程/1000请求验证为0错误，最终支付和订单三层状态符合幂等契约（TE-20261128-12、TE-20261129-01/02/03/04）。结果均为本机短时合成基线，不代表生产SLA；代表性JTL摘要、预订创建HTTP、长稳态、资源监控与优化前后对照仍待后续。

## S2 数据库环境（已验证）

本机开发环境事实：本机已运行原生 `postgresql-x64-18` 服务占用 `0.0.0.0:5432`，因此项目容器的默认端口是 **5433**。

```powershell
# 1. 准备环境变量（首次）
Copy-Item .env.example .env

# 启动后端前必须在当前终端/IDE注入真实值；不要把真实密钥提交到 .env.example。
$env:SNOWFIELD_DB_PASSWORD = "<local-db-password>"
$env:SNOWFIELD_JWT_SECRET = "<at-least-32-random-bytes>"
# 仅在受控本地环境需要接口文档时开启；部署默认 false。
$env:SNOWFIELD_OPENAPI_ENABLED = "true"

# 2. 启动数据库（映射 5433 -> 容器 5432）
docker compose up -d db

# 3. 创建隔离测试库 snowfield_test（幂等）
powershell.exe -NoProfile -ExecutionPolicy Bypass -File scripts/test-db-init.ps1

# 可回滚的执行计划基线；scale 默认10000，可改为1000/50000等不小于2的整数
Get-Content -Raw scripts/perf-baseline.sql |
  docker exec -i snowfield-db psql -X -U snowfield -d snowfield_test -v scale=10000

# 后端已在目标端口启动后运行；JMeter二进制不入库，必须从Apache下载并校验签名/哈希
$jmeterResults = Join-Path $env:TEMP ("snowfield-jmeter-health-" + (Get-Date -Format "yyyyMMdd-HHmmss"))
.\scripts\run-jmeter-health.ps1 `
  -JMeterHome "<path-to-apache-jmeter-5.6.3>" `
  -Threads 200 -RampSeconds 1 -Loops 20 `
  -ResultsDirectory $jmeterResults

# 支付幂等场景需要先在snowfield_test执行专用setup，并通过进程环境提供短期CUSTOMER JWT；
# runner不会把令牌写入命令行、JMX、JTL或JMeter日志，结束后必须执行定向cleanup。
Get-Content -Raw .\scripts\jmeter\payment-fixture-setup.sql |
  docker exec -i snowfield-db psql -X -U snowfield -d snowfield_test
$env:SNOWFIELD_PERF_JWT = "<temporary-customer-jwt>"
$fixtureOrderId = 123 # 替换为setup输出的订单ID
.\scripts\run-jmeter-payment.ps1 `
  -JMeterHome "<path-to-apache-jmeter-5.6.3>" -OrderId $fixtureOrderId `
  -IdempotencyKey "payment-attempt-1" -DesiredOutcome "SUCCESS" `
  -Threads 100 -RampSeconds 1 -Loops 10 `
  -ResultsDirectory (Join-Path $env:TEMP ("snowfield-jmeter-payment-" + (Get-Date -Format "yyyyMMdd-HHmmss")))
Remove-Item Env:SNOWFIELD_PERF_JWT
Get-Content -Raw .\scripts\jmeter\payment-fixture-cleanup.sql |
  docker exec -i snowfield-db psql -X -U snowfield -d snowfield_test

# 4. 默认构建（不连数据库）
Push-Location backend
.\mvnw.cmd -B test

# 5. 数据库集成测试（必须显式 -Pdb）
.\mvnw.cmd -B -Pdb test
Pop-Location
```

- 开发库 `snowfield`、测试库 `snowfield_test` 分离，测试不得污染开发库。
- 密码只通过环境变量 `SNOWFIELD_DB_PASSWORD` 注入，不写入仓库。
- `SNOWFIELD_OPENAPI_ENABLED` 默认 `false`；只有受控本地开发需要 Swagger 时才设为 `true`。
- 测试库证据见 `docs/audit/TEST_EVIDENCE.md` TE-20261126-16。

## HTTPS 与反向代理边界

- Spring Security 按规范只在安全请求上写入 HSTS；当前测试证明过滤链对 secure request 返回一年 `max-age` 与 `includeSubDomains`，普通 HTTP 不返回该头。
- 当前仓库没有启用 `Forwarded`/`X-Forwarded-*` 信任。若以后由反向代理终止 TLS，必须先确定受信代理范围，并由最外层代理清除客户端自带的全部转发头，再选择 Boot 的转发头策略。
- 在真实域名、CA证书和代理配置落地前，TLS握手、证书链、代理清洗及外部HTTPS响应仍为 `NOT RUN`；过滤链测试不能替代生产部署验收。
- 依据：[Spring Security HSTS](https://docs.spring.io/spring-security/reference/features/exploits/headers.html)、[Spring Framework 转发头安全边界](https://docs.spring.io/spring/reference/web/webmvc/filters.html#filters-forwarded-headers)。

## 单人执行顺序（2026-12-01 起）

1. 先由负责人裁定 R6-11，补齐 Auth/User/Order/Cancel DTO；D-007价格通配与D-008开放规则已完成契约和真实PostgreSQL回归。
2. 完成 P0-A 后端 HTTP 闭环：注册/登录、当前用户、可用性/报价、创建/查询/取消订单，并补真实 PostgreSQL/API 测试。
3. 前端开工前先向用户确认信息架构、核心页面交互流程和视觉方向；确认后再从最新可集成基线创建 `feature/frontend`，初始化 React/Vite/TypeScript/Ant Design，按确认方案完成登录、住宿搜索、报价、下单和订单页真实联调。
4. 再按 SKI/LIFT/VER → EQ → Dashboard 的顺序实现 P0-B/P1，全部复用统一订单和库存流水。
5. 完成创建订单 JMeter、长稳态/资源监控、干净环境重装、报告和演示证据。
6. 每个单元继续走 feature PR、自审、测试和文档闭环；不得把无独立 Review 写成已独立审查。

## 里程碑

| 日期 | 目标 | 验收证据 |
|---|---|---|
| 11/25–11/30 | 第一阶段与契约冻结 | 文档审查、ER/流程确认 |
| 12/01–12/08 | P0-A 数据库与后端骨架 | 空库迁移、约束/事务测试 |
| 12/09–12/16 | 住宿预订闭环 | API集成、并发抢订 |
| 12/17–12/23 | P0-B 票务/缆车/装备 | 容量/库存并发测试 |
| 12/24–12/28 | 前端联调和管理端 | 真实API演示、响应式界面 |
| 12/29–12/31 | 性能与系统测试 | JMeter、EXPLAIN证据 |
| 01/01–01/02 | 报告、视频、重装验证 | 3000字报告、干净环境复现 |

## 测试命令（S2 起）

```powershell
Push-Location backend
.\mvnw.cmd -B test              # 单元 + 架构测试，不连数据库
.\mvnw.cmd -B -Pdb test         # 追加真实 PostgreSQL 集成测试（*IT）
Pop-Location
npm --prefix frontend run lint  # 前端工程建立后
docker compose up -d db
```

不得提前把尚未执行的命令写成已通过。

## 主要风险

1. **范围过大**：四季住宿+票务+缆车+装备可能导致每个模块只剩静态页面。用 P0-A 门禁保护评分主线。
2. **统一订单过度抽象**：万能明细表会弱化外键。采用订单主表 + 类型明确的业务占用表。
3. **并发超卖**：先查后写存在竞态。住宿用排斥约束，容量/批量库存用事务行锁，资产用排斥约束。
4. **价格不可追溯**：规则修改影响旧单。订单明细和价格分解保存快照。
5. **Flyway 冲突**：两人同时编号。实施版本占用与PR检查。
6. **时间语义**：入住/退房、日营和时区混乱。契约统一半开区间 `[start,end)` 和 `Asia/Shanghai` 业务时区。
7. **参考代码许可证**：Louez 为 AGPL-3.0 且部分图标另有许可；仅研究思想，不复制代码/资产。
8. **课程证据不足**：所有性能数值和并发结果必须来自本项目真实运行。

## 第二阶段首批具体任务

- 朱承威：独立完成数据库、后端、前端、滑雪/缆车、装备、测试、报告与集成。
- `Janovo2117`：仅保留名义协作者身份；可自愿 Review，但不分配阻塞性任务。
- 集成：项目内部与 GitHub `develop` 均不再要求队友批准；负责人仍通过 feature PR 集成，保留管理员保护、禁止强推/删除和完整测试证据。
