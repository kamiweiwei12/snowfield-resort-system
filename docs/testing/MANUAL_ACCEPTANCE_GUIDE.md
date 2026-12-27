# 雪野营地人工验收手册

> 适用基线：2026-12-03 `develop` 集成结果。建议在合并后的 `main` 上执行。
> 原则：只在本机 `snowfield_test` 操作；所有支付均为模拟支付；不要使用真实密码、真实手机号或真实支付资料。

## 1. 先确认验收边界

| 范围 | 当前状态 | 推荐检查方式 |
|---|---|---|
| 注册、登录、会话恢复、权限路由 | 已接真实接口 | 浏览器手工检查 |
| 住宿搜索、详情、逐日报价、购物车、结算、创建订单 | 已接真实接口 | 浏览器手工检查 |
| 模拟支付失败/成功、我的订单、详情、取消 | 已接真实接口 | 浏览器手工检查 |
| 空状态、网络错误、403、404、移动端 | 已实现 | 浏览器手工检查 |
| 滑雪票/课程、缆车、装备客户页面 | 已接入，浏览器验收待完成 | Swagger + PostgreSQL集成测试 |
| 核销工作台、装备管理 | 前端仍为占位页或受契约缺口阻塞 | 只检查权限路由；业务用Swagger/集成测试 |
| 套餐成交 | 未实现 | 不应验收为通过 |

若页面明确显示“后续任务”“接口待补”或“当前不制作假数据”，这是当前范围声明，不是运行故障。

## 2. 准备干净的本地环境

要求：Git、Java 21、Node.js 24、npm、Docker Desktop。

```powershell
git fetch origin
git switch main
git pull --ff-only origin main

Copy-Item .env.example .env
```

打开 `.env`，至少替换：

- `POSTGRES_PASSWORD`：本机数据库密码。
- `SNOWFIELD_JWT_SECRET`：至少32字节的随机字符串。
- `SNOWFIELD_OPENAPI_ENABLED=true`：只用于本地Swagger验收。
- `POSTGRES_PORT`：先用下面的命令检查Windows排除端口；若5433落在排除区间，本机改为未被排除且未监听的端口。本机已确认5433位于`5433–5532`，可使用5533。

```powershell
netsh interface ipv4 show excludedportrange protocol=tcp
```

启动数据库并创建隔离测试库：

```powershell
docker compose up -d db
docker ps --filter name=snowfield-db
powershell.exe -NoProfile -ExecutionPolicy Bypass -File scripts/test-db-init.ps1
```

只有`docker compose up -d db`成功后，`docker ps`才会显示实际映射；启动失败时空结果不能证明5433可用。从成功输出记录宿主机端口：通常是5433；本机设置后应显示`0.0.0.0:5533->5432`，后续统一使用5533。

## 3. 启动后端

新开一个PowerShell窗口，在仓库根目录执行；将端口和密码替换成自己的值：

```powershell
$env:SNOWFIELD_DB_URL = "jdbc:postgresql://127.0.0.1:<上一步确认的宿主机端口>/snowfield_test"
$env:SNOWFIELD_DB_USER = "snowfield"
$env:SNOWFIELD_DB_PASSWORD = "<你的本机数据库密码>"
$env:SNOWFIELD_JWT_SECRET = "<至少32字节的随机字符串>"
$env:SNOWFIELD_CORS_ALLOWED_ORIGIN = "http://localhost:5173"
$env:SNOWFIELD_OPENAPI_ENABLED = "true"

Push-Location backend
.\mvnw.cmd spring-boot:run
```

看到应用启动后检查：

- 健康接口：<http://localhost:8080/api/v1/health>
- Swagger：<http://localhost:8080/swagger-ui/index.html>
- 后端日志应显示Flyway schema为v11，不应出现密码或JWT正文。

## 4. 写入可丢弃的住宿目录数据

后端首次启动完成 V1→V11 迁移后，在仓库根目录的 PowerShell 窗口执行。脚本会重置已有测试数据，保留验收现场时请勿重跑。用 cmd.exe 的输入重定向直接传递 UTF-8 字节，避免 Windows PowerShell 5.1 文本管道转码。

```powershell
cmd.exe /d /c "docker exec -i -e PGCLIENTENCODING=UTF8 snowfield-db psql -X -v ON_ERROR_STOP=1 -U snowfield -d snowfield_test < .\scripts\jmeter\create-order-fixture-setup.sql"
if ($LASTEXITCODE -ne 0) { throw 'Fixture setup failed' }
docker exec snowfield-db psql -X -U snowfield -d snowfield_test -c "SELECT name FROM resource_unit WHERE code='PERF_HTTP_CREATE_UNIT';"
```

