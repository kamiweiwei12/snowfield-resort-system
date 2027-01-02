# 单人主责任务板

状态说明：`DONE`、`IN_REVIEW`、`IN_PROGRESS`、`BLOCKED`、`TODO`、`CANCELLED`。自 2026-12-01 起，朱承威为执行负责人，袁顺熙（`Janovo2117`）为仓库协作者；2026-12-23 已独立 Approve PR #20 并提交 PR #24，Review 仍非阻塞性前置条件。`IN_REVIEW` 指负责人自审/证据检查；只有记录 reviewer、提交 SHA、时间的真实协作者审核才能写成独立 Review。

| ID | 任务 | 优先级 | 依赖 | 推荐角色 | 当前负责人 | 状态 | 验收标准 |
|---|---|---|---|---|---|---|---|
| GOV-01 | 第一阶段需求/架构/ER/契约草案 | P0 | 无 | 负责人 | 朱承威 | DONE | 文档、参考研究和两次基线提交存在 |
| GOV-02 | GitHub远端接入与main/develop发布 | P0 | GOV-01 | 负责人 | 朱承威 | DONE | 本地分支跟踪远端且提交SHA一致 |
| GOV-03 | 确认18项决策 | P0 | GOV-01 | 负责人 | 朱承威 | DONE | 用户集中确认，记录选择和理由 |
| GOV-04 | 冻结DB/API/ENUM v1 | P0 | GOV-03 | 负责人 | 朱承威 | IN_PROGRESS | D-001~D-004、D-007~D-011已批准；已登记语义缺口关闭，待P0-B消费者实现后升级正式冻结版 |
| GOV-05 | R-3/R-4契约与审计整改 | P0 | GOV-03 | 负责人 | 朱承威 | IN_REVIEW | 八项缺口有处理记录、六类审计文件和三个项目Skill，等待负责人自审闭环 |
| GOV-06 | 双人协作链路打通 | P0 | GOV-04 | — | 朱承威 | CANCELLED | 2026-12-01 改为单人主责；不再追求第二作者或队友 Review。历史堆叠 PR 保留，`develop` 必需批准数已调整为0 |
| GOV-07 | 后端堆叠链集成到develop | P0 | GOV-04, GOV-05 | 负责人 | 朱承威 | DONE | #2→#3已合并；#4内容随#3进入develop，#5~#9确认为祖先后关闭为superseded；合并后21/21与249/249通过（TE-20261201-15） |
| INF-01 | 初始化Spring Boot/Maven | P0 | GOV-04 | A | 朱承威 | DONE | Java21构建和基础JUnit通过（S1，`2bce281`，14 测试） |
| INF-02 | PostgreSQL Docker Compose | P0 | GOV-04 | A | 朱承威 | DONE | 健康检查通过；容器映射 5433（本机原生 PG18 占 5432）；见 TE-20261126-16 |
| INF-03 | MyBatis/Flyway连接 | P0 | INF-01, INF-02 | A | 朱承威 | DONE | 空库迁移成功、禁用自动DDL、真实 PostgreSQL 28 测试通过（TE-20261126-16） |
| INF-04 | 统一响应/异常/健康/OpenAPI | P0 | INF-01 | A | 朱承威 | DONE | 真实启动 HTTP 验证统一信封/404/安全头/Swagger默认关闭/`bearerAuth`；协议/方法/内容协商在业务写入前拒绝，未登记路由默认需认证，过滤链验证HSTS仅用于secure request（TE-20261128-04/05/07/08/09） |
| INF-05 | 初始化React/Vite/TS/Ant Design | P0 | UI-04 | 负责人 | 朱承威 | DONE | PR #12经负责人明确授权合并为`33f29d2`；`feature/frontend`从最新`develop`派生，工程地基、统一主题/API/认证模块及lint/build证据见TE-20261202-02；实现提交`edb95ab`已推送并创建PR #13，业务页面仍归INF-06/UI任务 |
| INF-06 | 前端路由/API客户端/状态页 | P0 | INF-04, INF-05 | 负责人 | 朱承威 | DONE | 统一路由表、C/B双布局、顾客/ADMIN守卫、403/404及Loading/Empty/Error/Success组件已落地；Node内置测试7/7、lint/build及公开/重定向/404浏览器抽查通过（TE-20261202-03）；真实表单与API联调仍归UI-01~03 |
| DB-01 | V1基础扩展/用户/角色迁移 | P0 | INF-03 | A | 朱承威 | DONE | V1三表及注册/登录/当前用户真实HTTP已落地；邮箱规范化、BCrypt、角色授予与错误边界通过（TE-20261201-05）。2026-12-23 收口：`IdentityWebIT`、`AppUserMapperIT` 在 `develop` 全量回归 251/251 中通过（TE-20261223-04），负责人自审通过，非独立 Review |
| DB-02 | 营地/资源/开放规则迁移 | P0 | DB-01 | A | 朱承威 | DONE | `V2__campground_and_resource.sql` 七表落地，干净库全量迁移成功；约束反例测试通过（TE-20261127-01/02）。2026-12-23 收口：`FlywayMigrationIT` 9/9、`ResourceAndPriceConstraintIT` 21/21 在最新 `develop` 回归通过（TE-20261223-04） |
| DB-03 | 价格规则/日历迁移 | P0 | GOV-04, DB-02 | A | 朱承威 | DONE | `V3__price_rules_and_calendar.sql` 四表落地，D-001/D-007 宽范围规则已定义并验证；最高优先级并列冲突已有应用层测试。2026-12-23 收口：`ResourceAndPriceConstraintIT` 21/21、`BookingApplicationServiceIT` 33/33 通过（TE-20261223-04） |
| DB-04 | 统一订单/价格快照迁移 | P0 | DB-01, DB-03 | 负责人 | 朱承威 | DONE | V4/V5订单、V6联系人、V7/V8冬季活动、V9核销审计、V10装备及`package_component`均已落地；空库V1→V10与约束验证通过。2026-12-23 收口：`FlywayMigrationIT` 9/9（V1→V10）、`OrderAndPaymentConstraintIT` 20/20、`WinterActivityConstraintIT` 9/9 通过（TE-20261223-04） |
| BK-01 | 住宿可用性和报价 | P0 | DB-02, DB-03 | A | 朱承威 | DONE | 匿名目录、分页可用性、开放/维修/有效占用过滤及逐日解释报价已用真实HTTP/PostgreSQL验证（TE-20261201-07）。2026-12-23 收口：`DiscoveryWebIT`、`WinterCatalogWebIT` 3/3 在最新回归通过（TE-20261223-04） |
| BK-02 | 创建、支付、取消住宿订单 | P0 | DB-04, BK-01 | A | 朱承威 | DONE | 创建/重放、分页/详情、联系人快照、支付、所有者/管理员取消、过期和释放均有真实HTTP/PostgreSQL证据（TE-20261201-06）。2026-12-23 收口：`BookingApplicationServiceIT` 33/33、`OrderWebIT`、`PaymentApplicationServiceIT`、`SecurityPaymentWebIT` 23/23 在最新回归通过（TE-20261223-04） |
| BK-03 | 住宿并发测试 | P0 | BK-02 | A | 朱承威 | IN_REVIEW | 数据库100并发抢1资源达成1成功/99冲突；创建订单 HTTP JMeter 已归档1,000样本（TE-20261203-03），但长稳态与资源监控仍 NOT RUN。2026-12-23 未随6类任务一并收口，待单独确认 |
| UI-01 | 登录和权限路由 | P0 | INF-06, DB-01 | 负责人 | 朱承威 | DONE | 真实注册/登录/`users/me`已联调；401只使携带令牌的受保护请求失效，普通用户管理端登录与路由均拒绝；TE-20261202-04 |
| UI-02 | 住宿搜索/报价/下单 | P0 | BK-02, UI-01 | 负责人 | 朱承威 | IN_PROGRESS | 住宿发现→报价→购物车→登录回跳→真实创建订单→模拟支付已贯通；隔离订单#5完成失败后新键成功，订单/明细/住宿占用均CONFIRMED且支付为1 FAILED+1 SUCCEEDED（TE-20261202-06）。人工验收发现并修复多营地搜索固定取首项的问题（TE-20261204-06）；冲突、完整空态和接口错误浏览器路径待后续 |
| UI-03 | 我的订单/管理房态价格 | P0 | BK-02, UI-01 | 负责人 | 朱承威 | IN_PROGRESS | 用户侧真实分页/筛选/详情/价格说明/支付回跳已完成；一次性待支付订单最终取消后，页面与数据库确认订单/明细`CANCELLED`、住宿`RELEASED`，完整无订单态与API错误态通过（TE-20261203-01）。D-031 B 已接入管理端订单、资源状态、房态日历及调价，TE-20261223-06；D-031 §7.1 六步浏览器人工验收通过（TE-20261224-01：查单/日历/调价/取消释放/维修/403）；负责人确认 §7.1 通过，手册问题已关闭（TE-20261224-02）；票务核销码等仍未完成 |
| UI-04 | 前端设计方案与契约核对 | P0 | 无 | 负责人 | 朱承威 | DONE | 用户确认统一方向，PR #12已获明确授权并合入`develop`；`FRONTEND_DESIGN.md`+七份附录为唯一实施基线，`PROPOSAL/RESEARCH`为历史参考，F-01~F-13仍为唯一正式问题编号 |
| SKI-01 | 滑雪票/课程场次与容量 | P1 | GOV-04, DB-04 | 负责人 | 朱承威 | DONE | 产品/场次、匿名查询、统一订单行锁、取消/过期释放及8并发抢3容量无超卖均通过（TE-20261201-10）。2026-12-23 收口：`WinterActivityConstraintIT` 9/9、`BookingApplicationServiceIT` 33/33 在最新 `develop` 回归通过（TE-20261223-04），负责人自审通过，非独立 Review |
| LIFT-01 | 缆车时段和预约容量 | P1 | SKI-01 | 负责人 | 朱承威 | DONE | 时段价格/容量、匿名查询、统一订单行锁和取消/过期释放通过（TE-20261201-10）。2026-12-23 收口：`WinterCatalogWebIT` 3/3 与 `BookingApplicationServiceIT` 33/33 在最新回归通过（TE-20261223-04），负责人自审通过，非独立 Review |
| VER-01 | 文本码核销 | P1 | SKI-01, LIFT-01 | 负责人 | 朱承威 | DONE | 支付签发、明文一次性交付、权限、有效期、VOID/REJECTED、重复409、同键并发与真实HTTP/PostgreSQL已闭环（TE-20261201-11）。2026-12-23 收口：`VerificationWebIT` 6/6、`VerificationApplicationIT` 在最新回归通过（TE-20261223-04），负责人自审通过，非独立 Review |
| EQ-01 | 装备型号/批量库存/资产迁移 | P1 | GOV-04, DB-04 | 负责人 | 朱承威 | DONE | D-020~D-022落地：V10七表+package_component、两个GiST排斥、流水不可变触发器、闭合CHECK；空库V1→V10 9/9、定向10/10、全量230/230（TE-20261201-12）。2026-12-23 收口：`EquipmentConstraintIT` 10/10 与 `FlywayMigrationIT` 9/9 在最新 `develop` 回归通过（TE-20261223-04），负责人自审通过，非独立 Review |
| EQ-02 | 装备租赁/取还/维修 | P1 | EQ-01 | 负责人 | 朱承威 | DONE | D-028补齐已支付取件、订单项IN_USE/FULFILLED、取消阻断、共享型号锁、损坏维修冲突、维修进出流水与完成端点；定向19/19、默认21/21、全量249/249通过（TE-20261201-14） |
| PKG-01 | 套餐目录、报价与统一订单组件 | P1 | DB-04, BK-02, SKI-01, LIFT-01, EQ-02 | 负责人 | 朱承威 | IN_REVIEW | 复用`package_offer/package_component`与统一订单；启用`packageSelections`，服务端展开组件、重算价格并保证整单原子回滚 |
| UI-05 | 冬季预订与混合购物车 | P0 | UI-02, D-029 | 负责人 | 朱承威 | DONE | D-032，负责人确认通过，TE-20261224-05/06 |
| RPT-01 | 统计视图与Dashboard | P1 | BK-02, SKI-01, EQ-02 | 负责人 | 朱承威 | DONE | D-030 已批准，V11 视图与 ADMIN 看板已实现，负责人确认通过（TE-20261224-04） |
| PERF-01 | JMeter和EXPLAIN优化证据 | P0 | P0功能稳定 | 负责人 | 朱承威 | IN_PROGRESS | SQL 1千/1万/5万矩阵及1万条80%热点资源偏斜场景均走预期索引；健康、支付和创建订单HTTP均完成真实JMeter，创建订单1,000样本JTL/摘要已归档（TE-20261203-03）；仍需长稳态、资源监控与优化前后对照 |
| DOC-01 | 课程报告/演示/重装验证 | P0 | 全部P0 | 负责人 | 朱承威 | PARTIAL(交接) | 2026-12-22：报告材料已随 PR #21 合入 develop(9521c07)；封面/目录、ER+架构图 PNG、16 张截图、14 步视频、干净库 V1→V10 证据齐全。剩余：JMeter 长稳态(任务E, NOT RUN)、教师与班级字段待填；版本 PR #20 已于 2026-12-23 合入 main(e190dc2) |
| DOC-02 | 协作上手说明与进度核查 | P1 | 无 | 负责人 | 朱承威 | DONE | 2026-12-23：新增 `docs/COLLABORATION_HANDOFF.md`，记录仓库/分支/保护事实、任务板真实完成度、PR #20 阻塞路径、契约缺口清单、本机环境与门禁命令、协作硬规则；未改代码/契约/迁移（OP-20261223-01） |
| GOV-09 | 版本 PR #20 独立 Review 与合并 | P0 | DOC-01 | 负责人 | 朱承威 | DONE | `Janovo2117` 于 2026-12-23T06:19:24Z 对头提交 `ad5b686` Approve（review 6474294277）；PR #20 于 07:09:19Z 以 merge commit `e190dc2` 合入 main；未改保护。合并后 `main@e190dc2` 复跑默认 21/21、PostgreSQL 249/249、前端 22/22、lint/build PASS（TE-20261223-02） |
| DOC-03 | 合并后验证与协作者定位同步 | P1 | GOV-09 | 负责人 | 朱承威 | DONE | 记录独立 Review 事实；同步 AGENTS §7、TEAM_WORKFLOW、DEVELOPMENT、COLLABORATION_HANDOFF、报告封面版本；追加 PR #24 / ISSUE-20261222-01 状态；以 `docs/post-release-closure` PR #25 将发布提交与文档同步回 develop（OP-20261223-02） |
| FIX-01 | 资源类型缺参 400 | P2 | 无 | 负责人 | 朱承威 | DONE | PR #24 已合并 84998db，见 TE-20261223-03、OP-20261223-D031 |
| FIX-02 | 订单详情装备子对象（F-08/F-09） | P2 | EQ-02 | 负责人 | 朱承威 | DONE | 按 D-029 在 `OrderItemResponse` 增加可空 `equipment` 子对象（型号/租期/状态/数量/押金/资产编码/取件逾期归还时间戳），纯增量、不改迁移与枚举；`RentalWebIT` 22/22（含新增 BULK/ASSET/OVERDUE 三例）、全量 PostgreSQL 254/254 PASS（TE-20261223-05）。F-08、F-09 关闭；F-03/RPT-01 仍待 D-030 口径决定 |

