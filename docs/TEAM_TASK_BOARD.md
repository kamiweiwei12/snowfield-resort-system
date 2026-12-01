# 单人主责任务板

状态说明：`DONE`、`IN_REVIEW`、`IN_PROGRESS`、`BLOCKED`、`TODO`、`CANCELLED`。自 2026-12-01 起，朱承威接管全部任务；袁顺熙仅保留名义队友身份，不承担阻塞性任务。`IN_REVIEW` 指负责人自审/证据检查，不能解释为已有独立第二人 Review。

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
| INF-05 | 初始化React/Vite/TS/Ant Design | P0 | UI-04 | 负责人 | 朱承威 | TODO | 开工前先由用户确认信息架构、交互和视觉方向；Issue #10 已改派给 `kamiweiwei12`；确认后从最新可集成基线创建feature/frontend，lint/build通过并提PR |
| INF-06 | 前端路由/API客户端/状态页 | P0 | INF-04, INF-05 | 负责人 | 朱承威 | TODO | 页面结构、交互状态和视觉必须按用户确认方案实现；再验证用户/管理路由及Loading/Empty/Error/Success |
| DB-01 | V1基础扩展/用户/角色迁移 | P0 | INF-03 | A | 朱承威 | IN_REVIEW | V1三表及注册/登录/当前用户真实HTTP已落地；邮箱规范化、BCrypt、角色授予与错误边界通过（TE-20261201-05） |
| DB-02 | 营地/资源/开放规则迁移 | P0 | DB-01 | A | 朱承威 | IN_REVIEW | `V2__campground_and_resource.sql` 七表落地，干净库全量迁移成功；约束反例测试通过（TE-20261127-01/02） |
| DB-03 | 价格规则/日历迁移 | P0 | GOV-04, DB-02 | A | 朱承威 | IN_REVIEW | `V3__price_rules_and_calendar.sql` 四表落地，D-001/D-007 宽范围规则已定义并验证；最高优先级并列冲突已有应用层测试 |
| DB-04 | 统一订单/价格快照迁移 | P0 | DB-01, DB-03 | 负责人 | 朱承威 | IN_REVIEW | V4/V5订单、V6联系人、V7/V8冬季活动、V9核销审计、V10装备及`package_component`均已落地；空库V1→V10与约束验证通过 |
| BK-01 | 住宿可用性和报价 | P0 | DB-02, DB-03 | A | 朱承威 | IN_REVIEW | 匿名目录、分页可用性、开放/维修/有效占用过滤及逐日解释报价已用真实HTTP/PostgreSQL验证（TE-20261201-07） |
| BK-02 | 创建、支付、取消住宿订单 | P0 | DB-04, BK-01 | A | 朱承威 | IN_REVIEW | 创建/重放、分页/详情、联系人快照、支付、所有者/管理员取消、过期和释放均有真实HTTP/PostgreSQL证据（TE-20261201-06） |
| BK-03 | 住宿并发测试 | P0 | BK-02 | A | 朱承威 | IN_REVIEW | 数据库100并发抢1资源达成1成功/99冲突；创建订单HTTP已可测，JMeter创建场景仍待补 |
| UI-01 | 登录和权限路由 | P0 | INF-06, DB-01 | 负责人 | 朱承威 | TODO | 真实API登录、401/403处理正确 |
| UI-02 | 住宿搜索/报价/下单 | P0 | BK-02, UI-01 | 负责人 | 朱承威 | TODO | 主流程真实写库，四类页面状态完整 |
| UI-03 | 我的订单/管理房态价格 | P0 | BK-02, UI-01 | 负责人 | 朱承威 | TODO | 分页、搜索、取消、日历真实API联调 |
| UI-04 | 前端设计方案与契约核对 | P0 | 无 | 负责人 | 朱承威 | IN_REVIEW | 参考研究（A-FETCHED/B-SEARCH如实分级）、页面架构、C/B端流程、视觉规范、组件清单、契约核对与F-01~F-13登记齐备；两套并行产出经用户裁定**分开保留、互不干扰**：主交付`docs/design/FRONTEND_DESIGN.md`+`docs/design/frontend/`六份附录（F-01~F-13为正式问题编号），并行单文件方案`docs/design/FRONTEND_DESIGN_PROPOSAL.md`（沿用G1~G9）与补充核对`FRONTEND_DESIGN_RESEARCH.md`；**等用户确认设计方向与页面结构**后方可进入INF-05 |
| SKI-01 | 滑雪票/课程场次与容量 | P1 | GOV-04, DB-04 | 负责人 | 朱承威 | IN_REVIEW | 产品/场次、匿名查询、统一订单行锁、取消/过期释放及8并发抢3容量无超卖均通过；待负责人最终自审（TE-20261201-10） |
| LIFT-01 | 缆车时段和预约容量 | P1 | SKI-01 | 负责人 | 朱承威 | IN_REVIEW | 时段价格/容量、匿名查询、统一订单行锁和取消/过期释放通过；待负责人最终自审（TE-20261201-10） |
| VER-01 | 文本码核销 | P1 | SKI-01, LIFT-01 | 负责人 | 朱承威 | IN_REVIEW | 支付签发、明文一次性交付、权限、有效期、VOID/REJECTED、重复409、同键并发与真实HTTP/PostgreSQL已闭环（TE-20261201-11）；待负责人最终自审 |
| EQ-01 | 装备型号/批量库存/资产迁移 | P1 | GOV-04, DB-04 | 负责人 | 朱承威 | IN_REVIEW | D-020~D-022落地：V10七表+package_component、两个GiST排斥、流水不可变触发器、闭合CHECK；空库V1→V10 9/9、定向10/10、全量230/230（TE-20261201-12）；待负责人最终自审 |
| EQ-02 | 装备租赁/取还/维修 | P1 | EQ-01 | 负责人 | 朱承威 | DONE | D-028补齐已支付取件、订单项IN_USE/FULFILLED、取消阻断、共享型号锁、损坏维修冲突、维修进出流水与完成端点；定向19/19、默认21/21、全量249/249通过（TE-20261201-14） |
| PKG-01 | 套餐目录、报价与统一订单组件 | P1 | DB-04, BK-02, SKI-01, LIFT-01, EQ-02 | 负责人 | 朱承威 | TODO | 复用`package_offer/package_component`与统一订单；启用`packageSelections`，服务端展开组件、重算价格并保证整单原子回滚 |
| RPT-01 | 统计视图与Dashboard | P1 | BK-02, SKI-01, EQ-02 | 负责人 | 朱承威 | TODO | 统计口径明确且源于真实业务数据 |
| PERF-01 | JMeter和EXPLAIN优化证据 | P0 | P0功能稳定 | 负责人 | 朱承威 | IN_PROGRESS | SQL 1千/1万/5万矩阵及1万条80%热点资源偏斜场景均走预期索引，原始EXPLAIN已入库；健康HTTP及支付同键成功/失败、失败后新键成功重试均完成真实JMeter（TE-20261128-12、TE-20261129-01/02/03/04）；仍需JTL摘要、预订创建HTTP、长稳态、资源监控与优化前后对照 |
| DOC-01 | 课程报告/演示/重装验证 | P0 | 全部P0 | 负责人 | 朱承威 | TODO | 报告≥3000字、视频、全新环境复现 |

## 领取规则

开始任务前更新可用集成基线，在任务卡记录计划使用的 Flyway 版本和 feature 分支。任务未满足验收标准不得改为 DONE；负责人自审不得写成独立 Review。