该 fixture 只允许写入 `snowfield_test`，会建立一个营地、一种木屋类型和一间木屋。核对名称为「创建订单压测木屋」再开始验收。可验收日期为 2027-12-20 至 2027-12-21，基础价 1280.00 元。

## 5. 启动前端

再开一个PowerShell窗口：

```powershell
npm --prefix frontend install
npm --prefix frontend run dev -- --host 127.0.0.1 --port 5173
```

访问 <http://localhost:5173>。浏览器开发者工具保持打开，验收期间记录Console错误和失败的Network请求。

## 6. 顾客端逐项点击验收

### A. 匿名与认证

1. 未登录访问 `/me/orders`，应跳转到带`returnTo`的登录页。
2. 打开 `/register`，用一次性邮箱注册，例如`manual-20261203@example.com`。
3. 检查空邮箱、错误邮箱、短密码、两次密码不一致时前端阻止提交。
4. 注册成功后应进入“我的订单”，显示0笔和“还没有订单”。
5. 退出后用错误密码登录，应显示凭证错误且不会进入系统。
6. 用正确密码登录并刷新页面，应恢复会话。
7. CUSTOMER访问`/admin`或使用管理员登录页，应被拒绝或进入403，不得看到管理内容。

### B. 住宿搜索与报价

1. 打开`/stay`。
2. 营地选择“创建订单压测营地”，再选择过夜、2027-12-20至2027-12-21、2人。
3. 应看到“创建订单压测木屋”，容量4人，基础价1280.00元。
4. 点击“查看报价”，检查资源名称、人数、入住/退房时间、总额和逐日价格说明。
5. 修改为超过容量的人数，应得到空结果或明确业务错误，不能继续下单。
6. 点击“加入订单”，进入结算页；核对金额、联系人和备注字段。

### C. 创建订单与模拟支付

1. 提交结算，必须由后端重新报价并创建待支付订单。
2. 支付页必须明确写明“仅模拟支付”，不得要求银行卡资料。
3. 先点击“模拟支付失败”：应显示失败，订单仍为待支付。
4. 再点击“模拟支付成功”：应显示订单已确认；纯住宿订单应说明没有票务核销码。
5. 刷新支付页，订单仍应为已确认，不得重复生成成功支付。

### D. 我的订单与详情

1. 打开`/me/orders`，检查订单号、状态、金额、下单时间。
2. 输入不存在的订单号，当前页应显示“没有匹配订单”；清空后恢复。
3. 切换状态筛选，确认页面明确写着“筛选仅作用于当前页”。
4. 打开详情，检查住宿项目、人数、时间、价格解释、联系人、电话和总额。
5. 点击打印，浏览器应打开打印预览。

### E. 取消与释放

1. 在详情点击“取消订单”，先检查二次确认文案，点击“保留订单”应无写入。
2. 再次打开并点击“确认取消订单”。已确认订单应显示模拟退款说明；待支付订单应说明没有扣款。
3. 返回订单列表，状态应为“已取消”。
4. 重新搜索同一日期，已释放的住宿应再次可用。

### F. 状态页与响应式

1. 新注册另一个用户，`/me/orders`应显示完整空状态。
2. 暂停后端，刷新订单页，应显示网络错误和重试按钮；重启后端再点击重试。
3. 访问`/not-a-real-route`，应显示404。
4. 浏览器切换到390×844，检查住宿列表、支付、订单列表和详情：不能横向溢出，按钮可点击，订单号可换行。
5. Console 异常按 §10 判定，warning 记录原文。

## 7. 管理员身份与管理端边界

先用浏览器注册一个专用账户，再在`snowfield_test`授予ADMIN角色：

```powershell
docker exec snowfield-db psql -X -U snowfield -d snowfield_test -c `
  "INSERT INTO user_role (user_id, role_id) SELECT u.user_id, r.role_id FROM app_user u CROSS JOIN role r WHERE u.email='manual-admin@example.com' AND r.code='ADMIN' ON CONFLICT DO NOTHING;"
