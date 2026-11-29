# 两人团队任务板

状态说明：`DONE`、`IN_REVIEW`、`BLOCKED`、`TODO`。A已确认为朱承威，B已确认为袁顺熙；具体任务在创建对应feature分支时再从 `UNASSIGNED` 改为姓名，避免把推荐分工误写为已开工。

| ID | 任务 | 优先级 | 依赖 | 推荐角色 | 当前负责人 | 状态 | 验收标准 |
|---|---|---|---|---|---|---|---|
| GOV-01 | 第一阶段需求/架构/ER/契约草案 | P0 | 无 | 共同 | UNASSIGNED | DONE | 文档、参考研究和两次基线提交存在 |
| GOV-02 | GitHub远端接入与main/develop发布 | P0 | GOV-01 | 共同 | UNASSIGNED | DONE | 本地分支跟踪远端且提交SHA一致 |
| GOV-03 | 确认18项决策 | P0 | GOV-01 | 共同 | 朱承威/袁顺熙 | DONE | 用户集中确认，记录选择和理由 |
| GOV-04 | 冻结DB/API/ENUM v1 | P0 | GOV-03 | 共同 | 朱承威/袁顺熙 | IN_REVIEW | 当前仅v1.0-rc；D-001/D-002已批准，待 `Janovo2117` 正式批准PR后才可正式冻结 |
| GOV-05 | R-3/R-4契约与审计整改 | P0 | GOV-03 | 共同 | UNASSIGNED | IN_REVIEW | 八项缺口有处理记录、六类审计文件和三个项目Skill，等待人工审查 |
| GOV-06 | 双人协作链路打通 | P0 | GOV-04 | 共同 | UNASSIGNED | BLOCKED | 后端已拆为 #4→#5→#6→#7→#8→#9→#3 堆叠链，#4 已请求 `Janovo2117` Review；仍需至少1次真实第二人提交和1次PR Review，提交作者集合中出现第二个身份 |
| INF-01 | 初始化Spring Boot/Maven | P0 | GOV-04 | A | 朱承威 | DONE | Java21构建和基础JUnit通过（S1，`2bce281`，14 测试） |
| INF-02 | PostgreSQL Docker Compose | P0 | GOV-04 | A | 朱承威 | DONE | 健康检查通过；容器映射 5433（本机原生 PG18 占 5432）；见 TE-20261126-16 |
| INF-03 | MyBatis/Flyway连接 | P0 | INF-01, INF-02 | A | 朱承威 | DONE | 空库迁移成功、禁用自动DDL、真实 PostgreSQL 28 测试通过（TE-20261126-16） |
| INF-04 | 统一响应/异常/健康/OpenAPI | P0 | INF-01 | A | 朱承威 | DONE | 真实启动 HTTP 验证统一信封/404/安全头/Swagger默认关闭/`bearerAuth`；协议/方法/内容协商在业务写入前拒绝，未登记路由默认需认证，过滤链验证HSTS仅用于secure request（TE-20261128-04/05/07/08/09） |
| INF-05 | 初始化React/Vite/TS/Ant Design | P0 | GOV-04 | B | 袁顺熙 | TODO | GitHub Issue #10 已指派；本人从最新develop创建feature/frontend，lint/build通过，基础页面可访问并提PR |
| INF-06 | 前端路由/API客户端/状态页 | P0 | INF-04, INF-05 | B | UNASSIGNED | TODO | 用户/管理路由及Loading/Empty/Error示例 |
| DB-01 | V1基础扩展/用户/角色迁移 | P0 | INF-03 | A | 朱承威 | IN_REVIEW | V1 身份与权限三表迁移已落地，唯一/检查/外键反例测试通过（TE-20261126-16）；完整 DB-01 范围待补 |
| DB-02 | 营地/资源/开放规则迁移 | P0 | DB-01 | A | 朱承威 | IN_REVIEW | `V2__campground_and_resource.sql` 七表落地，干净库全量迁移成功；约束反例测试通过（TE-20261127-01/02） |
| DB-03 | 价格规则/日历迁移 | P0 | GOV-04, DB-02 | A | 朱承威 | IN_REVIEW | `V3__price_rules_and_calendar.sql` 四表落地，D-001 方案B 已验证；**冲突规则测试待 BK-01**（应用层报价逻辑未实现），`R5-04` 未裁定 |
| DB-04 | 统一订单/价格快照迁移 | P0 | DB-01, DB-03 | A | 朱承威 | IN_REVIEW | V4/V5 共十表落地，幂等作用域、单一成功支付、住宿排斥约束均已用反例与并发验证（TE-20261127-05/08/09）；**`package_component` 待 B 侧表**；订单金额跨行汇总一致性待 BK-02 |
| BK-01 | 住宿可用性和报价 | P0 | DB-02, DB-03 | A | 朱承威 | IN_PROGRESS | 价格重算/冲突、资源类型住宿模式、DAY_PASS 上海业务日及有效维修区间阻断已验证（TE-20261127-14/15）；**独立可用性查询未实现，开放规则语义待 R6-08 裁定** |
| BK-02 | 创建、支付、取消住宿订单 | P0 | DB-04, BK-01 | A | 朱承威 | IN_PROGRESS | application 生命周期与 JWT 保护的模拟支付 HTTP 已验证，含对象授权、幂等、输入门禁、`SKIP LOCKED`、状态历史/占用释放和调度触发；支付HTTP已验证同键成功/失败重放及失败后新键成功重试（TE-20261129-02/03）；**注册/登录及创建/查询/取消 HTTP 待 R6-11 契约明确** |
| BK-03 | 住宿并发测试 | P0 | BK-02 | A | 朱承威 | IN_REVIEW | **数据库层验收已达成**：100 并发抢 1 资源成功 1 / 冲突 99 / 残留 1，连跑 4 轮稳定（TE-20261127-09）；支付认证HTTP/JMeter已验证，创建订单认证HTTP/JMeter仍受R6-11阻塞 |
| UI-01 | 登录和权限路由 | P0 | INF-06, DB-01 | B | UNASSIGNED | TODO | 真实API登录、401/403处理正确 |
| UI-02 | 住宿搜索/报价/下单 | P0 | BK-02, UI-01 | B | UNASSIGNED | TODO | 主流程真实写库，四类页面状态完整 |
| UI-03 | 我的订单/管理房态价格 | P0 | BK-02, UI-01 | B | UNASSIGNED | TODO | 分页、搜索、取消、日历真实API联调 |
| SKI-01 | 滑雪票/课程场次与容量 | P1 | GOV-04, DB-04 | B | UNASSIGNED | TODO | 行锁容量不超卖，API/测试完整 |
| LIFT-01 | 缆车时段和预约容量 | P1 | SKI-01 | B | UNASSIGNED | TODO | 预约量与容量一致，并发测试通过 |
| VER-01 | 文本码核销 | P1 | SKI-01, LIFT-01 | B | UNASSIGNED | TODO | 单次核销、重复409和事件日志通过 |
| EQ-01 | 装备型号/批量库存/资产迁移 | P1 | GOV-04, DB-04 | B | UNASSIGNED | TODO | BULK/ASSET约束及维修区间通过 |
| EQ-02 | 装备租赁/取还/维修 | P1 | EQ-01 | B | UNASSIGNED | TODO | 流水、释放、维修不可租和并发测试通过 |
| RPT-01 | 统计视图与Dashboard | P1 | BK-02, SKI-01, EQ-02 | 共同 | UNASSIGNED | TODO | 统计口径明确且源于真实业务数据 |
| PERF-01 | JMeter和EXPLAIN优化证据 | P0 | P0功能稳定 | 共同 | 朱承威 | IN_PROGRESS | SQL 1千/1万/5万矩阵及1万条80%热点资源偏斜场景均走预期索引，原始EXPLAIN已入库；健康HTTP及支付同键成功/失败、失败后新键成功重试均完成真实JMeter（TE-20261128-12、TE-20261129-01/02/03/04）；仍需JTL摘要、预订创建HTTP、长稳态、资源监控与优化前后对照 |
| DOC-01 | 课程报告/演示/重装验证 | P0 | 全部P0 | 共同 | UNASSIGNED | TODO | 报告≥3000字、视频、全新环境复现 |

## 领取规则

领取任务前更新 `develop`，在任务卡记录计划使用的Flyway版本和feature分支，并将当前负责人改为成员姓名。任务未满足验收标准不得改为DONE。
