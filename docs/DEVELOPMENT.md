# 开发计划、环境与风险

## 当前仓库状态（2026-12-23 更新）

- **2026-12-23 发布闭环**：版本 PR #20 已由协作者 `Janovo2117` 独立 Approve 后合并到 `main`（合并提交 `e190dc2`，评审提交 `ad5b686`，review id `6474294277`，2026-12-23T06:19:24Z）。合并后在 `main@e190dc2` 重跑：后端默认 21/21、真实 PostgreSQL 249/249、前端 22/22、lint 0 error、build PASS（TE-20261223-02，原始日志 `docs/testing/results/2026-12-23/`）。

- 前端设计已于 2026-12-02 经用户授权完成统一：`docs/design/FRONTEND_DESIGN.md` 及 `docs/design/frontend/` 七份附录是唯一实施基线；`FRONTEND_DESIGN_PROPOSAL.md` 与 `FRONTEND_DESIGN_RESEARCH.md` 保留为 `REFERENCE ONLY`。设计 PR #12 已按明确授权合入 `develop`（`33f29d2`），`feature/frontend` 从该提交派生并完成 INF-05 工程地基；不得把基础占位页写成预订或管理业务已完成。
- 代码核对确认后端已实现 23 个端点；前端可交付性缺口 F-01~F-13 已登记于 `docs/audit/ISSUES.md`，其中 F-02/F-03/F-04/F-06 为 P1 级阻塞，F-13 记录装备公共查询参数未写入 API 契约；**未修改任何公共契约**。

- 公共契约仍是`v1.0-rc`；D-007~D-028已关闭已知认证、住宿、冬季活动、核销与装备语义缺口。套餐、统计和前端业务页面尚未完成，暂不升级正式冻结版。
- 后端堆叠链已集成到 `develop`：公共契约PR #2合并为`bac23f8`，最终集成PR #3合并为`157ac11`；#4因head已随#3进入develop被GitHub标记MERGED，#5~#9在逐一确认head均为develop祖先后关闭为superseded。全链无独立Review或CI，合并后默认21/21、真实PostgreSQL 249/249通过（TE-20261201-15）。
- 数据库已实现V1~V10（V9核销failure_code；V10装备地基与package_component补建）；专用空库V1→V10已验证。P0-A、冬季匿名查询、统一滑雪/缆车/装备下单事务、文本核销与装备履约闭环已接入；D-028修复后真实PostgreSQL全量249/249通过（TE-20261201-14）。
- BK-01/BK-02及统一订单HTTP已闭环：住宿、滑雪、缆车、装备可单独或混合创建，服务端重算价格，容量/库存行锁防超卖，取消/过期精确释放；只有套餐数组仍在写库前拒绝。
- `frontend/` 已完成 INF-05/INF-06 与 UI-01；UI-02 已贯通住宿目录、可用性/详情/报价、购物车、登录回跳、创建订单和模拟支付。UI-03 用户侧已接入我的订单分页、当前页筛选、详情、价格说明、支付回跳、取消与核销信息边界；2026-12-03 使用一次性待支付订单完成最终取消，页面与数据库同时确认订单/明细`CANCELLED`、住宿`RELEASED`，并验证完整无订单态和API错误态。Node测试22/22、lint/build、后端默认21/21及真实PostgreSQL 249/249均复跑通过（TE-20261203-01）。管理房态/价格、UI-02住宿搜索冲突/完整四态及票务核销码浏览器分支仍未完成，UI-02/UI-03保持IN_PROGRESS。
- 默认测试保持无数据库构建：21 个单元/架构/安全配置测试通过；数据库上下文门禁仅在 `-Pdb` 运行，并已实测定时过期与占用释放（TE-20261128-09）。
- PERF-01 已建立SQL规模矩阵、80%热点资源偏斜场景、健康/支付/创建订单HTTP JMeter：创建订单同键并发重放以100线程×10次完成1,000样本、0错误，响应1×201+999×200，数据库副作用保持1订单/1明细/1住宿占用，原始JTL与摘要已归档（TE-20261203-03）。结果均为本机短时合成基线，不代表生产SLA；长稳态、资源监控与优化前后对照仍待后续。

## S2 数据库环境（已验证）

仓库默认把容器映射到 **5433**。当前 Windows 主机的系统排除端口区间包含 **5433–5532**，因此本机 `.env` 必须在启动 Compose 前设置 `POSTGRES_PORT=5533`，实际映射为 **5533 → 5432**。可用 `netsh interface ipv4 show excludedportrange protocol=tcp` 检查排除区间；Compose 成功后再以 `docker ps` 确认映射，并显式设置 `SNOWFIELD_TEST_DB_URL=jdbc:postgresql://127.0.0.1:<实际端口>/snowfield_test`。不要把当前机器的5533写成跨环境固定值。

```powershell
# 1. 准备环境变量（首次）
Copy-Item .env.example .env

# 启动后端前必须在当前终端/IDE注入真实值；不要把真实密钥提交到 .env.example。
$env:SNOWFIELD_DB_PASSWORD = "<local-db-password>"
$env:SNOWFIELD_JWT_SECRET = "<at-least-32-random-bytes>"
# 仅在受控本地环境需要接口文档时开启；部署默认 false。
$env:SNOWFIELD_OPENAPI_ENABLED = "true"

# 2. 检查Windows排除端口；当前主机的.env使用POSTGRES_PORT=5533
netsh interface ipv4 show excludedportrange protocol=tcp

# 3. 启动数据库（跨环境默认5433；当前主机映射5533 -> 容器5432）
docker compose up -d db

# 4. 创建隔离测试库 snowfield_test（幂等）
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

1. P0-A后端HTTP已经闭环并通过真实PostgreSQL回归。
2. V7/V8数据库与公共查询完成后，继续按SKI/LIFT下单取消 → VER核销 → EQ → 套餐/价格日历 → Dashboard顺序实现P0-B/P1，全部复用统一订单和库存流水。
3. 后端完成后向用户提交前端建议和参考网站；前端开工前先确认信息架构、核心页面交互流程和视觉方向。
4. 确认后再从最新可集成基线创建`feature/frontend`，初始化冻结技术栈并进行真实接口联调。
5. 继续完成长稳态/资源监控、干净环境重装、报告截图和演示证据；创建订单JMeter短时基线已完成。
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
- `Janovo2117`：仓库协作者；2026-12-23 已独立 Approve PR #20 并提交 PR #24（缺参校验修复，未合并）。Review/提交仍为可选，不是阻塞性前置条件。
- 集成：项目内部与 GitHub `develop` 均不再要求队友批准；负责人仍通过 feature PR 集成，保留管理员保护、禁止强推/删除和完整测试证据。