```

退出原会话后从`/admin/login`登录：

1. ADMIN应能进入`/admin`和管理端导航。
2. 仪表盘与统计共用 §7.2 看板。冬季容量、装备管理和核销仍是占位。订单、资源、价格按下方 D-031 步骤核对。
3. 占位页必须明确说明缺少的DTO/契约或后续任务；不要把占位页记为完整管理功能通过。
4. CUSTOMER再次访问这些路由必须被拒绝。

### 7.1 D-031 住宿管理（仅使用隔离验收数据）

1. 顾客预订未来木屋并模拟支付，记录订单号、营地、日期和金额。另开独立浏览器会话登录管理员。
2. 在 /admin/orders 按完整订单号和状态查询，错误订单号应为空。核对详情与金额，管理员没有代付按钮。若含装备，核对租期、押金和资产编号。
3. 在 /admin/resources 选择同一营地，进入木屋日历，切换到预订月份，核对占用及关联订单。停用或维修应被拒绝。空白日期不代表一定开放。
4. 在 /admin/price-rules 为测试房型、模式和入住日新增更高优先级固定价规则。再新增同范围同优先级规则，应提示冲突且无重复记录。编辑首次规则并核对原订单金额未变。
5. 取消这笔测试订单，核对日历已释放、顾客重新报价使用新价。仅在无其他占用的测试资源上验证维修时不可预订，最后恢复原状态并停用测试价格规则。
6. 用普通顾客访问管理页及管理 API，验证路由拒绝及 HTTP 403。分别记录实际结果。

### 7.2 D-030 全站运营看板

1. 仅在可丢弃环境操作。管理员进入 /admin 和 /admin/statistics，核对默认区间为北京时间今天及前 29 天，检查零订单日期与无分母的“—”。普通顾客应被拒绝。
2. 在 §7.1 下单前后分别刷新当天，核对订单量增加 1、首次成功支付实收增加成交金额。按支付日查询，取消退款后实收恢复，订单计数保留。不要把支付日与入住日混淆。
3. 选择 2027-12-20 至 21 核对住宿间夜。只计 20 日，取消后不再计入。供给按全站汇总。验证逆序、超过 366 天及重置。
4. 若有冬季数据，对照场次开始日预约和核销、跨日取还时长。记录空态、重试、窄屏及控制台，缺少数据的项目单列未验证。

### 7.3 D-032 冬季与混合订单

仅在完成 V1～V11 迁移的可丢弃 snowfield_test 导入一次。下面命令假设容器为 snowfield-db，先核对目标；如需保留原验收库，请改用独立容器并让后端指向该容器。样例只插入独立营地，重复导入会遇唯一约束并回滚，不使用 §9 清理。

```powershell
cmd.exe /d /c "docker exec -i -e PGCLIENTENCODING=UTF8 snowfield-db psql -X -v ON_ERROR_STOP=1 -U snowfield -d snowfield_test < scripts\demo\winter-checkout.sql"
if ($LASTEXITCODE -ne 0) { throw 'Winter fixture failed' }
```

1. /ski 选「雪松谷冬季营地」，日期 2027-12-20。全日雪票 100 元、双板入门课 200 元各一。重复点同一场次更新数量，最终保留一份。先核对无住宿结算为 300 元。
2. /ski/lifts 选北坡缆车 90 元，/ski/rental 选当天 09:00～17:00 双板套装一件，租金 100 元、押金 50 元。冬季小计 540 元。
3. /stay 加入同营地林间一号，12 月 20～21 日过夜两人，1,280 元。其他营地应被拒绝。核对 5 项合计 1,820 元，刷新后仍保留，登录回跳后提交。
4. 只产生一张订单，一次模拟支付成功。首次成功显示 3 枚核销码，禁止截图留存明文。详情确认装备租期和押金。取消后核对退款、容量及装备恢复，失效订单不展示可用码。
5. 另测无余量、失效项目移除、网络错误重试和价格变化后明确确认。未执行的场景单列。

### 7.4 装备管理与混单取还

1. 在隔离库用顾客、管理员两个会话，同营地购买雪票和装备并模拟支付。仅在首次成功页使用票码，禁止截图、记录明文码。
2. 在 /admin/equipment/rentals 输入不存在的单号应为空，完整单号应命中。提前取件受阻。到场后在 /admin/verify 核销雪票，订单进入使用中，不可退款。
3. 到达取件时间后重查单号，核对数量与资产再取件。批量装备仅正常归还。最后一项归还后主单已完成。用单件追踪型号另测报损归还，核对每件费用及维修记录，完成维修。
4. 从单件资产页手工登记维修，检查负费用、结束早于开始的提示。完成有效维修后按编码核对记录。写操作如遇断网，先重查再判断是否重试。
5. 窄屏无需横滑即可取件。复核空结果、断网重试、普通顾客访问禁止、键盘焦点。管理查询与写入仅限 ADMIN。

## 8. 后端功能亲自检查

先运行完整自动化门禁：

```powershell
Push-Location backend
.\mvnw.cmd -B test
.\mvnw.cmd -B -Pdb test
Pop-Location