## 领取规则

开始任务前更新可用集成基线，在任务卡记录计划使用的 Flyway 版本和 feature 分支。任务未满足验收标准不得改为 DONE；负责人自审不得写成独立 Review。

### 2026-12-25 | UI-02 · C-01
A 湖畔全景已实现，见 TE-20261225-HOME。浏览器使用隔离响应，真实联调和负责人验收待完成，保留 IN_PROGRESS。

### 2026-12-25 | UI-02 · C-02 / C-03
住宿列表及详情接续 A 方案。隔离浏览器已走通选营地、报价重试与加入行程，见 TE-20261225-STAY。真实库存和负责人验收仍待完成，保留 IN_PROGRESS。

### 2026-12-25 | UI-05 · A 方案冬季页面
沿用 D-032 业务规则，更新三页展示与交互。TE-20261225-WINTER 为隔离浏览器证据，原业务验收状态不变。新版界面待负责人复核。

### 2026-12-25 | UI-02、UI-05 · A 方案结算与模拟支付
C-07/C-08 新版完成隔离浏览器回归，见 TE-20261225-CHECKOUT。原业务状态不变，真实环境及新版人工验收待完成。

### 2026-12-25 | A 方案账户与订单
C-09/C-10、A-01/A-02 已完成隔离浏览器验证，见 TE-20261225-ACCOUNT。真实联调和负责人验收待完成。

