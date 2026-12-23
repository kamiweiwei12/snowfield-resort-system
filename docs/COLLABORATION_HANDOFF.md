# 协作伙伴上手说明（COLLABORATION_HANDOFF）

> 状态：`ACTIVE` · 核查时间：2026-12-23 10:57–11:35 +08:00 · 核查人：朱承威（`kamiweiwei12`，项目唯一执行负责人）
> 本文只描述**截至核查时间可复核的真实状态**；`UNKNOWN` / `NOT RUN` 不得被读成 `PASS`。
> 本文**不是**独立第二人 Review，也不能替代 `AGENTS.md` 与 `.agents/skills/*` 的门禁。

---

## 0. 一句话现状

后端与数据库主线（住宿、滑雪票/课程、缆车、装备、核销、模拟支付）已在 `develop` 闭环并通过真实 PostgreSQL 全量测试；前端已完成顾客侧住宿发现→下单→支付→我的订单链路；课程报告材料（图、截图、视频、干净库证据）已齐全。**当前唯一阻塞项是版本发布 PR #20 因 `main` 分支保护等一个 approving review 而无法合并**；此外套餐成交、统计 Dashboard、管理端房态/价格、JMeter 长稳态仍未完成。

---

## 1. 仓库与分支事实（2026-12-23 核查）

| 项目 | 真实状态 |
|---|---|
| 仓库 | <https://github.com/kamiweiwei12/snowfield-resort-system>（public 之外需授权；协作者见 §7） |
| `origin/main` | `b9a6313`（Merge PR #14，2026-12-03），**落后 develop 13 个提交** |
| `origin/develop` | `5db0b4f`（Merge PR #23） |
| `origin/release/2026-12-22` | `5db0b4f`，与 develop 无差异（`git rev-list --left-right --count` → `0 0`） |
| 本地当前分支 | `release/2026-12-22`，工作树干净，与 `origin/release/2026-12-22` 一致 |
| Flyway 迁移 | `V1`–`V10`（V1 baseline … V10 equipment_and_package_component），**已进入 develop，不可编辑** |
| 公共契约版本 | `v1.0-rc`（未升级正式冻结版，见 `docs/CONTRACT_FREEZE.md`） |
| CI | 仓库**无 GitHub Actions 工作流**（`gh run list` 为空）；质量门禁全靠本地命令 + `docs/audit/TEST_EVIDENCE.md` |
| Issue | GitHub 上 **0 个 open Issue**；问题跟踪实际在 `docs/audit/ISSUES.md` |
| 分支保护 | `main`：`required_approving_review_count=1`、`enforce_admins=true`、禁强推/禁删除；`develop`：批准数已调为 0，保留管理员保护 |

**网络提示**：本机 Git 全局残留 `http.proxy/https.proxy = 127.0.0.1:10808`，该端口当前无监听。代理实际端口为 **10818**。`git` 与 `gh` 需临时指定代理，**不要改全局 Git 配置**（属治理红线）：

```powershell
git -c http.proxy=http://127.0.0.1:10818 -c https.proxy=http://127.0.0.1:10818 fetch origin --prune
$env:HTTPS_PROXY = "http://127.0.0.1:10818"; gh pr list
```

---

## 2. 任务板真实完成度（源自 `docs/TEAM_TASK_BOARD.md`）

### 2.1 已完成（DONE）
`GOV-01/02/03/07`、`INF-01~06`、`EQ-02`（装备租赁/取还/维修闭环）、`UI-01`（真实认证与权限路由）、`UI-04`（前端设计基线 + 契约核对）。

### 2.2 已完成但停留在 `IN_REVIEW`（负责人自审未收口）
`DB-01~04`、`BK-01~02`、`SKI-01`、`LIFT-01`、`VER-01`、`EQ-01`。
> 这些能力的测试证据已存在（真实 PostgreSQL 全量 249/249、并发抢订、核销并发、装备并发等），只是任务卡状态未改为 DONE。**接手者应先核对证据再改状态，不能凭本文结论直接改。**

