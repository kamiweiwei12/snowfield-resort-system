# 单人主责与公共契约流程

自 2026-12-01 起，朱承威（`kamiweiwei12`）为执行负责人，负责实现、测试、契约裁定、集成和交付。袁顺熙（`Janovo2117`）为 GitHub 协作者；其提交、Review 或 Approve 均为可选输入，不构成项目内门禁。2026-12-23 的真实协作记录：`Janovo2117` 独立 Approve 版本 PR #20（被审提交 `ad5b686`，review id `6474294277`，合并提交 `e190dc2`），并提交 PR #24（资源类型缺参校验修复，已批准后关闭、未合并）。独立 Review 须记录 reviewer、提交 SHA、时间与 review id；负责人自审不得写成独立 Review。

## 分支模型

```text
main ─────────────── 可提交/演示版本
  └─ develop ─────── 日常集成
       ├─ feature/database-core
       ├─ feature/booking-pricing
       ├─ feature/frontend
       ├─ feature/ski-lift
       └─ feature/equipment
```

当前仓库从空目录初始化。第一份基线提交先落在 `main`，随后创建 `develop`；后续开发不得直接提交 `main`。

## 职责矩阵

| 领域 | 执行负责人 | 协作者（可选） | 决策门禁 |
|---|---|---|---|
| 数据库总体/迁移 | 朱承威 | 可选意见 | 负责人决策记录 + PostgreSQL 证据 |
| 用户/权限/订单/价格 | 朱承威 | 可选意见 | 契约同步 + 权限/事务测试 |
| 前端公共层 | 朱承威 | 可选意见 | API 类型同源 + lint/build/页面状态验证 |
| 滑雪票/课程/缆车 | 朱承威 | 可选意见 | 容量事务与并发证据 |
| 装备/取还/维修 | 朱承威 | 可选意见 | 库存流水、占用与并发证据 |
| 测试/报告/演示 | 朱承威 | 可选意见 | 可复现证据与完整 diff 自审 |

成员身份：朱承威（24325352）为执行负责人；袁顺熙（24325311）为协作者（2026-12-23 已有真实 Approve 与提交记录）。任务实际归属以 `TEAM_TASK_BOARD.md` 为准。

## Flyway 版本占用

- 每个 PR 开始前在任务看板声明版本范围。
- 迁移由执行负责人顺序编号；合并前仍按依赖核对未合并文件。
- 已合并迁移永久不可编辑。
- 公共表变更只能由 `feature/database-core` 或经项目负责人书面确认的 PR 完成。

## PR 门禁

PR 描述必须包含：目标、契约影响、迁移、测试命令与结果、截图/日志、风险、回滚方式。负责人自审与公共契约批准必须显式记录；第二成员审查可选。

日常feature PR合并到 `develop`；只有完成里程碑并通过回归后，才从 `develop` 向 `main` 发版本PR。不得直接 push 共享分支。2026-12-01 经项目负责人明确授权，`develop` 的必需批准数已从 1 调整为 0；`enforce_admins=true`、禁止强推、禁止删除等保护继续保留。负责人仍须通过 PR、自审、测试和文档证据完成集成，不得把“平台允许合并”写成“已验证可合并”。`main` 仍要求 1 个 approving review 且 `enforce_admins=true`；2026-12-23 版本 PR #20 由 `Janovo2117` 独立 Approve 后合并，不得自批、不得绕过。

## 契约变更

发现契约不足时先提交文档变更，不允许前端先猜字段或后端静默改名。兼容性变更同步更新数据库、MyBatis、DTO、OpenAPI、前端类型、测试和 CHANGELOG。

## 冲突避免

- 不并行修改同一个 Flyway 文件；发现协作者已有真实改动时先停止并核对。
- `API_CONTRACT.md`、`DATABASE_CONTRACT.md`、`ENUMS.md` 由项目负责人修改并完成可复核自审；独立审查可选。
- 大型页面和后端模块按目录归属；共享组件用小 PR 提前合并。

## Definition of Done

实现与契约一致；迁移可从空库执行；自动测试通过；并发相关功能有 PostgreSQL 真实测试；文档和 CHANGELOG 更新；Diff 无秘密、生成物或无关改动；负责人自审已记录。若有独立 Review，单独记录但不作为完成条件。

## 队友首次接入

```bash
git clone https://github.com/kamiweiwei12/snowfield-resort-system.git
cd snowfield-resort-system
git switch develop
git pull --ff-only
git switch -c feature/<task-name>
```

仓库当前名称为 `snowfield-resort-system`。若所有者以后在 GitHub 改名，成员应执行 `git remote set-url origin <new-url>`，不得重新初始化仓库。

## 每次开发开始

```bash
git fetch origin
git switch develop
git pull --ff-only
git switch -c feature/<task-name>
```

开始编码前阅读 `AGENTS.md`、任务涉及的三份公共契约和 `TEAM_TASK_BOARD.md`。Mock和本地DTO不能偏离契约。

## 提交与PR

```bash
git status
git diff --check
git add <明确文件>
git commit -m "type(scope): summary"
git push -u origin feature/<task-name>
```

在 GitHub 创建目标为 `develop` 的 PR。协作者可检查契约、迁移、测试证据和 Diff（可选，不是门禁）；合并后由负责人按需删除已合并的远端 feature 分支。出现冲突时由实际了解两侧语义的成员在 feature 分支解决，不使用强推覆盖共享历史。

## 双Codex协作检查

1. 开始任务时把当前分支、目标任务ID和适用契约告知Codex。
2. Codex必须先读取仓库 `AGENTS.md`，不能仅依赖聊天中的旧设计。
3. 数据库变化只通过新的Flyway文件；不得修改已合并迁移。
4. 契约变化先做文档PR，再实现或在同一有序PR中同步全部消费者。
5. 发现另一分支已经实现同一概念时停止新增，先共同选择一个模型。