### 2026-12-25 | A 方案运营后台
B-02/03/05/10/12、共享统计视图已完成前端隔离回归。待真实环境验收，未合并 D-033，见 TE-20261225-OPS。

### 2026-12-25 | 全站审查
29 个路由隔离检查见 TE-20261225-SITE。A-03、C-11 与 B-08/09 可售查询已落地。F-04 写接口、B-11 履约集成及真实环境验收仍待完成。

### 2026-12-25 | 本地联调
TE-20261225-DB11 完成升级及演示数据、恢复副本 API 闭环与原测试库前端查询。未替代负责人操作验收或 D-033 集成。

### 2026-12-25 | UI 流程联调
TE-20261225-LIVE 通过。顾客住宿流程已走通，负责人手动体验待完成。

### 2026-12-25 · 住宿价格与优惠分期
- D-034 DONE（feature/alpine-home，待集成）列表合计、过夜七天比价与隔离演示规则。见 TE-20261225-D034。
- D-035 / PKG-01 TODO 住滑组合，先明确套餐天数、人数、票与装备履约关系，再接公共报价与订单快照。
- D-036 TODO 连续多日阶梯优惠，明确适用商品、连续日判定和与套餐择优的口径。押金不参与折扣。
- D-037 TODO 管理端配置与全链路验证，覆盖报价、订单、支付、取消、退款和并发。