### 2.3 进行中（IN_PROGRESS）
- `UI-02` 住宿搜索/报价/下单：主链路 + 模拟支付 + 多营地搜索修复已完成；冲突态、完整四态、浏览器错误路径待补。
- `UI-03` 我的订单：用户侧分页/筛选/详情/价格说明/支付回跳/取消已完成；**管理端房态与价格、票务核销码浏览器分支待补**。
- `PERF-01`：SQL 规模矩阵（1k/1w/5w + 80% 热点偏斜 `EXPLAIN`）、健康/支付/创建订单 JMeter 已归档；**长稳态、资源监控、优化前后对照 NOT RUN**。
- `GOV-04`：契约 v1.0-rc，待消费者实现后升级正式冻结版。

### 2.4 未开始（TODO）
- `PKG-01` 套餐目录、报价与统一订单组件（需启用 `packageSelections`，服务端展开、重算、整单原子回滚）。
- `RPT-01` 统计视图与 Dashboard（`F-03` 契约 DTO 未定义，是前置阻塞）。

### 2.5 部分完成（PARTIAL）
- `DOC-01` 课程报告：材料齐全，剩 JMeter 长稳态、封面「指导教师/班级」两项待本人填写、版本 PR 未合并。

---

## 3. 当前唯一硬阻塞：版本 PR #20

- PR：<https://github.com/kamiweiwei12/snowfield-resort-system/pull/20>，`release/2026-12-22 → main`，`mergeable=MERGEABLE`，`mergeStateStatus=BLOCKED`，`reviewDecision=REVIEW_REQUIRED`，0 条 review。
- 原因：`main` 分支保护要求 1 个 approving review 且 `enforce_admins=true`；GitHub 拒绝作者自批（`Can not approve your own pull request`）。
- PR 内容已核实：无 Flyway 新增/修改（仍 V1–V10），无 API/DTO/ENUM/DB 结构变更；包含 PR #18（Windows 保留端口启动诊断）、PR #19（多营地搜索营地选择）、PR #21（报告材料）、PR #22/#23（审计与原始日志）。
- 可选路径（**都必须先取得项目负责人明确授权**，见 `AGENTS.md` §15）：
  1. 仓库所有者本人或 `Janovo2117` 自愿在 GitHub 点击 **Approve** → 合并（最小动作，推荐）；
  2. 在明确授权下修改 `main` 分支保护（属危险操作，需留决策记录与读回证据）；
  3. 保持现状，继续在 `develop` 上开发（`main` 版本落后，报告封面需注明集成分支）。

> 前一轮已尝试 `gh pr review 20 --approve`，被 GitHub 拒绝；**未**修改保护、**未**绕过、**未**冒用他人身份。

---

## 4. 契约缺口（改代码前必须知道）

以下为 `docs/audit/ISSUES.md` 中仍 OPEN、且直接限制开发的条目。**任何契约修改都必须走 `contract-change` Skill**（数据库/API/枚举/业务流程四份事实源 + 8 项显式消费者清单同步）。

| 编号 | 级别 | 影响 |
|---|---|---|
| `F-03` | P1 | `GET /admin/statistics/overview` 无 DTO，FR-G 指标未定 → `RPT-01` 不可开工 |
| `F-04` | P1 | `/admin/resources`、`/admin/price-rules`、`/admin/orders`、`/admin/ski-sessions`、`/admin/lift-slots` 只有路径无方法/请求体/响应 → B-05/B-07/B-08/B-09/B-03 不可开工 |
| `F-05` | P2 | 无「按资源查占用/维修区间」接口 → 房态日历无法区分 `HELD`/`CONFIRMED`/维修 |
| `F-06` | P1 | 装备管理只有写动作，无 rental/asset 列表查询 → 管理端取件/归还不能操作 |
| `F-08` | P2 | `OrderItemResponse` 缺 `equipment` 子对象 → 用户订单详情看不到装备租期与状态（连带 `F-09` 逾期提示） |
| `F-10` | P2 | `POST /quotes` 只支持住宿，滑雪/缆车/装备无报价接口，而 `POST /orders` 要求 `expectedTotal` → 可能频繁 `PRICE_CHANGED` |
| `F-11`/`F-12` | P3 | `GET /price-calendar`、`GET /packages` 契约有、代码无 |
| `F-13` | P2 | `GET /equipment/models` 实现要求 `campgroundId/from/to`，但 API 契约未写 → 联调只能看代码 |
| `F-01` | P2 | `GET /orders/me` 无服务端状态/关键字筛选参数 |
| `F-02` | P1 | `OrderResponse` 不含核销码，明文仅在支付成功响应出现一次 → 刷新/换设备后无法再查看 |
| `ISSUE-20261222-01` | P2 | `GET /resource-types` 缺 `campgroundId` 返回 **500 而非 400**（`MissingServletRequestParameterException` 未映射）；建议补全局映射 + 契约测试 |

