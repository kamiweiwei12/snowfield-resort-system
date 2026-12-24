# 雪野营地四季度假综合运营与预订管理系统课程设计报告

> 状态：`REVIEW-READY / EVIDENCE-BASED`（2026-12-22 补图、补截图、补视频、补干净环境迁移证据；2026-12-23 合并 PR #20 后在 `main@e190dc2` 复跑默认 21/21、PostgreSQL 249/249、前端 22/22、lint/build PASS，TE-20261223-02）
> 说明：本文只描述仓库中已有实现和可复核证据；标为“未完成”或“未验证”的内容不得在最终答辩中表述为已完成。

## 封面

| 项目 | 内容 |
|---|---|
| 课程名称 | 数据库系统原理 |
| 题目 | 雪野营地四季度假综合运营与预订管理系统 |
| 学院 / 专业 | 中山大学 · 软件工程 |
| 学生姓名 | 朱承威 |
| 学号 | 24325352 |
| 指导教师 | 【待填写】 |
| 班级 | 【待填写】 |
| 完成日期 | 2026-12-22 |
| 代码仓库 | <https://github.com/kamiweiwei12/snowfield-resort-system> |
| 报告版本 | `main` `e190dc2`（2026-12-23 合并 PR #20；评审提交 `ad5b686`） |

> 封面中标【待填写】的字段属于教学班与个人信息，必须由本人确认后填写；本文不代为编造。

## 目录