### PKG-01 / D-035 | 2026-12-25
基线 develop@8c0f23a，feature/stay-ski-packages，负责人朱承威。候选 V12，仅计划，待确认后核对版本占用。先审查[套餐设计](design/STAY_SKI_PACKAGES.md)，再按报价、下单、履约和展示分步验收。

### D-035B | 2026-12-25
V12 和套餐目录、报价、混购、快照、支付与整单取消已在独立分支验证，见 TE-20261225-D035B。待负责人体验及集成。D-036 多日优惠、D-037 管理配置另行处理。

### D-036 | 2026-12-26 | IN_PROGRESS
负责人朱承威，feature/stay-ski-packages，延续 D-035 的计价与订单流程。先验证四档与套餐择优，再按批准的商品范围同步报价、下单、成交说明和顾客展示。暂不需要迁移。

### D-036B | 2026-12-26 | IN_REVIEW
已接入方案 A 的报价与下单、混购、成交快照及顾客界面。待负责人体验和集成。D-037 另行处理。

### D-034–036 | 2026-12-26 | IN_REVIEW
负责人朱承威，feature/alpine-booking 已统一 Alpine 与套餐、多日优惠。见 TE-20261226-AB。待人工验收，尚未进入 develop。D-037 待确认可配置范围。

### D-037 | IN_PROGRESS | 2026-12-26
朱承威，延续 feature/alpine-booking。管理端编辑已有住滑套餐并验证权限、报价、快照及并发。

