# 雪野营地四季度假综合运营与预订管理系统

Snowfield Four-Season Resort Management System 是中山大学数据库系统课程设计项目。系统面向全年运营的山地度假营地，统一管理住宿/营位预订、季节价格、模拟支付、滑雪票与课程、缆车时段容量、装备租赁和运营统计。

## 在 Windows 上运行课程演示

1. 安装 **JDK 21、Node.js 24（含 npm）、PowerShell 7.2 以上版本**，启动 **Docker Desktop** 并使用 Linux 容器。首次运行需要联网下载依赖。
2. 在当前 GitHub 页面选择 **Code → Download ZIP**，解压后进入能看到 `backend`、`frontend`、`scripts` 的目录。在地址栏输入 `powershell` 并回车。
3. 复制执行下面的命令，保留终端窗口。看到 `Open` 后打开 [雪野营地首页](http://localhost:5188/)。

```powershell
pwsh -NoProfile -File ./scripts/demo/start-course.ps1
```

脚本会构建前后端，在临时的 PostgreSQL 16 容器中执行 V1 至 V12 迁移并导入演示数据。无需手动建库或填写数据库密码。**按 Ctrl+C 结束后，本次注册的账号和订单会一起清除。** 再次演示请重新注册。

如果提示找不到 `pwsh`，请安装 PowerShell 7。如果启动失败，请检查 Docker Desktop 是否就绪、5188 和 8098 端口是否空闲，再查看终端或 `backend/target/course.log`。建议使用全新解压目录，避免沿用本机开发配置。

## 三分钟看懂系统

| 页面 | 可以演示什么 | 对应的数据库设计 |
| --- | --- | --- |
| [注册](http://localhost:5188/register) → [夏季营地](http://localhost:5188/stay) | 选同一木屋住一晚，比较普通工作日、周末、导入后第七天的模拟节假日。示例价格分别为 1,280、1,472、2,048 元。 | 价格规则按优先级匹配，成交时保留价格快照。 |
| [双人住滑](http://localhost:5188/packages) | 对比一晚和两晚套餐，查看雪票、装备和折扣。 | 套餐定义组件，成交后分成可独立履约的订单明细。 |
| [我的订单](http://localhost:5188/me/orders) | 用虚构联系人提交木屋预订，选择模拟支付成功。订单已付款，住宿仍待入住。 | 支付和住宿占用分别记录，GiST 排斥约束防止同一房间在重叠时段重复售出。 |
| [管理端](http://localhost:5188/admin/login) | 先按下方指南给另一个演示账号授权，再查看订单、为住客办理入住。 | 登录用户的角色决定操作权限，入住对象是顾客。 |

[管理员授权、只读查询与答辩提纲](docs/report/COURSE_DEMO.md) · [核心 ER 图](docs/report/figures/fig-3-1-er-diagram.png) · [建表和迁移 SQL](backend/src/main/resources/db/migration) · [演示数据](scripts/demo/course-demo.sql)

在同一日期切换为日间营位，木屋示例按同日一晚价格的 60% 计费。普通工作日、周末和模拟节假日分别为 768、883.20 和 1,228.80 元。倍率仅用于演示，后台可按住宿模式调整。

课程演示使用模拟支付。冬季场次从导入次日起提供 60 天，节假日为演示配置。

## 冻结技术栈

- 前端：React、TypeScript、Vite、Ant Design、ECharts、React Router、Axios。
- 后端：Java 21、Spring Boot、Spring Security、JWT、MyBatis、Bean Validation、Springdoc OpenAPI。
- 数据库：PostgreSQL，所有结构变更由 Flyway 管理。
- 测试：JUnit、Postman/Swagger UI、JMeter。
- 环境：Docker Compose、Git、GitHub。

## 设计文档与历史记录

- [项目范围](docs/PROJECT_SCOPE.md)
- [需求说明](docs/REQUIREMENTS.md)
- [系统架构](docs/ARCHITECTURE.md)
- [数据库契约](docs/DATABASE_CONTRACT.md)
- [API 契约](docs/API_CONTRACT.md)
- [枚举契约](docs/ENUMS.md)
- [ER 图与3NF分析](docs/design/DATABASE_DESIGN.md)
- [业务流程](docs/design/BUSINESS_FLOWS.md)
- [参考项目比较](docs/references/REFERENCE_COMPARISON.md)
- [团队协作](docs/TEAM_WORKFLOW.md)
- [开发和测试计划](docs/DEVELOPMENT.md)
- [第一阶段评审包与待确认项](docs/PHASE1_REVIEW.md)
- [第2阶段18项决策确认清单](docs/PHASE2_DECISIONS.md)
- [单人主责任务板](docs/TEAM_TASK_BOARD.md)
- [公共契约候选冻结记录](docs/CONTRACT_FREEZE.md)
- [第2阶段追加确认记录](docs/PHASE2_CONFIRMATIONS.md)
- [审计与证据索引](docs/audit/AUDIT_LOG.md)
- [人工验收手册](docs/testing/MANUAL_ACCEPTANCE_GUIDE.md)

## 工程结构

```text
backend/                         Spring Boot + Security/JWT + MyBatis + Flyway
  src/main/resources/db/migration/  V1~V12 Flyway SQL
frontend/                        React + TypeScript + Vite（已建立并接入客户住宿主流程）
docs/
  design/                       ER、流程和模块设计
  references/                   开源项目研究
  testing/                      测试计划与真实结果
  report/                       课程报告材料
```

## 协作原则

1. 从 `develop` 创建 `feature/*` 分支，不在 `main` 直接开发。
2. 公共契约变更由项目负责人明确批准并保留证据；发布到 `main` 还需符合 GitHub 的独立审批要求。
3. 已合并的 Flyway 迁移禁止修改；新变化追加新版本。
4. 前端不得直连数据库，金额、价格、容量和库存由后端/数据库权威计算。
5. 禁止复制完整开源项目；引用必须记录来源和许可证。
6. 没有真实测试证据的功能不能标记为完成。