---

## 5. 本机环境搭建（Windows，可复现）

```powershell
# 0. 工具链：JDK 21、Node LTS、Docker Desktop、Git；JMeter 不入库，需自行下载
git clone https://github.com/kamiweiwei12/snowfield-resort-system.git
cd snowfield-resort-system
git switch develop && git pull --ff-only

# 1. 代理（仅当需要访问 GitHub 时，临时指定，不改全局配置）
$env:HTTPS_PROXY = "http://127.0.0.1:10818"

# 2. 环境变量
Copy-Item .env.example .env

# 3. 先查端口排除区间！本机 5433–5532 被 Windows 占用，.env 用 POSTGRES_PORT=5533
netsh interface ipv4 show excludedportrange protocol=tcp
docker compose up -d db
docker ps                       # 确认实际映射 5533 -> 5432，不要假设固定值
powershell.exe -NoProfile -ExecutionPolicy Bypass -File scripts/test-db-init.ps1   # 幂等创建 snowfield_test

# 4. 测试门禁（后端默认不连库，数据库集成必须显式 -Pdb）
Push-Location backend
.\mvnw.cmd -B test                                  # 预期 21/21 PASS
$env:SNOWFIELD_TEST_DB_URL = "jdbc:postgresql://127.0.0.1:5533/snowfield_test"
.\mvnw.cmd -B -Pdb test                             # 最近归档：249/249 PASS
Pop-Location

# 5. 前端
npm --prefix frontend install
npm --prefix frontend test      # 最近归档：22/22 PASS
npm --prefix frontend run lint  # 最近归档：0 warning / 0 error
npm --prefix frontend run build
```

> 后端启动需注入 `SNOWFIELD_DB_PASSWORD`、`SNOWFIELD_JWT_SECRET`（≥32 随机字节）；`SNOWFIELD_OPENAPI_ENABLED` 默认 `false`，本地看 Swagger 才设 `true`。
> 报告取证用脚本要求后端在 **:18080**、前端 **localhost:5173**、Chrome 以 `--remote-debugging-port=9222` 启动（见 `scripts/demo/*.mjs` 文件头注释）。

**可复现的基线证据**（不是本轮重跑，而是已归档结果）：

| 检查 | 归档结果 | 原始日志 |
|---|---|---|
| 后端默认测试 | 21/21 PASS | `docs/testing/results/2026-12-22/` |
| 真实 PostgreSQL 集成 | 249/249 PASS（0 失败/0 错误/0 跳过） | `mvn-db-test.log` |
| 干净库迁移 | V1→V10 10/10 success，41 表 / 3 排斥约束 / 109 CHECK / 59 FK / 6 GiST | `clean-db-v1-v10-migration.log` |
| 主流程真实 API | 报价 616.00 → 201 → 同键重放幂等 → SUCCEEDED → CONFIRMED → CANCELLED | TE-20261222-01 |
| 前端 | 22/22 PASS，lint 0/0，build PASS | TE-20261222-02 |

---

## 6. 上手路径建议（按价值/阻塞排序）