### D-037 | IN_REVIEW | 2026-12-26
管理配置和自动回归已完成，见 TE-20261226-D037。待负责人使用管理账户体验，尚未进入 develop。

### D-037 | 2026-12-26 | IN_REVIEW
3b2517e 的管理端和顾客端真实浏览器联调已完成，见 TE-20261226-D037-E2E。待负责人验收，未合并或发布。

### A38-01 | 2026-12-26 | IN_PROGRESS
朱承威，feature/verification-refund，基于 6b763b0。修复核销后仍可退款，验证部分及全部核销、并发、取消先行和混单资源保护。A38-02 状态聚合独立待决。

### A38-01 | IN_REVIEW
退款保护与回归完成，见 TE-20261226-A38-FIX。未进入整合分支和主线，状态显示仍按原版本。

### A38-02 | IN_PROGRESS | 2026-12-26
负责人朱承威，feature/verification-refund 延续 A38-01。核销和装备共用主单履约进度，复核取件资格及状态历史。

### A38-02 | IN_REVIEW | 2026-12-26
核销与取还进度已实现，见 TE-20261226-A3802。待负责人验收，集成 D-033 时同步调整管理台取件条件。

### D-033 / A38-02-UI | 2026-12-26 | IN_REVIEW
朱承威负责。feature/verification-refund 已接入管理台，见 TE-20261226-D033UI。待验收和集成。勿再直接叠加旧版 D-033。