npm --prefix frontend test
npm --prefix frontend run lint
npm --prefix frontend run build
```

预期基线：后端默认21/21、PostgreSQL 249/249、前端22/22，lint和build通过。若数量变化，以“0失败/0错误”和当前测试清单为准，不要只看旧数量。

Swagger中可进一步检查这些接口组：

- 公开：健康、营地、资源类型、住宿资源、可用性、报价、滑雪产品/场次、缆车时段、装备型号。
- CUSTOMER：当前用户、创建订单、我的订单、订单详情、模拟支付、取消。
- ADMIN：文本码核销、装备取件/归还、维修登记/完成。

认证接口登录响应中的access token可用于Swagger的Authorize。所有写请求都使用`snowfield_test`和可丢弃数据；带`Idempotency-Key`的动作应使用唯一测试键，并重复一次确认重放不会产生第二份副作用。

管理端冬季容量维护仍待接入。核销与装备管理见 §7.4。若要逐个手工构造数据，请以[API契约](../API_CONTRACT.md)和[测试证据](../audit/TEST_EVIDENCE.md)为准，不要凭页面猜字段。

## 9. 清理

只在明确不再保留验收数据后执行。先核对引用 fixture 的订单、占用和价格规则。取消订单、停用规则仍可能保留外键引用；若存在，暂停清理并确认处理范围。确认无阻塞后在仓库根目录执行：

```powershell
cmd.exe /d /c "docker exec -i -e PGCLIENTENCODING=UTF8 snowfield-db psql -X -v ON_ERROR_STOP=1 -U snowfield -d snowfield_test < .\scripts\jmeter\create-order-fixture-cleanup.sql"
if ($LASTEXITCODE -ne 0) { throw 'Fixture cleanup failed' }

docker compose stop db
```

cleanup输出的用户、资源和营地计数应为0。若因你手工创建的订单或外键导致清理失败，不要强删数据库；保留错误并先定位关联订单。

## 10. 验收记录模板

每项记录：

```text
功能：
时间：
URL/操作：
输入：仅记录非敏感测试数据
预期：
实际：
状态：PASS / FAIL / NOT RUN / UNVERIFIED
截图或Network响应：
Console错误：
备注：
```

以下情况必须记为 FAIL 或未完成：页面白屏、未捕获的 JavaScript 异常、非预期 Console error、请求 5xx、越权访问成功、重复支付或取消产生重复记录、金额与服务端不一致、取消后未释放占用、占位页被误写成完整功能。

逐条核对 Console 与 Network，保留原始计数。

- 预设反向用例中，只有请求、HTTP 状态、契约错误码、页面反馈（如适用）和数据副作用均符合预期时，浏览器自动生成的网络 4xx 日志才可记为预期拒绝。记录用例、路径、状态和次数，不因此判 FAIL。
- 独立工具误探单列为测试操作错误，说明来源与影响，不计作通过用例。若实际页面发起错误请求，按产品异常处理。来源或影响无法核实记 UNVERIFIED。

## D-037 住滑套餐与多日优惠复测

用隔离演示库和两个独立浏览器会话。以下金额对应 2026-12-26 的演示数据，需确保日期仍在未来、场次未开始且有余量。若换日期，依当天价格重新计算。按上节保留控制台和网络计数，不记录口令、令牌和核销码内容。

1. 管理员在「价格管理 → 住滑套餐」将双人住滑的减免比例从 10 改成 18。顾客选 2026-12-27 到店的一晚木屋和双人日票，原价 1848 元，减免 332.64 元。
2. 同一营地再选 2027-01-08 至 11 日的 2 号资源和 2026-12-28 至 30 日每天一张同款日票。住宿单晚分别为 280、322、322 元，连住合计 831.60 元。三张日票合计 507.60 元。整单优惠前 3336 元，省 481.44 元，应付 2854.56 元。
3. 顾客提交后、付款前，管理员将套餐改为省 12% 并下架。原单仍应按 2854.56 元模拟支付。取消后核对退款、核销码失效、住宿释放及场次余量恢复。新查询不再展示下架套餐。
4. 重新上架并设为省 18%。另一个购物车仅加入相同套餐，进入结算后、提交前改为省 12%。首次提交应收到 409 PRICE_CHANGED，不应新建订单。确认 1626.24 元后重新提交。
5. 点击模拟支付失败，订单应仍待支付。再模拟成功并取消。应保留一次失败记录，只有成功款项转为已退款。恢复原设置并清理测试副本。

### D-038 · 前台办理验收
1. 隔离环境模拟支付一笔住宿订单。管理员进入订单管理，按完整单号或今日待入住找到订单，点击查看并办理。提前不得入住，日间项目显示入场和离场。
2. 在有效时段核实房间、人数和联系人，再确认办理。顾客详情应显示入住中且不可整单退款，当前在住可查，房态日历显示在住。多间分别操作，同一笔订单在每个筛选内至多一行。
3. 到期日在今日的在住项可从今日待退房查找。核对装备提醒，退房后房态不再展示有效占用。剩余未履约项继续使用，全部完成才结束主单。逾期可在当前在住办理，前客未退房不得再次入住同一房间。
4. 重复操作应只保留一次转换。网络失败时刷新状态再处理。订单详情显示下单时价格，提前离店不自动退款。