1. [项目背景与目标](#1-项目背景与目标)
2. [总体架构](#2-总体架构)
3. [数据库概念与逻辑设计](#3-数据库概念与逻辑设计)
4. [关键数据库技术](#4-关键数据库技术)
5. [主要业务实现](#5-主要业务实现)
6. [前端实现](#6-前端实现)
7. [测试与性能证据](#7-测试与性能证据)
8. [系统运行截图与演示](#8-系统运行截图与演示)
9. [已知问题、未完成范围与裁剪说明](#9-已知问题未完成范围与裁剪说明)
10. [总结](#10-总结)


## 摘要

本课程设计实现一个面向四季度假营地的综合运营与预订系统。系统以 PostgreSQL 为数据一致性的最终防线，以 Spring Boot、Spring Security、JWT、MyBatis 和 Flyway 构成后端，以 React、TypeScript、Vite 与 Ant Design 构成前端。与只处理单一客房预订的系统不同，本项目使用一张统一订单承载住宿、滑雪票/课程、缆车时段和装备租赁，资源占用仍由各业务专属关系保存，从而兼顾统一结算、历史快照和不同库存模型。

数据库设计重点解决时间区间重叠、容量超卖、请求幂等、价格可解释、核销码一次消费以及装备租赁与维修的跨表并发问题。住宿和单件装备租期使用 PostgreSQL range 与 GiST 排斥约束；滑雪、缆车和批量装备通过行锁与事务内校验控制容量；订单、支付、取消和核销使用业务唯一键、请求指纹、部分唯一索引和状态历史保证重复请求不会产生重复副作用。前端已经贯通注册登录、住宿发现与报价、购物车、创建订单、模拟支付、我的订单、详情和整单取消。

截至 2026-12-22，默认后端测试 21/21、真实 PostgreSQL 集成测试 249/249、前端 Node 测试 22/22、lint 和生产构建均通过；数据库迁移为 V1–V10，并已在**全新空库**上验证 10 个迁移全部成功。创建订单 HTTP 并发幂等 JMeter 已完成 1,000 样本并归档原始 JTL；客户侧住宿主流程已在干净库上以真实 API 走通报价→下单→支付→取消全链路，并补齐 ER 图、架构图、16 张关键页面截图和主流程演示视频。当前仍未完成套餐成交、统计 Dashboard、管理端 CRUD、长稳态与资源监控，因此本文是可评审报告而非最终验收声明；未完成范围及其裁剪口径见第 9 节。

**关键词：** PostgreSQL；Flyway；时间排斥约束；统一订单；幂等；并发控制；React；Spring Boot

## 1. 项目背景与目标

度假营地同时经营住宿、日营、滑雪课程、缆车、装备等具有不同时间粒度和库存形态的服务。若每类服务独立建设用户、订单和支付模型，系统会产生重复身份、重复结算和状态不一致。项目目标因此不是简单制作若干静态页面，而是建立统一的数据模型和事务边界，使“价格、订单、支付、资源占用和履约”能够被数据库约束和应用事务共同验证。

系统面向三类参与者：游客可读取公开目录、可用性和报价；顾客可以注册登录、下单、模拟支付、取消并查看自己的订单；管理员负责资源、价格、容量、装备、核销和统计。课程范围采用单体部署，不引入微服务、Redis、消息队列、真实支付或真实天气 API，避免把重点从数据库设计转移到基础设施堆叠。

具体目标如下：

1. 使用唯一用户体系、认证体系、订单主表和库存事实来源。
2. 支持多间住宿及多类冬季活动、装备进入同一订单，并保证任一资源冲突时整单回滚。
3. 由服务端重新报价并保存成交快照，历史订单不随规则变化。
4. 通过数据库约束、事务锁与幂等键避免重叠预订、容量超卖和重复支付/取消/核销。
5. 提供响应式前端及 Loading、Empty、Error、Success 状态，并只消费受版本控制的 API。
6. 使用 Flyway、自动化测试和审计证据保证实现可复现、可检查。

需求细目见[系统需求说明](../REQUIREMENTS.md)，已知未完成项见[任务板](../TEAM_TASK_BOARD.md)和[问题清单](../audit/ISSUES.md)。

## 2. 总体架构

系统采用模块化单体。浏览器只访问 `/api/v1/**`；Controller 负责协议、DTO 校验和权限入口；Application 层负责用例编排与事务；Domain 层保存不依赖框架的规则；Infrastructure 层以 MyBatis Mapper 和 Adapter 实现持久化端口；PostgreSQL 承担不可绕过的主外键、检查、唯一、排斥和并发约束。

![系统架构总览](figures/fig-2-1-architecture.png)

*图 2-1　系统架构总览：前端 → API/安全边界 → 应用与领域模块 → 基础设施 → PostgreSQL*

```mermaid
flowchart LR
    FE[React + TypeScript] --> API[Controller / DTO / Security]
    API --> APP[Application Services / Transactions]
    APP --> DOM[Domain Rules]
    APP --> PORT[Persistence Ports]
    PORT --> MYB[MyBatis Adapters]
    MYB --> PG[(PostgreSQL)]
    FLY[Flyway V1-V10] --> PG
```

上图源码同时提供 Mermaid 版本，便于在支持 Mermaid 的评审工具中直接渲染。

![模块依赖图](figures/fig-2-2-module-dependencies.png)

*图 2-2　模块依赖图（单向，无环）*

![部署视图](figures/fig-2-3-deployment.png)

*图 2-3　部署视图：浏览器 → Vite 构建产物 → Spring Boot :8080 → PostgreSQL*

后端划分为 `identity`、`catalog`、`pricing`、`booking`、`order`、`payment`、`lodging`、`winter-activity`、`rental`、`verification` 和 `reporting` 十一个逻辑模块。其中 `booking` 是跨模块预订编排中心，但不拥有独立业务主表；订单、支付、住宿占用、冬季容量和装备租赁分别由对应模块维护。ArchUnit 自动检查 Controller 不得调用 Mapper、Domain 不得依赖 Spring/MyBatis/HTTP，以及模块不得跨界调用其他模块的持久化实现。

安全方面使用 Spring Security 与短时效 JWT。公开接口显式加入白名单，其余路径默认要求认证；管理路径要求 `ADMIN`；订单查询、支付和取消还需要服务端对象所有权检查。数据库密码与 JWT 密钥仅从环境变量注入，SQL 使用 MyBatis `#{}` 参数绑定。详细架构和 ADR 见[系统架构](../ARCHITECTURE.md)。

## 3. 数据库概念与逻辑设计

### 3.1 核心实体关系

身份部分由 `app_user`、`role`、`user_role` 组成。营地目录由 `campground`、`resource_type`、`resource_unit`、开放规则和维修区间组成。价格由基础价、`price_rule` 及星期/指定日期关联表组成。交易中心使用 `customer_order`、`order_item`、`payment`、价格快照和状态历史；不同资源占用分别进入 `lodging_reservation`、`ski_booking`、`lift_booking` 和 `equipment_rental`，没有创建平行订单系统。

订单与资源占用采用“一张统一订单 + 多个专属占用关系”。这样既能统一结算和取消，也能让住宿时间段、票务容量和装备资产使用适合自身的约束。订单中的名称、价格、规则解释和联系人是有意保留的历史快照，不随主数据变化；这种受控冗余服务于审计，而不是违反规范化设计。

关系模式已分析到第三范式：用户与角色多对多拆分；资源类型与具体资源拆分；价格规则的星期和指定日期使用关联表；订单主表不保存多组可空资源外键；装备型号与具体资产分离。完整 ER 图、基数和关系模式见[数据库设计](../design/DATABASE_DESIGN.md)。

![概念 ER 图](figures/fig-3-1-er-diagram.png)

*图 3-1　概念 ER 图（由 `docs/design/DATABASE_DESIGN.md` 的 Mermaid 源渲染，共 30 条关系）*

该 ER 图覆盖身份（`APP_USER`/`ROLE`/`USER_ROLE`）、营地目录（`CAMPGROUND`/`RESOURCE_TYPE`/`RESOURCE_UNIT`/`PRICE_RULE`）、交易中心（`CUSTOMER_ORDER`/`ORDER_ITEM`/`PAYMENT`/`ORDER_STATUS_HISTORY`）、四类资源占用（`LODGING_RESERVATION`/`SKI_BOOKING`/`LIFT_BOOKING`/`EQUIPMENT_RENTAL`）、价格快照（`PRICE_SNAPSHOT_LINE`）、核销（`VERIFICATION_TOKEN`/`VERIFICATION_EVENT`）与套餐（`ORDER_PACKAGE`/`PACKAGE_OFFER`/`PACKAGE_COMPONENT`）全部实体及基数。

### 3.2 数据类型与时间语义

主键统一使用 `bigint identity`，金额使用 `numeric(12,2)`，币种固定 `CNY`。数据库时刻使用 `timestamptz`，API 使用带偏移 ISO-8601 字符串，业务日期使用 `YYYY-MM-DD`。所有占用区间采用半开区间 `[start,end)`，因此前一位顾客的退房时刻可以等于下一位顾客的入住时刻而不冲突。

住宿和装备精确租期使用 `tstzrange`。开放规则中的营业时钟使用 `time`，结合营地业务日期和 `Asia/Shanghai` 解释。该设计避免把 JVM 时区、数据库会话时区和真实绝对时刻混为一谈。

### 3.3 Flyway 迁移

Flyway 是唯一数据库结构迁移入口。当前 V1–V10 依次覆盖身份、营地资源、价格、统一订单与支付、住宿占用、订单联系人、冬季活动、缆车价格、核销失败审计和装备体系。已经进入 `develop` 的迁移不再原地编辑；后续结构变化只能新增版本。迁移位置为 `backend/src/main/resources/db/migration/`。

## 4. 关键数据库技术

### 4.1 住宿时间排斥约束

住宿的有效占用状态为 `HELD`、`CONFIRMED`、`IN_USE`。数据库使用 `btree_gist` 和部分 GiST 排斥约束，禁止同一 `resource_unit_id` 的有效 `stay_period` 相交；`RELEASED` 不参与谓词，因此取消或过期后资源可再次预订。该约束是最终一致性防线，即使两个请求同时通过应用层可用性查询，也只有不冲突的写入能够提交。

真实 PostgreSQL 并发测试曾以 100 个线程抢同一住宿资源，结果为 1 个成功、99 个冲突，且没有残留脏订单。这个结果证明“查询可用”不是锁定库存，最终裁决仍由事务和数据库约束完成。

### 4.2 容量库存与固定锁顺序

滑雪场次、缆车时段和批量装备具有容量而不是具体房间号。应用在事务中使用 `SELECT ... FOR UPDATE` 锁定容量或库存行，检查剩余量后更新。混合购物车按住宿资源、滑雪场次、缆车时段、批量装备型号、具体资产的固定顺序加锁，降低交叉购物车死锁概率；任一项目失败时整个事务回滚。

### 4.3 幂等、请求指纹与部分唯一索引

订单创建使用 `(user_id, create_idempotency_key)` 唯一键；模拟支付使用 `(order_id, idempotency_key)`；取消和核销也具有幂等边界。服务端保存请求指纹：相同键、相同请求返回既有结果，相同键、不同请求返回 `IDEMPOTENCY_CONFLICT`。支付表的部分唯一索引保证一张订单最多一条 `SUCCEEDED` 记录；核销事件的部分唯一索引保证同一令牌最多一次 `ACCEPTED`，即使不同管理员使用不同幂等键并发核销也不能双成功。

### 4.4 装备租赁与维修跨表串行化

单件资产租赁和维修分别保存在租赁资产表与维修表，因此单张排斥约束无法跨表检查。系统采用共同的 `equipment_model` 行锁作为串行化点：预订、手工维修和损坏归还建立维修前都先锁型号，再按资产编号锁定并检查另一张区间表。真实并发测试验证预订与维修竞争同一资产时恰好一方成功、一方得到业务冲突。库存流水禁止更新和删除，用于解释资产进入/离开维修、预留、取件和归还过程。

## 5. 主要业务实现

### 5.1 注册、登录与授权

邮箱注册时执行规范化和唯一性校验，密码使用 BCrypt 强哈希。登录成功签发 30 分钟 JWT；顾客和管理员权限在后端校验。前端实现安全 `returnTo`，只允许应用内路径，避免开放重定向。真实联调已经覆盖注册、登录、`users/me`、错误密码、会话恢复、顾客访问管理入口被拒绝等路径。

### 5.2 住宿搜索、报价与创建订单

游客按模式、日期、人数和资源类型查询可用资源。查询会排除停用资源、维修和有效占用，但返回结果只是快照。结算时后端重新计算逐日价格，选择唯一最高优先级规则；最高优先级并列时返回价格规则冲突，不按主键或创建时间静默选胜者。创建订单在一个事务中写订单、明细、价格快照和住宿占用，客户端的预期总额只用于发现价格变化，不能成为成交金额权威。

### 5.3 模拟支付、取消与过期

模拟支付只产生课程项目内部记录，不连接真实网关。失败支付保留订单待支付状态；新幂等键可以再次尝试；成功后订单、明细和占用在同一事务中转为确认状态。整单取消要求尚未开始履约，已支付订单进行模拟退款，并原子释放全部占用。定时任务使用 `FOR UPDATE SKIP LOCKED` 领取过期待支付订单，支持多实例竞争且不会重复释放。

2026-12-03 的前端收尾验证使用一次性待支付订单完成最终取消：页面显示“已取消”，数据库中订单和订单项为 `CANCELLED`、住宿占用为 `RELEASED`，取消历史恰好一条。完整无订单态和后端不可达错误态也经过真实浏览器验证。

### 5.4 核销与装备履约

滑雪票和缆车支付成功时按数量生成核销令牌。数据库只保存 SHA-256 摘要，明文只在首次成功支付响应中交付；核销事务锁定令牌，校验有效期、状态和时段，随后更新状态并写事件。装备只有已支付确认订单才能取件；取件使订单项进入 `IN_USE` 并阻断整单取消，归还后进入 `FULFILLED`。损坏归还可建立维修，但若与未来有效租赁冲突则整次事务回滚。

## 6. 前端实现

前端使用 React、TypeScript strict、Vite、Ant Design、React Router、Axios 和 ECharts。Alpine Clarity 设计体系统一颜色、间距和状态表达；页面与布局按路由懒加载。API 客户端统一处理响应信封、认证失效和业务错误，不在页面重复手写公共 DTO。

当前真实页面包括登录/注册、住宿列表、住宿详情、购物车结算、模拟支付、我的订单、订单详情、403 和 404。订单列表的订单号/状态筛选明确只作用于当前服务端分页数据，因为公共 API 尚未提供全量筛选参数。一次性核销码只保存在当前 JavaScript 内存会话，不写入 localStorage，也不伪造刷新后的恢复能力。

生产构建共转换 3204 个模块，入口 JavaScript 为 495.77 kB（gzip 168.71 kB），尚未触发 500 kB 警告，但已接近阈值，后续管理端和图表继续增加时需要进一步按业务路由拆分。

## 7. 测试与性能证据

项目把测试结果分为 `PASS`、`FAIL`、`NOT RUN` 和 `UNVERIFIED`，不以代码阅读替代执行结果。最新门禁如下：

| 范围 | 结果 | 说明 |
|---|---:|---|
| 后端默认测试 | 21/21 PASS | 单元、异常、安全配置、8 条 ArchUnit 规则 |
| PostgreSQL 集成 | **249/249 PASS** | 2026-12-22 复跑，PostgreSQL 16.16，Flyway V1–V10/schema v10，03:35 min，退出码 0 |
| 干净库 V1→V10 迁移 | **PASS** | 全新空库执行 10 个迁移全部 `success=true`，产出 41 表 / 3 排斥约束 / 109 检查约束 / 59 外键 / 6 个 GiST 索引 |
| 主流程真实 API 贯通 | **PASS** | 报价 616.00 → 创建订单 201 → 同键重放幂等 → 模拟支付 SUCCEEDED → CONFIRMED → 取消 CANCELLED |
| 前端 Node 测试 | 22/22 PASS | 守卫、认证规则、搜索时间、支付/取消规则、四态；合并后 develop 复跑 |
| 前端 lint | PASS | 0 warning / 0 error |
| 前端生产构建 | PASS | 3204 modules，无 500 kB 警告 |
| UI-03 浏览器 | PASS | 空态、网络错误、订单详情、最终取消、移动端；2026-12-22 复验截图见第 8 节 |

### 7.1 干净环境从 V1 到 V10 的完整迁移

为验证“迁移可在干净数据库从 V1 全量成功执行”这一约束，2026-12-22 新建空库 `snowfield_clean_v1v10`（`CREATE DATABASE` 后表数为 0），再由应用启动时的 Flyway 执行完整迁移链：

```text
Current version of schema "public": << Empty Schema >>
Migrating schema "public" to version "1 - baseline"
Migrating schema "public" to version "2 - campground and resource"
Migrating schema "public" to version "3 - price rules and calendar"
Migrating schema "public" to version "4 - order and payment"
Migrating schema "public" to version "5 - lodging reservation"
Migrating schema "public" to version "6 - order contact snapshot"
Migrating schema "public" to version "7 - winter activity and verification"
Migrating schema "public" to version "8 - lift slot price"
Migrating schema "public" to version "9 - verification failure code"
Migrating schema "public" to version "10 - equipment and package component"
Successfully applied 10 migrations to schema "public"
```

随后校验元数据：`flyway_schema_history` 中 1–10 全部 `success=true`；`pg_tables` 统计 41 张业务表；`pg_constraint` 中排斥约束 3 条、检查约束 109 条、外键 59 条；GiST 索引 6 个。原始日志见 `docs/testing/results/2026-12-22/clean-db-v1-v10-migration.log`。

### 7.2 干净环境完整主流程

在上述干净库上写入最小可成交目录数据（1 营地 / 5 类住宿 / 15 个资源单元 / 105 条开放规则 / 1 条周末加价规则），然后以真实 HTTP 调用完成全流程，不写入任何伪造订单：

| 步骤 | 结果 |
|---|---|
| `GET /campgrounds` | 200，返回「雪野营地四季度假区」 |
| `GET /resource-types?campgroundId=N` | 200，返回 5 类资源（草地/平台/房车/民宿/木屋） |
| `GET /availability/resources` | 200，2 晚窗口返回 15 个可用资源 |
| `POST /quotes` | 200，服务端报价 `616.00` |
| `POST /orders` | 201，订单 `PENDING_PAYMENT`，`616.00` |
| 同幂等键重放 | 200，返回同一订单（**幂等成立**） |
| `POST /orders/{id}/payments/simulate` | 200，`SUCCEEDED`，生成支付单号 |
| `GET /orders/{id}` | 200，状态 `CONFIRMED` |
| `POST /orders/{id}/cancel` | 200，状态 `CANCELLED` |

该流程还顺带验证了**价格变化保护**：当客户端以旧价格 `560.00` 提交时，服务端返回 `409 PRICE_CHANGED` 并给出 `newTotal=616.00`，证明成交金额不以客户端值为权威。

### 7.3 性能证据（未完成的对照实验）

性能方面已经保存 1 千、1 万、5 万规模 SQL 执行计划，并验证 1 万条住宿占用中 80% 集中到热点资源时，冲突查询仍使用 GiST 排斥索引。JMeter 已覆盖健康接口、支付幂等/失败重试和创建订单 HTTP 同键并发重放。创建订单正式档为 100 线程、每线程 10 次，共 1,000 样本，0 错误；响应为 1 次 201 和 999 次 200，数据库最终只有 1 张订单、1 个明细和 1 条住宿占用。平均响应 366.576 ms，P95 为 1,247 ms，P99 为 1,251 ms。

**该结果仍是单机、热缓存、短时场景；长稳态、资源监控和优化前后对照尚未完成**（见第 9 节），不能解释为生产 SLA。完整原始证据见[测试证据](../audit/TEST_EVIDENCE.md)、[创建订单 JMeter 摘要](../testing/results/2026-12-03/create-order-idempotency-1000/SUMMARY.md)和[已归档 EXPLAIN 输出](../testing/results/2026-11-29/perf-baseline-skewed-scale-10000.txt)。

## 8. 系统运行截图与演示

以下截图全部来自 **2026-12-22 在干净库 `snowfield_clean_v1v10`（Flyway V1→V10 全新迁移）上运行的真实系统**，后端 `:18080`、前端 `localhost:5173`，无任何静态 Mock 或手工拼图。截图脚本见 `scripts/demo/capture-pages.mjs`，可复现。

### 8.1 认证与权限

| 截图 | 说明 |
|---|---|
| ![登录页](screenshots/01-login.png) | 账户登录页，JWT 认证入口 |
| ![注册页](screenshots/02-register.png) | 注册页，含密码强度与确认密码校验 |
| ![登录后跳转](screenshots/03b-after-login.png) | 登录成功后按 `returnTo` 跳转「我的订单」 |
| ![403](screenshots/12-admin-forbidden.png) | 顾客访问管理端被拒绝（403） |
| ![管理员登录](screenshots/12b-admin-login.png) | 管理员登录入口（独立入口） |
| ![管理端占位](screenshots/12c-admin-placeholder.png) | 受保护管理路由：因契约未冻结，页面明确标注「待契约补足」，不制作假表单 |
| ![404](screenshots/13-not-found.png) | 404 页面 |

### 8.2 住宿搜索与报价

| 截图 | 说明 |
|---|---|
| ![住宿搜索](screenshots/04-stay-search.png) | 营地 / 到店日期 / 离店日期 / 住宿模式 / 人数 / 资源类型筛选，展示服务端实时可用性快照 |
| ![住宿报价](screenshots/05-quote.png) | 报价页：服务端逐日计算，标注「查询与报价不建立占用」 |

> 住宿搜索中的**营地下拉框**是本版本修复项（PR #19）：修复前前端固定使用首个营地，多营地环境下必然查错营地并显示空结果。

### 8.3 订单、支付与取消

| 截图 | 说明 |
|---|---|
| ![我的订单](screenshots/06-orders-list.png) | 订单列表：已确认与待支付并行展示，含支付截止时间；筛选明确标注「仅作用于当前页」 |
| ![待支付详情](screenshots/07-order-detail-pending.png) | 订单详情 `PENDING_PAYMENT`，展示逐日价格快照与规则解释 |
| ![模拟支付](screenshots/08-payment.png) | 模拟支付页（不接入真实支付网关） |
| ![支付成功](screenshots/10-order-confirmed.png) | 支付成功后订单 `CONFIRMED` |
| ![取消后](screenshots/14-order-cancelled.png) | 整单取消后 `CANCELLED`，占用释放、模拟退款同步标记；可见逐日价格解释「周末加价 20%（MULTIPLIER）：1.20」 |
| ![取消后列表](screenshots/15-orders-after-cancel.png) | 订单列表状态已更新为已取消 |

### 8.4 主流程演示视频

视频 `docs/report/video/main-flow-clean-db-v1-v10.mp4`（1280×800，20.9 秒，H.264）记录在**干净库 V1→V10** 上从零走完的主流程，共 14 个步骤：

```text
① 首页 → ② 登录页 → ③ 填写凭据 → ④ 登录成功（我的订单为空）
→ ⑤ 住宿搜索 → ⑥ 住宿报价 → ⑦ 服务端报价 616.00
→ ⑧ 创建订单成功（201 / PENDING_PAYMENT） → ⑨ 订单详情待支付
→ ⑩ 模拟支付页 → ⑪ 支付成功 CONFIRMED
→ ⑫ 整单取消（占用释放） → ⑬ 订单列表已取消 → ⑭ 顾客访问管理端被拒绝
```

每步截图与 URL 对照见 `docs/report/video/main-flow-steps.md`；录制脚本 `scripts/demo/record-main-flow.mjs`，可重复运行复现。

> 说明：由于本机无屏幕录制软件，该视频由「真实浏览器逐步骤截图 + 步骤字幕 + ffmpeg 编码」生成，**每一步都是真实操作产生的画面**，不是动画模拟；但它不是连续录屏，这一限制如实标注。

## 9. 已知问题、未完成范围与裁剪说明

### 9.1 本次已完成（可答辩）

| 项目 | 证据 |
|---|---|
| 统一订单 + 四类资源占用数据模型 | 干净库 V1→V10：41 表 / 3 排斥约束 / 109 检查 / 59 外键 |
| 住宿时间排斥、容量锁、幂等与部分唯一索引 | 249 个 PostgreSQL 集成测试全通过 |
| 客户侧住宿纵向切片（搜索→报价→下单→支付→取消） | 第 8 节截图 + 主流程视频 + 真实 API 全链路 |
| 权限体系（顾客 / 管理员分离） | 403 截图、JWT 测试、ArchUnit |
| 迁移可复现性 | 空库 10 个迁移 `success=true`，可重复执行 |

### 9.1.1 2026-12-23 增量验证（D-031 功能分支）

摘要、截图和结论保留 12 月 22 日发布基线。后续版本已实现管理端订单分页筛选、详情与取消、资源运营状态、房态月历及价格规则维护。顾客和管理员订单详情均接入装备投影。预订与状态变更共用资源行锁，规则发布在营地锁内校验最高优先级唯一性。PostgreSQL 测试套件 257/257、前端 25/25，包含并发停用与预订互斥、已支付订单历史金额保持不变、冲突回滚。见 [TE-20261223-06](../audit/TEST_EVIDENCE.md)。2026-12-24，负责人确认 [§7.1 六步浏览器验收](../testing/results/2026-12-24/manual-d031/SUMMARY.md) 通过，归档 27 张截图。调价后已支付订单保留 1,280 元，取消释放后的新报价为 1,680 元。10 条预期拒绝日志与 1 条独立工具误探分开记录。该订单不含装备。

### 9.1.2 2026-12-24 运营统计（D-030 功能分支）

V11 新增七个只读视图，按北京时间汇总全站数据。订单按创建日计，模拟实收按支付日统计当前未退款的成功支付（含押金）。退款会改变原支付日的数字。滑雪票、课程与缆车按场次日展示当前占用名额和成功核销人次。订单金额和核销分别聚合，避免一张订单关联多条明细时重复累计。

过夜预订率为已确认或履约间夜占估算供给间夜的比例，退房日不计；供给取已订间夜与符合当前开放、维修条件间夜的并集。装备利用率按实际取还件秒除以可租件秒，未归还计算到查询时。历史状态和批量库存缺少完整快照，供给依赖当前配置。无分母显示“—”。负责人于 2026-12-24 确认看板验收通过（TE-20261224-04），未附分项截图。

### 9.2 明确未完成（不得在答辩中表述为已完成）

| 未完成项 | 现状与原因 | 裁剪口径 |
|---|---|---|
| 套餐目录、套餐成交与优惠分摊 | 表结构已在 V10 建立（`package_offer`/`package_component`），但无成交编排与前端 | 表述为「**数据模型已就绪，业务未实现**」 |
| 管理端完整功能 | D-031 住宿运营、D-030 看板已验收。D-033 接入核销、租赁取还、报损、维修与库存查询。开放规则、资源新建和冬季容量仍待接入 | D-033 自动化见 TE-20261224-07，浏览器待验收 |
| 冬季页面人工验收 | D-032 顾客端已接入，定向 HTTP 测试验证五项订单 1,820 元，一次支付、三枚核销码 | 负责人确认整体通过，未附分项记录；管理端核销待接入 |
| UI-02 住宿冲突/完整空态浏览器证据 | 已覆盖空态与网络错误态，但冲突态未截图 | 标注 `PARTIAL` |
| JMeter 长稳态、资源监控、优化前后对照 | 仅完成短时 1,000 样本并发幂等档 | 表述为「**短时证据，非长稳态**」，不推论 SLA |
| 真实支付、真实天气 API、AI 功能 | 课程范围**明确排除** | 表述为「**有意裁剪**」 |

### 9.3 有意裁剪的技术范围（设计决策，非缺陷）

1. **不引入微服务**：课程重点是数据库一致性，模块化单体足以验证事务边界与排斥约束。
2. **不引入 Redis / 消息队列**：库存权威来自 PostgreSQL 约束与行锁，缓存只会掩盖问题。
3. **不使用 ORM 自动建表**：Flyway 是唯一结构入口，结构变更可复核、可重放。
4. **不做真实支付**：模拟支付清晰标注，避免真实资金流。
5. **不编造历史订单**：所有订单均由真实 API 在干净库中产生。

## 10. 总结

本项目围绕数据库课程设计的核心目标，把统一订单、不同库存形态、时间区间冲突、并发容量、幂等和历史审计落实到可执行的 PostgreSQL 约束和事务中，而不是只停留在 ER 图。模块化单体和明确的数据所有权降低了跨模块直接访问 Mapper 的风险；Flyway 保证结构演进可追溯；真实 PostgreSQL 集成测试和浏览器联调为主要结论提供了可复核证据。

截至 2026-12-22，后端事务与数据库一致性、客户侧住宿预订纵向切片已达到可演示、可复核状态：干净库 V1→V10 迁移、249 个集成测试、主流程全链路与关键页面截图均已归档。剩余风险集中在**交付完整性**而非核心正确性：管理端、套餐成交与统计受契约冻结流程约束尚未实现，性能长稳态证据不足。最终答辩必须继续保持「未运行不写通过、未实现不写完成」的证据边界。

## 参考资料

1. PostgreSQL Documentation：Range Types、Exclusion Constraints、Explicit Locking、Partial Indexes。
2. Spring Boot / Spring Security 官方文档。
3. MyBatis 官方文档。
4. Redgate Flyway 官方文档。
5. React、Vite、Ant Design、Apache JMeter 官方文档。
6. 项目内部[架构设计](../ARCHITECTURE.md)、[数据库契约](../DATABASE_CONTRACT.md)、[API 契约](../API_CONTRACT.md)、[枚举契约](../ENUMS.md)和[业务流程](../design/BUSINESS_FLOWS.md)。

## 附录：最终提交前待补材料

- [x] 课程名称、学生、学号、提交日期等封面字段（**指导教师、班级待本人填写**）。
- [x] 最终 ER 图和系统架构图渲染截图（`docs/report/figures/`，4 张 PNG，含 Mermaid 源）。
- [x] 登录、住宿搜索、报价、支付、订单详情、取消、管理端关键页面截图（`docs/report/screenshots/`，16 张）。
- [x] JMeter 创建订单短时并发幂等结果表与代表性原始 JTL。
- [ ] JMeter 长稳态、资源监控和优化前后对照（**仍待执行**，见 9.2）。
- [x] 干净环境从 V1→V10 迁移、启动前后端并完成主流程的视频与逐步截图（`docs/report/video/`）。
- [x] 未完成范围的最终裁剪说明和答辩口径（第 9 节）。

### 附录 A：复现命令

```powershell
# 1. 干净库迁移（全新空库）
docker exec -e PGPASSWORD=<pwd> snowfield-db psql -U snowfield -d postgres -c "CREATE DATABASE snowfield_clean_v1v10"
$env:SPRING_DATASOURCE_URL='jdbc:postgresql://127.0.0.1:5533/snowfield_clean_v1v10'
java -jar backend/target/snowfield-backend-0.0.1-SNAPSHOT.jar   # Flyway 自动执行 V1..V10

# 2. 最小演示目录数据（非契约、非迁移）
docker exec -i snowfield-db psql -U snowfield -d snowfield_clean_v1v10 < scripts/demo/demo-seed.sql

# 3. 主流程真实 API 验证
node scripts/demo/verify-demo-api.mjs

# 4. 页面截图 / 视频（需先启动前端 localhost:5173 与 CDP Chrome）
node scripts/demo/capture-pages.mjs
node scripts/demo/record-main-flow.mjs

# 5. 全量集成测试
cd backend; $env:SNOWFIELD_TEST_DB_URL='jdbc:postgresql://127.0.0.1:5533/snowfield_test'; .\mvnw.cmd -B -Pdb test
```