### D-038 | 2026-12-27 | IN_PROGRESS
朱承威负责，feature/verification-refund 延续履约集成，方案 B。

### D-038 | IN_REVIEW | 2026-12-27
订单管理接入住宿办理与三项筛选。见 TE-20261227-D038，待负责人验收与集成。

### A39-P1 | 2026-12-27 | IN_PROGRESS
朱承威负责，feature/verification-refund 继续收口装备发放及取件时间窗口。

### A39-P1 | IN_REVIEW | 2026-12-27
装备发放与时间边界修复已验证，见 TE-20261227-A39P1。待负责人验收和集成。未到店与过期未用权益另议。

### COURSE | IN_REVIEW | 2026-12-27
课程包和演示准备完成，见 docs/report/COURSE_DEMO.md。停止扩展功能，待负责人核对提交要求并提交。

### COURSE-RELEASE | IN_REVIEW
负责人要求将交付版发布至 main。通过 develop 和 PR #26 集成，main 需一次独立批准。

### 住宿与装备合单 | 2027-01-01 | IN_REVIEW

本地 fix/stay-equipment-checkout 补充租赁入口和租期预填。夏季目录数据由独立的 PR #38 提供。测试范围见 TE-20270101-TRIP。

### BK-03 补充验证 | 2026-12-30 | IN_REVIEW
50 位顾客经 HTTP 同时抢一间木屋，原版出现间歇性 500。行锁修复已在 test/room-race 完成定向回归，待评审。见 ISSUE-20261230-ROOM 和 TE-20270101-ROOM-LOCK。原有数据库层测试及长稳态任务状态不变。

### 2027-01-02 | 住宿与装备复核
袁顺熙 #37、#38 已合入 develop，朱承威侧完成集成复测。#39 功能复测通过，四份协作文档冲突待处理。见 TE-20270102-3739。

### 2027-01-02 | #39 集成复测完成
feature/course-integration-39 已解决上述冲突及一月开发日志冲突，保留原提交。见 TE-20270102-IN39。

2027-01-02 | 联系电话与 E-R 图 | fix/contact-phone-er | 本地变更待评审。合入前请负责人核对电话格式兼容性，定稿报告请使用更新后的图 3-1。