1. **先读**：`AGENTS.md` → `.agents/skills/project-governance/SKILL.md` → `docs/DEVELOPMENT.md` → `docs/TEAM_TASK_BOARD.md` → 本文 → 对应领域的契约文档。**不要**跳过本 Skill 直接改代码。
2. **先做低风险、高确定性的**：`ISSUE-20261222-01`（缺参 500→400 + 一条契约测试）。改动局限在全局异常处理器，不碰契约，能做完整 TDD。
3. **再做需要契约变更的**：`F-03`（统计 DTO）打头 → `RPT-01` Dashboard；或 `F-06` + `F-08`（管理端装备查询、订单装备子对象）→ 打通管理端履约与用户订单可见性。**先提交设计变更并留下负责人批准记录，再动 DTO/OpenAPI/前端类型/测试/文档。**
4. **收口已有 IN_REVIEW**：逐条核对 TE 证据后把 `DB-01~04`、`BK-01~02`、`SKI-01`、`LIFT-01`、`VER-01`、`EQ-01` 改为 DONE，或如实记录缺口。这是最省力的「进度纠正」。
5. **补 UI 空缺**：管理端房态/价格（前置 `F-04`/`F-05`）、票务核销码浏览器分支（注意 `F-02` 的一次性明文边界）。
6. **性能**：`PERF-01` 长稳态 + 资源监控 + 优化前后对照（前一阶段 NOT RUN，需如实标注）。
7. **交付**：封面「指导教师/班级」+ 版本 PR #20 合并。

---

## 7. 协作边界（硬规则，违反即回滚）

- **唯一执行负责人**：朱承威（`kamiweiwei12`）。**名义协作者**：`Janovo2117`（write 权限，Review/Approve 是自愿质量增强，**不是合入门禁**，也不是实施前置条件）。
- 分支：日常 feature PR → `develop`；只有已验证 `develop` 才可发版本 PR → `main`。不在 `main` 直接开发，不在 `develop` 直接改未批准业务。
- 每个任务先 `git fetch origin` → `git switch develop` → `git pull --ff-only` → 再从最新基线派生 `feature/*`。**禁止从过期 feature 分支继续派生。**
- 公共共享文件（`AGENTS.md`、`TEAM_TASK_BOARD.md`、OpenAPI、公共 DTO、Migration、公共类型、共享组件、ADR）改前必须查认领。
- 每轮结束必须闭环：开发日志 `docs/development-log/YYYY-MM.md`、任务板、`CHANGELOG.md`、`docs/audit/{TEST_EVIDENCE,OPERATION_LOG,SKILL_COMPLIANCE}.md`；提交前 `git diff --check` 并记录退出码。
- **禁止**：`git reset --hard`、`git clean -fd`、强推、改历史、改分支保护/权限/仓库设置、改全局 Git 配置、冒用他人身份、伪造 Review/Approve、把 `NOT RUN` 写成 `PASS`、复制开源项目代码、接入真实支付/真实天气 API/AI 功能（未经负责人确认）。
- 危险操作以上任一项：**先说明风险并取得明确授权**再执行。

---

## 8. 接手第一轮的建议动作清单（可直接照做）

```text
[ ] git -c http.proxy=... fetch origin --prune；确认 HEAD、工作树干净
[ ] 读 AGENTS.md + project-governance + 任务板 + 本文
[ ] 选一个任务 → 在任务板登记计划用的 Flyway 版本与 feature 分支名（本轮若无迁移则写「无」）
[ ] git switch -c feature/<scope> origin/develop
[ ] 实现 → 跑 §5 的门禁命令 → 记录真实结果到 TEST_EVIDENCE
[ ] 同步 CHANGELOG / 开发日志 / 任务板 / OPERATION_LOG / SKILL_COMPLIANCE
[ ] git diff --check → 提交（type(scope): summary）→ 推分支 → PR 到 develop
[ ] PR 描述写：修改范围、契约影响、测试与退出码、文档同步、风险、未完成项
```

---

## 9. 本文的证据来源

- Git：`git status -sb`、`git log --oneline`、`git rev-list --left-right --count origin/develop...origin/main` → `13 1`、`origin/develop...origin/release/2026-12-22` → `0 0`、`git ls-tree`（V1–V10）。
- GitHub（`gh`）：`gh pr list --state all`、`gh pr view 20 --json ...`（`mergeStateStatus=BLOCKED`）、`gh issue list --state all`（空）、`gh api .../collaborators`、`gh api .../branches/main/protection`、`gh run list`（空）。
- 仓库文档：`docs/TEAM_TASK_BOARD.md`、`docs/DEVELOPMENT.md`、`docs/audit/ISSUES.md`、`docs/development-log/2026-12.md`、`docs/report/COURSE_REPORT_DRAFT.md`、`scripts/demo/*`。
