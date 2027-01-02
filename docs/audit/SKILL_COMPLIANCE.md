# Skill合规记录

## SC-20261125-01

| Skill | 实际读取文件 | 适用性 | 实际执行步骤 | 验证状态 |
|---|---|---|---|---|
| skill-creator | `C:/Users/willz/.codex/skills/.system/skill-creator/SKILL.md` | 适用：本轮创建三个项目Skill | 完整读取；按名称、YAML frontmatter、范围、步骤、禁止事项、验收标准建立自包含Skill；官方validator三轮结果均记录 | PASS_WITH_RETRIES；见TE-20261125-03 |
| contract-change | `.agents/skills/contract-change/SKILL.md` | 适用：本轮修改DB/API/ENUM/业务流程和版本状态 | 创建后完整复读；检查四份事实源；恢复历史来源；将无证据选项登记为D-001/D-002；使用rc候选状态 | APPLIED；正式正确性等待人工Review |
| git-pr | `.agents/skills/git-pr/SKILL.md` | 适用：本轮提交并推送feature分支 | 创建后完整复读；确认授权分支、HEAD和远端；用语义化提交保存并推送feature；未合并、未改保护、未改历史 | APPLIED；推送证据见TE-20261125-07，Review仍待人工 |
| test-evidence | `.agents/skills/test-evidence/SKILL.md` | 适用：本轮执行文档、Skill和Git检查 | 创建后完整复读；失败与成功复测均保留；前置/静态证据记录真实命令、输出摘要、退出码；业务测试明确NOT RUN | APPLIED |
| documents/docx | 未读取 | 不适用：本轮仅修改仓库Markdown，不创建或编辑DOCX | 记录不适用原因，无执行步骤 | NOT APPLICABLE |
| Pages/Google Docs | 未读取 | 不适用：用户明确要求仓库文件，不写外部页面或云文档 | 记录不适用原因，无执行步骤 | NOT APPLICABLE |

本记录只证明列出的文件读取和项目内步骤，不证明模型隐藏思考过程，也不构成独立审计。

## SC-20261125-02

| Skill | 实际读取文件 | 适用性 | 实际执行步骤 | 验证状态 |
|---|---|---|---|---|
| contract-change | `.agents/skills/contract-change/SKILL.md` | 适用：批准结果修改DB/API/ENUM和业务流程契约 | 完整读取；核对四类事实源、原始选项和批准边界；保留历史选项；完整diff自检时纠正未获批准的混合外键方案；保持v1.0-rc | APPLIED；静态证据见TE-20261125-09，正式正确性待PR Review |
| git-pr | `.agents/skills/git-pr/SKILL.md` | 适用：本轮进行feature分支提交与推送 | 完整读取；确认授权分支、HEAD、远端同步状态；创建并推送 `df0e33c`；远端核对main/develop未变；未改历史、未创建或合并PR | APPLIED；证据见TE-20261125-11 |
| test-evidence | `.agents/skills/test-evidence/SKILL.md` | 适用：需记录批准同步的真实验证 | 完整读取；工具输出截断的组合检查未记PASS，改为拆分重跑；记录命令、环境、输出摘要、退出码；运行时测试记NOT RUN | APPLIED |
| skill-creator | 未读取 | 不适用：本轮没有创建或修改Skill | 记录不适用原因，无执行步骤 | NOT APPLICABLE |

本记录仅提供项目内可复核的过程证据，不证明隐藏思考过程，也不替代 `Janovo2117` 的GitHub PR Review。

## SC-20261126-01

| Skill | 实际读取文件 | 适用性 | 实际执行步骤 | 验证状态 |
|---|---|---|---|---|
| contract-change | `.agents/skills/contract-change/SKILL.md` | 有限适用：只更正 `CONTRACT_FREEZE.md` 的风险陈述与登记审计条目，未修改DB/API/ENUM/业务流程任何规则条文 | 完整读取；核对四份事实源与版本状态；确认R5-04/R5-05为未见批准证据的歧义，登记为待Reviewer判定而不擅自改契约；保持 `CANDIDATE v1.0-rc` | APPLIED_LIMITED；契约条文未变，证据见TE-20261126-02/04 |
| git-pr | `.agents/skills/git-pr/SKILL.md` | 适用：核查PR、纠正目标分支、提交并推送feature分支 | 完整读取；先记录分支/HEAD/工作区/远端；只读核查PR元数据后，用 `gh pr edit --base develop` 纠正目标分支；未创建Review、未合并、未改分支保护、未改历史 | APPLIED；证据见TE-20261126-03 |
| test-evidence | `.agents/skills/test-evidence/SKILL.md` | 适用：本轮执行Git/GitHub核查与文档静态检查 | 完整读取；未预填PASS；`git diff --check` 首次因两文件EOF多余空行返回退出码2，修正后重跑；业务与运行时测试均记NOT RUN | APPLIED_WITH_RETRY；证据见TE-20261126-04/05 |
| skill-creator | 未读取 | 不适用：本轮未创建或修改Skill | 记录不适用原因，无执行步骤 | NOT APPLICABLE |

本记录仅证明列出的文件读取与项目内命令执行，不构成独立审计，也不代表 `Janovo2117` 已完成PR Review。

## SC-20261126-02

| Skill | 实际读取文件 | 适用性 | 实际执行步骤 | 验证状态 |
|---|---|---|---|---|
| contract-change | `.agents/skills/contract-change/SKILL.md` | 适用：修改DB/API/ENUM契约与设计文档 | 完整读取；**首次按改写后的8项消费者清单逐项执行**（DATABASE_CONTRACT/API_CONTRACT/ENUMS/BUSINESS_FLOWS/DATABASE_DESIGN/CONTRACT_FREEZE/REQUIREMENTS/TEAM_TASK_BOARD），逐项结论记入 OP-20261126-02；为两项无批准证据的歧义登记 D-003/D-004 并取得负责人批准；未升级版本状态 | APPLIED；证据见TE-20261126-07 |
| git-pr | `.agents/skills/git-pr/SKILL.md` | 适用：提交并推送 feature 分支 | 完整读取；确认授权分支、HEAD、远端无分歧；只暂存明确文件；未合并、未代Review、未改分支保护 | APPLIED；证据见TE-20261126-10 |
| test-evidence | `.agents/skills/test-evidence/SKILL.md` | 适用：本轮执行术语检索、Skill校验与diff检查 | 完整读取；未预填PASS；Skill校验首次因解释器缺PyYAML返回退出码1，如实保留并按 test-evidence 规则以新条目追加复测；运行时测试记NOT RUN | APPLIED_WITH_RETRY；证据见TE-20261126-08/09 |
| skill-creator | 未读取 | 不适用：本轮只改写既有 Skill 的步骤文本，未创建新 Skill | 记录不适用原因；仍用其 `quick_validate.py` 做结构校验 | NOT APPLICABLE |

## SC-20261126-03

| Skill | 实际读取文件 | 适用性 | 实际执行步骤 | 验证状态 |
|---|---|---|---|---|
| contract-change | `.agents/skills/contract-change/SKILL.md` | 不适用：本轮只修订 `docs/ARCHITECTURE.md`（设计文档，非 DB/API/ENUM 三份契约） | 读取并确认其适用边界；未修改任何契约条文，未触碰 8 项消费者清单 | NOT APPLICABLE |
| git-pr | `.agents/skills/git-pr/SKILL.md` | 适用：记录分支/HEAD/工作区，提交前检查 diff | 记录 `git branch/status/remote`；执行 `git diff --check`；未 reset、未强推、未改历史 | APPLIED |
| test-evidence | `.agents/skills/test-evidence/SKILL.md` | 适用：S1 真实构建需记录命令/输出/退出码 | 记录 `./mvnw -B test` 首次失败与修复后通过的真实输出与退出码；业务/DB 测试记 NOT RUN | APPLIED |
| skill-creator | 未读取 | 不适用：本轮未创建或修改 Skill | — | NOT APPLICABLE |

本记录仅证明列出的文件读取与项目内命令执行，不构成独立审计。

## SC-20261126-04

| Skill | 实际读取文件 | 适用性 | 实际执行步骤 | 验证状态 |
|---|---|---|---|---|
| project-governance | 本轮新建 `.agents/skills/project-governance/SKILL.md` | 适用：本轮即按该 Skill 流程自举执行 | 调查状态→创建 Skill→改 AGENTS.md→建开发日志→`git diff --check`→记录审计 | APPLIED（新建并自举） |
| contract-change | `.agents/skills/contract-change/SKILL.md` | 不适用：未修改 DB/API/ENUM 契约 | 记录不适用原因 | NOT APPLICABLE |
| git-pr | `.agents/skills/git-pr/SKILL.md` | 适用：记录分支/HEAD/diff 检查 | 记录 branch/HEAD/status；`git diff --check` | APPLIED |
| test-evidence | `.agents/skills/test-evidence/SKILL.md` | 适用：记录本轮检查证据 | 记录命令与退出码；业务测试 NOT NEEDED | APPLIED |

## SC-20261126-05

| Skill | 实际读取文件 | 适用性 | 实际执行步骤 | 验证状态 |
|---|---|---|---|---|
| project-governance | `.agents/skills/project-governance/SKILL.md` | 适用：本轮为实质性后端/数据库开发 | 完整读取；执行启动检查（分支/HEAD/工作树/远端/PR/分支保护）；任务分类 `FEAT`+`DB`+`TEST`；风险判断（不触碰公共契约，故不请求队友 Review）；按 §13 逐项闭环并更新开发日志、任务板、CHANGELOG、TEST_EVIDENCE、OPERATION_LOG、本文件 | APPLIED |
| git-pr | `.agents/skills/git-pr/SKILL.md` | 适用：本轮提交 `eb67a1d` 及主线提交 | 完整读取；确认授权分支 `feature/database-core`；只暂存明确文件；`git diff --check`；语义化提交；**未推送、未建 PR、未合并、未改分支保护** | APPLIED；证据见 OP-20261126-05 |
| test-evidence | `.agents/skills/test-evidence/SKILL.md` | 适用：本轮执行真实构建与数据库集成测试 | 完整读取；运行前记录命令与环境；首次失败记录为 TE-20261126-14 并保留；复测追加 TE-20261126-16，不覆盖失败；未运行项 TE-20261126-17 明确标 NOT RUN；记录真实退出码 0 | APPLIED |
| contract-change | `.agents/skills/contract-change/SKILL.md` | 不适用：本轮未修改 `DATABASE_CONTRACT.md`/`API_CONTRACT.md`/`ENUMS.md` 条文 | 记录不适用原因：`V1__baseline.sql` 是既有契约「身份与权限」节的落地实现，未新增或变更契约语义；D-005 等仍待 PR #2 评审 | NOT APPLICABLE |

本记录只证明列出的文件读取与项目内步骤，不证明模型隐藏思考过程，也不替代 `Janovo2117` 的 GitHub Review。

## SC-20261126-06

| Skill | 实际读取文件 | 适用性 | 实际执行步骤 | 验证状态 |
|---|---|---|---|---|
| project-governance | `.agents/skills/project-governance/SKILL.md` | 适用：本轮为实质性后端开发 | 完整读取；启动检查（分支 `feature/database-core`、HEAD `cf6a77b`、工作树干净、容器 healthy）；任务分类 `FEAT`+`TEST`；风险判断：不改公共契约条文，故不触发队友 Review；按 §13 闭环并同步六类文档 | APPLIED |
| git-pr | `.agents/skills/git-pr/SKILL.md` | 适用：本轮产生提交 | 完整读取；确认授权分支与范围；只暂存明确文件；提交前 `git diff --check`；**未推送、未建 PR、未合并** | APPLIED |
| test-evidence | `.agents/skills/test-evidence/SKILL.md` | 适用：本轮执行真实构建与 HTTP 测试 | 完整读取；首次 `RestClient.Builder` 失败保留为 TE-19 并追加复测；记录真实退出码 0；未运行项 TE-20 标 NOT RUN | APPLIED |
| contract-change | `.agents/skills/contract-change/SKILL.md` | 边界适用：未改契约条文，但新增针对 `API_CONTRACT.md` §1/§4 的验证测试 | 仅读取 `API_CONTRACT.md` 作为断言依据；未修改 `DATABASE_CONTRACT.md`/`API_CONTRACT.md`/`ENUMS.md` 任何条文；`ARCHITECTURE.md` 版本矩阵修正属事实同步 | NOT APPLICABLE（契约条文无变更） |

本记录只证明列出的文件读取与项目内步骤，不证明模型隐藏思考过程，也不替代 `Janovo2117` 的 GitHub Review。

## SC-20261127-01

| Skill | 实际读取文件 | 适用性 | 实际执行步骤 | 验证状态 |
|---|---|---|---|---|
| project-governance | `.agents/skills/project-governance/SKILL.md` | 适用：推送、PR、数据库迁移均属实质性工作 | 完整读取；启动检查（分支/HEAD/工作树/远端/PR）；任务分类 `GIT`+`DB`+`TEST`；风险评估：迁移基于未冻结契约，已登记风险；按 §13 闭环 | APPLIED |
| git-pr | `.agents/skills/git-pr/SKILL.md` | 适用：本轮推送并创建 PR | 完整读取；推送前 `git fetch` 核对 ahead/behind 与 `origin/develop` 未变；PR 正文含目标/范围/契约影响/测试证据/风险/回滚/未完成项；未合并、未改分支保护与权限 | APPLIED；PR #3 证据见 OP-20261127-01 |
| test-evidence | `.agents/skills/test-evidence/SKILL.md` | 适用：执行迁移与约束测试 | 完整读取；空库重建后全量执行；首次编译错误保留为 TE-20261127-02 失败记录；未覆盖项 TE-20261127-03 明确 NOT RUN；记录真实退出码 0 | APPLIED |
| contract-change | `.agents/skills/contract-change/SKILL.md` | **不适用**：V2/V3 是既有契约结构的 DDL 落地 | 逐条对照 `DATABASE_CONTRACT.md` §2 与 `ENUMS.md` 的枚举值编写约束，**未修改任何契约条文**；`R5-04` 未裁定的语义刻意不写死，避免事实上改动契约 | NOT APPLICABLE（契约条文无变更） |

本记录只证明列出的文件读取与项目内步骤，不证明模型隐藏思考过程，也不替代 `Janovo2117` 的 GitHub Review。

## SC-20261127-02

| Skill | 实际读取文件 | 适用性 | 实际执行步骤 | 验证状态 |
|---|---|---|---|---|
| project-governance | `.agents/skills/project-governance/SKILL.md` | 适用：PR 催办与数据库迁移 | 完整读取；启动检查（分支/HEAD/工作树/远端 fetch 后仍 0 behind）；任务分类 `DB`+`TEST`+`GIT`；风险判断：V4 基于未冻结契约、部分表依赖 B 侧，已登记；§13 闭环 | APPLIED |
| git-pr | `.agents/skills/git-pr/SKILL.md` | 适用：本轮提交与推送 | 完整读取；只暂存明确文件；`git diff --check`；提交前核对 `origin/develop` 未变；**未合并 PR、未改分支保护、未代替队友 approve** | APPLIED |
| test-evidence | `.agents/skills/test-evidence/SKILL.md` | 适用：迁移与约束测试 | 完整读取；空库重建后全量执行；首次失败（测试自身缺陷）保留为 TE-20261127-05 并追加复测；刻意未做项 TE-20261127-06 标 NOT RUN 并说明原因；记录真实退出码 0 | APPLIED |
| contract-change | `.agents/skills/contract-change/SKILL.md` | **不适用**：未修改契约条文 | 仅引用 `DATABASE_CONTRACT.md` §2 与 `ENUMS.md` 作为 DDL 依据；围绕未裁定的 D-005 决策在 PR #2 评论中说明下游影响，而未擅自改契约 | NOT APPLICABLE（契约条文无变更） |

本记录只证明列出的文件读取与项目内步骤，不证明模型隐藏思考过程，也不替代 `Janovo2117` 的 GitHub Review。

## SC-20261127-03

| Skill | 实际读取文件 | 适用性 | 实际执行步骤 | 验证状态 |
|---|---|---|---|---|
| project-governance | `.agents/skills/project-governance/SKILL.md` | 适用：数据库迁移 + 并发测试 | 完整读取；启动检查（分支/HEAD/工作树/`git fetch` 后仍 0 behind/`origin/develop` 未变）；任务分类 `DB`+`TEST`；风险评估：迁移基于未冻结契约、并发测试稳定性；§13 闭环 | APPLIED |
| git-pr | `.agents/skills/git-pr/SKILL.md` | 适用：本轮提交与推送 | 完整读取；只暂存明确文件；`git diff --check`；未合并 PR、未改分支保护 | APPLIED |
| test-evidence | `.agents/skills/test-evidence/SKILL.md` | 适用：迁移、约束、并发测试 | 完整读取；空库重建后全量执行；并发测试连跑 4 轮记录稳定性；两次失败（均为测试缺陷）保留并追加复测；TE-20261127-10 标注未覆盖范围与原因 | APPLIED |
| contract-change | `.agents/skills/contract-change/SKILL.md` | **不适用**：未修改契约条文 | 仅按 `DATABASE_CONTRACT.md` §2 的 `lodging_reservation` 定义与排斥谓词原文落地 DDL；`OccupancyStatus` 取值域直接取自 `ENUMS.md` | NOT APPLICABLE（契约条文无变更） |

本记录只证明列出的文件读取与项目内步骤，不证明模型隐藏思考过程，也不替代 `Janovo2117` 的 GitHub Review。

## SC-20261127-04

| Skill | 实际读取文件 | 适用性 | 实际执行步骤 | 验证状态 |
|---|---|---|---|---|
| project-governance | `.agents/skills/project-governance/SKILL.md` | 适用：跨模块应用层开发 | 完整读取；启动检查（分支/HEAD/工作树/fetch 后 0 behind/`origin/develop` 未变）；任务分类 `FEAT`+`TEST`；风险判断：未改契约、未暴露无认证端点；§13 闭环 | APPLIED |
| git-pr | `.agents/skills/git-pr/SKILL.md` | 适用：本轮提交与推送 | 完整读取；只暂存明确文件；`git diff --check`；未合并 PR、未改分支保护 | APPLIED |
| test-evidence | `.agents/skills/test-evidence/SKILL.md` | 适用：事务与幂等测试 | 完整读取；空库重建后全量执行；首次失败（产品代码缺陷）与编译歧义均保留并追加复测；TE-20261127-12 标注未覆盖范围 | APPLIED |
| contract-change | `.agents/skills/contract-change/SKILL.md` | **不适用**：未修改契约条文 | 以 `API_CONTRACT.md` §1/§2/§4 与 `DATABASE_CONTRACT.md` §2 为行为依据实现；未改动任何契约文件 | NOT APPLICABLE（契约条文无变更） |

本记录只证明列出的文件读取与项目内步骤，不证明模型隐藏思考过程，也不替代 `Janovo2117` 的 GitHub Review。

## SC-20261127-05

| Skill | 实际读取文件 | 适用性 | 实际执行步骤 | 验证状态 |
|---|---|---|---|---|
| project-governance | `.agents/skills/project-governance/SKILL.md` | 适用：本轮为实质性进度/缺陷审查 | 完整读取；恢复分支/HEAD/工作树/远端/任务板/开发日志/审计/PR；分类 REVIEW+TEST+GIT；结束时同步审计与进度文档 | APPLIED |
| git-pr | `.agents/skills/git-pr/SKILL.md`、`docs/TEAM_WORKFLOW.md` | 适用：执行 fetch 与只读 PR 核查 | 核对 ahead/behind、PR base/head、review、mergeability、checks；未提交/推送/Review/合并/改设置 | APPLIED |
| test-evidence | `.agents/skills/test-evidence/SKILL.md` | 适用：重跑默认测试和 PostgreSQL 回归 | 保留默认测试退出码1；追加 `-Pdb` 101 测试退出码0；明确干净库、DAY_PASS、并发幂等等 NOT RUN 边界 | APPLIED；TE-20261127-13 |
| contract-change | `.agents/skills/contract-change/SKILL.md` | 不适用：只读取契约判断实现一致性，未修改任何公共契约语义 | 未执行八消费者变更流程；发现的问题记入 ISSUES，等待后续实现修复或人工 Review | NOT APPLICABLE |

本记录只证明列出的文件读取与项目内步骤，不证明模型隐藏思考过程，也不替代 `Janovo2117` 的 GitHub Review。

## SC-20261127-06

| Skill | 实际读取文件 | 适用性 | 实际执行步骤 | 验证状态 |
|---|---|---|---|---|
| project-governance | `.agents/skills/project-governance/SKILL.md` | 适用：跨模块修复与真实数据库并发测试 | 恢复 Git/远端/任务板/契约/问题状态；限定不改迁移和契约；完整 diff、测试和文档闭环 | APPLIED |
| git-pr | `.agents/skills/git-pr/SKILL.md`、`docs/TEAM_WORKFLOW.md` | 适用：继续在已有 PR #3 分支工作并准备提交 | fetch 后确认 `origin/develop` 无新增分歧；保留上一轮自有文档修改；提交前执行完整 diff 与 `git diff --check`；未合并/改设置 | APPLIED |
| test-evidence | `.agents/skills/test-evidence/SKILL.md` | 适用：默认、定向及全量 PostgreSQL 测试 | 记录13/13、20/20、110/110与退出码0；明确非空库、未运行范围 | APPLIED；TE-20261127-14 |
| contract-change | `.agents/skills/contract-change/SKILL.md` | 不适用：实现并验证候选契约既有规则，未修改 DB/API/ENUM/流程条文 | 未新增表、迁移、枚举、端点或状态；公共契约仍保持 `v1.0-rc` | NOT APPLICABLE |

本记录只证明列出的文件读取与项目内步骤，不证明模型隐藏思考过程，也不替代 `Janovo2117` 的 GitHub Review。

## SC-20261127-07

| Skill | 实际读取文件 | 适用性 | 实际执行步骤 | 验证状态 |
|---|---|---|---|---|
| project-governance | `.agents/skills/project-governance/SKILL.md` | 适用：跨 catalog/booking 的数据库业务校验 | 恢复 Git/任务板/开发日志/契约；限定不改迁移和契约；执行测试、完整 diff 与文档闭环 | APPLIED |
| git-pr | `.agents/skills/git-pr/SKILL.md`、`docs/TEAM_WORKFLOW.md` | 适用：继续向已有 PR #3 提交 | 只暂存本轮文件；提交前执行完整 diff 与 `git diff --check`；不合并、不改设置、不代替 Review | APPLIED |
| test-evidence | `.agents/skills/test-evidence/SKILL.md` | 适用：维修正反例与全量回归 | 记录22/22、13/13、112/112及退出码0；明确非空库及未运行边界 | APPLIED；TE-20261127-15 |
| contract-change | `.agents/skills/contract-change/SKILL.md` | 不适用：只实现候选契约已有维修状态/区间语义 | 未修改 DB/API/ENUM/流程；开放规则歧义登记 R6-08 并停止对应实现 | NOT APPLICABLE |

本记录只证明列出的文件读取与项目内步骤，不证明模型隐藏思考过程，也不替代 `Janovo2117` 的 GitHub Review。

## SC-20261127-08

| Skill | 实际读取文件 | 适用性 | 实际执行步骤 | 验证状态 |
|---|---|---|---|---|
| project-governance | `.agents/skills/project-governance/SKILL.md` | 适用：独立审计整改、跨 catalog/booking 修复与 clean 回归 | 完整读取；恢复 Git/任务板/开发状态；限定任务 B/C；测试、完整 diff、文档和 Git 闭环 | APPLIED |
| git-pr | `.agents/skills/git-pr/SKILL.md`、`docs/TEAM_WORKFLOW.md` | 适用：继续向已有 PR #3 提交 | fetch 后确认分支与工作树；只暂存本轮文件；提交前执行完整 diff/`git diff --check`；不合并、不改设置 | APPLIED |
| test-evidence | `.agents/skills/test-evidence/SKILL.md` | 适用：两个新增 IT、clean 与完整 PostgreSQL 回归 | 两项 IT 各自记录实测输出/退出码；clean 后记录114项逐类汇总、Maven最终输出、退出码和陈旧报告终检 | APPLIED；TE-20261127-16 |
| contract-change | 未读取（本轮不适用） | 不适用：没有修改 DB/API/ENUM/业务流程公共条文 | 复用既有 `resource_unit.name` 与 `item_name_snapshot` 字段；内部快照增加字段不改变外部契约 | NOT APPLICABLE |

本记录只证明列出的文件读取与项目内步骤，不证明模型隐藏思考过程，也不替代 `Janovo2117` 的 GitHub Review。

## SC-20261127-09

| Skill | 实际读取文件 | 适用性 | 实际执行步骤 | 验证状态 |
|---|---|---|---|---|
| project-governance | `.agents/skills/project-governance/SKILL.md` | 适用：跨 payment/order/lodging 的事务功能 | 完整读取；恢复 Git/任务板/日志/契约/状态机；限定不改HTTP/认证/迁移；执行测试、完整diff与文档闭环 | APPLIED |
| git-pr | `.agents/skills/git-pr/SKILL.md`、`docs/TEAM_WORKFLOW.md` | 适用：继续向 PR #3 提交 | 工作前确认干净分支；仅暂存支付单元文件；提交前完整 diff/`git diff --check`；不合并、不改设置 | APPLIED |
| test-evidence | `.agents/skills/test-evidence/SKILL.md` | 适用：支付事务、幂等与并发验证 | 真实 PostgreSQL 定向10项、默认13项、全量124项；记录输出、退出码和未覆盖范围 | APPLIED；TE-20261127-17 |
| contract-change | 未读取（本轮不适用） | 不适用：严格实现既有支付请求、幂等、状态机和数据库表 | 未修改 DB/API/ENUM/业务流程条文或 Flyway | NOT APPLICABLE |

本记录只证明列出的文件读取与项目内步骤，不证明模型隐藏思考过程，也不替代 `Janovo2117` 的 GitHub Review。

## SC-20261127-10

| Skill | 实际读取文件 | 适用性 | 实际执行步骤 | 验证状态 |
|---|---|---|---|---|
| project-governance | `.agents/skills/project-governance/SKILL.md` | 适用：跨 booking/order/payment/lodging 的取消事务 | 复用本轮已恢复状态与契约；限定独立取消单元；执行测试、完整diff与文档闭环 | APPLIED |
| git-pr | `.agents/skills/git-pr/SKILL.md`、`docs/TEAM_WORKFLOW.md` | 适用：向 PR #3 追加独立提交 | 仅暂存取消/退款工作单元；提交前完整 diff/`git diff --check`；不合并、不改设置 | APPLIED |
| test-evidence | `.agents/skills/test-evidence/SKILL.md` | 适用：退款、状态回滚及并发取消验证 | 真实 PostgreSQL 定向16项、默认13项、全量130项；记录输出、退出码和边界 | APPLIED；TE-20261127-18 |
| contract-change | 未读取（本轮不适用） | 不适用：实现既有整单取消、REFUNDED及状态转换 | 未修改 DB/API/ENUM/业务流程条文或 Flyway | NOT APPLICABLE |

本记录只证明列出的文件读取与项目内步骤，不证明模型隐藏思考过程，也不替代 `Janovo2117` 的 GitHub Review。

## SC-20261127-11

| Skill | 实际读取文件 | 适用性 | 实际执行步骤 | 验证状态 |
|---|---|---|---|---|
| project-governance | `.agents/skills/project-governance/SKILL.md` | 适用：跨 booking/order/lodging 的定时事务功能 | 复用已恢复状态与候选状态机；限定过期扫描独立单元；执行测试、完整diff与文档闭环 | APPLIED |
| git-pr | `.agents/skills/git-pr/SKILL.md`、`docs/TEAM_WORKFLOW.md` | 适用：向 PR #3 追加独立提交 | 仅暂存过期扫描单元；提交前完整 diff/`git diff --check`；不合并、不改设置、不代替 Review | APPLIED |
| test-evidence | `.agents/skills/test-evidence/SKILL.md` | 适用：过期事务、过滤与幂等释放验证 | 真实 PostgreSQL 定向19项、默认13项、全量133项；记录原始汇总、退出码及未实测多 JVM 边界 | APPLIED；TE-20261127-19 |
| contract-change | 未读取（本轮不适用） | 不适用：实现既有 EXPIRED 状态转换与住宿释放 | 未修改 DB/API/ENUM/业务流程条文或 Flyway | NOT APPLICABLE |

本记录只证明列出的文件读取与项目内步骤，不证明模型隐藏思考过程，也不替代 `Janovo2117` 的 GitHub Review。

## SC-20261128-01

| Skill | 实际读取文件 | 适用性 | 实际执行步骤 | 验证状态 |
|---|---|---|---|---|
| project-governance | `.agents/skills/project-governance/SKILL.md` | 适用：认证安全、跨 identity/payment/common 的 HTTP 集成 | 完整恢复 Git/远端/任务板/日志/契约/架构；分类 SECURITY+FEAT+TEST；遇 DTO 歧义停止对应实现；测试与文档闭环 | APPLIED |
| git-pr | `.agents/skills/git-pr/SKILL.md`、`docs/TEAM_WORKFLOW.md` | 适用：继续向 PR #3 增加独立安全提交 | fetch确认0 behind及工作树干净；只暂存本单元文件；提交前完整diff/敏感信息/`git diff --check`；不合并、不改设置 | APPLIED |
| test-evidence | `.agents/skills/test-evidence/SKILL.md` | 适用：安全、HTTP、数据库与构建验证 | 保留3类首次失败；追加定向13、组合18、默认13、全量146的实测输出/退出码和NOT RUN边界 | APPLIED；TE-20261128-01 |
| contract-change | 未读取（本轮不适用） | 不适用：只实现候选契约已有Bearer/JWT/角色/PaymentResponse；发现Auth/Order DTO缺口后停止并登记R6-11 | 未修改 API/DB/ENUM/流程条文或Flyway，等待另一成员Review | NOT APPLICABLE |

本记录只证明列出的文件读取与项目内步骤，不证明模型隐藏思考过程，也不替代 `Janovo2117` 的 GitHub Review。

## SC-20261128-02

| Skill | 实际读取文件 | 适用性 | 实际执行步骤 | 验证状态 |
|---|---|---|---|---|
| project-governance | `.agents/skills/project-governance/SKILL.md` | 适用：认证配置修复与安全测试 | 恢复Git/任务板/日志/API/架构；限定不改契约/迁移；执行测试、文档与Git闭环 | APPLIED |
| test-evidence | `.agents/skills/test-evidence/SKILL.md` | 适用：配置单测、真实HTTP负面测试及全量回归 | 记录默认18、定向14、全量152的命令、输出、退出码及NOT RUN边界 | APPLIED；TE-20261128-02 |
| git-pr | `.agents/skills/git-pr/SKILL.md`、`docs/TEAM_WORKFLOW.md` | 适用：向现有PR #3追加独立安全加固提交 | fetch确认0 behind；仅暂存本单元；提交前完整diff/敏感信息/`git diff --check`；不合并 | APPLIED |
| contract-change | 未读取（本轮不适用） | 不适用：配置约束和测试加固不改变公开API/DB/ENUM/流程 | 未修改契约或Flyway | NOT APPLICABLE |

本记录只证明列出的文件读取与项目内步骤，不证明模型隐藏思考过程，也不替代独立人工审计。

## SC-20261128-03

| Skill | 实际读取文件 | 适用性 | 实际执行步骤 | 验证状态 |
|---|---|---|---|---|
| project-governance | `.agents/skills/project-governance/SKILL.md` | 适用：OpenAPI安全元数据与真实HTTP测试 | 恢复Git/任务板/日志/API/架构；限定只同步既有认证事实；执行测试、文档与Git闭环 | APPLIED |
| test-evidence | `.agents/skills/test-evidence/SKILL.md` | 适用：OpenAPI JSON、Swagger UI、默认及全量回归 | 记录定向6、默认18、全量153的命令、输出、退出码及浏览器人工测试NOT RUN边界 | APPLIED；TE-20261128-03 |
| git-pr | `.agents/skills/git-pr/SKILL.md`、`docs/TEAM_WORKFLOW.md` | 适用：向现有PR #3追加独立OpenAPI提交 | fetch确认0 behind；仅暂存本单元；提交前完整diff/敏感信息/`git diff --check`；不合并 | APPLIED |
| contract-change | 未读取（本轮不适用） | 不适用：只描述现有Bearer认证，不改变公开路径、DTO、状态、错误或数据库 | 未修改契约或Flyway | NOT APPLICABLE |

本记录只证明列出的文件读取与项目内步骤，不证明模型隐藏思考过程，也不替代独立人工审计。

## SC-20261128-04

| Skill | 实际读取文件 | 适用性 | 实际执行步骤 | 验证状态 |
|---|---|---|---|---|
| project-governance | `.agents/skills/project-governance/SKILL.md` | 适用：运行时安全配置、测试及文档同步 | 恢复Git/远端/任务板/开发日志；限定不改契约/迁移；登记R6-13并完成测试、完整diff与文档闭环 | APPLIED |
| test-evidence | `.agents/skills/test-evidence/SKILL.md` | 适用：真实HTTP响应头、文档启用/禁用与全量回归 | 如实保留编译/API与缓存断言失败；记录定向8、默认18、全量155的输出、退出码和NOT RUN边界 | APPLIED；TE-20261128-04 |
| git-pr | `.agents/skills/git-pr/SKILL.md`、`docs/TEAM_WORKFLOW.md` | 适用：向现有PR #3追加独立安全提交 | fetch确认0 behind；仅暂存本单元；提交前完整diff/敏感信息/`git diff --check`；不合并、不改仓库设置 | APPLIED |
| contract-change | 未读取（本轮不适用） | 不适用：只改部署开关和响应头，不改变公开API/DB/ENUM/业务流程 | 未修改契约或Flyway | NOT APPLICABLE |

本记录只证明列出的文件读取与项目内步骤，不证明模型隐藏思考过程，也不替代独立人工审计。

## SC-20261128-05

| Skill | 实际读取文件 | 适用性 | 实际执行步骤 | 验证状态 |
|---|---|---|---|---|
| project-governance | `.agents/skills/project-governance/SKILL.md` | 适用：安全测试、部署边界文档与Git闭环 | 恢复Git/远端/任务板/日志/PR状态；限定不猜代理拓扑；执行测试、完整diff与文档同步 | APPLIED |
| test-evidence | `.agents/skills/test-evidence/SKILL.md` | 适用：HSTS分支、默认及完整回归 | 保留首次编译失败；记录定向8、默认18、全量157的实际输出/退出码及TLS/代理NOT RUN边界 | APPLIED；TE-20261128-05 |
| git-pr | `.agents/skills/git-pr/SKILL.md`、`docs/TEAM_WORKFLOW.md` | 适用：向现有PR #3追加独立测试提交 | fetch确认0 behind；只读核验PR仍待Review且无checks；提交前只暂存本单元并执行完整diff/敏感信息/空白门禁；不合并 | APPLIED |
| contract-change | 未读取（本轮不适用） | 不适用：仅验证既有Spring Security HSTS行为并补部署说明 | 未修改契约、运行时配置或Flyway | NOT APPLICABLE |

本记录只证明列出的文件读取与项目内步骤，不证明模型隐藏思考过程，也不替代独立人工审计。

## SC-20261128-06

| Skill | 实际读取文件 | 适用性 | 实际执行步骤 | 验证状态 |
|---|---|---|---|---|
| project-governance | `.agents/skills/project-governance/SKILL.md` | 适用：输入边界修复、测试、文档与Git闭环 | 恢复Git/远端/任务板/日志；先以失败测试复现；限定对齐既有DB约束且不改公共契约；同步强制记录 | APPLIED |
| test-evidence | `.agents/skills/test-evidence/SKILL.md` | 适用：application、真实HTTP、PostgreSQL字符语义及全量回归 | 保留修复前数据库异常/HTTP500；记录最终组合36、Unicode定向21、默认18、全量161的输出与退出码 | APPLIED；TE-20261128-06 |
| git-pr | `.agents/skills/git-pr/SKILL.md`、`docs/TEAM_WORKFLOW.md` | 适用：向现有PR #3追加独立修复提交 | fetch确认功能分支0 behind；GitHub网络核验失败如实记录；只暂存本单元，执行完整diff/敏感信息/空白门禁；不合并 | APPLIED |
| contract-change | 未读取（本轮不适用） | 不适用：application校验仅对齐V4既有`varchar(128)`，未改变公开API/DB/ENUM/流程 | API契约未明示上限登记R6-14，留待另一成员Review；未修改契约或Flyway | NOT APPLICABLE |

本记录只证明列出的文件读取与项目内步骤，不证明模型隐藏思考过程，也不替代独立人工审计。

## SC-20261128-07

| Skill | 实际读取文件 | 适用性 | 实际执行步骤 | 验证状态 |
|---|---|---|---|---|
| project-governance | `.agents/skills/project-governance/SKILL.md` | 适用：HTTP协议边界修复、测试、文档与Git闭环 | 恢复Git/远端/PR/任务板/日志/API；先以真实HTTP复现；限定只复用既有错误码；同步强制记录 | APPLIED |
| test-evidence | `.agents/skills/test-evidence/SKILL.md` | 适用：单元、真实HTTP、数据库零写入及全量回归 | 保留沙箱连接失败和修复前HTTP500；记录最终定向24、默认19、全量166的输出、退出码及NOT RUN边界 | APPLIED；TE-20261128-07 |
| git-pr | `.agents/skills/git-pr/SKILL.md`、`docs/TEAM_WORKFLOW.md` | 适用：向现有PR #3追加独立修复提交 | fetch确认0 behind；核验PR仍待Review且无checks；仅暂存本单元并执行完整diff/敏感信息/空白门禁；不合并 | APPLIED |
| contract-change | 未读取（本轮不适用） | 不适用：错误媒体类型复用现有400 `VALIDATION_FAILED`，未改变公开错误码集合或业务语义 | 未修改API/DB/ENUM/流程契约或Flyway | NOT APPLICABLE |

本记录只证明列出的文件读取与项目内步骤，不证明模型隐藏思考过程，也不替代独立人工审计。

## SC-20261128-08

| Skill | 实际读取文件 | 适用性 | 实际执行步骤 | 验证状态 |
|---|---|---|---|---|
| project-governance | `.agents/skills/project-governance/SKILL.md` | 适用：HTTP方法/协商一致性修复、测试、文档与Git闭环 | 恢复Git/远端/PR/任务板/日志/API；测试先行并保留两轮失败；限定只显式落实既有POST+JSON事实 | APPLIED |
| test-evidence | `.agents/skills/test-evidence/SKILL.md` | 适用：真实HTTP状态、数据库副作用、单元及全量回归 | 记录修复前2失败、过渡payment=1失败、最终定向28、默认21、全量170及退出码/验证边界 | APPLIED；TE-20261128-08 |
| git-pr | `.agents/skills/git-pr/SKILL.md`、`docs/TEAM_WORKFLOW.md` | 适用：向现有PR #3追加独立修复提交 | fetch确认0 behind；核验PR仍待Review且无checks；仅暂存本单元并执行完整diff/敏感信息/空白门禁；不合并 | APPLIED |
| contract-change | 未读取（本轮不适用） | 不适用：显式声明契约已有POST与`application/json`，未新增路径、DTO、错误码或业务语义 | 未修改API/DB/ENUM/流程契约或Flyway | NOT APPLICABLE |

本记录只证明列出的文件读取与项目内步骤，不证明模型隐藏思考过程，也不替代独立人工审计。

## SC-20261128-09

| Skill | 实际读取文件 | 适用性 | 实际执行步骤 | 验证状态 |
|---|---|---|---|---|
| project-governance | `AGENTS.md`、`.agents/skills/project-governance/SKILL.md`、DEVELOPMENT、任务板、开发/审计日志、API/架构文档 | 适用：审计整改、安全修复与调度测试 | 恢复Git/远端真实状态，限定非协作范围，先查证 `@EnableScheduling`，再做最小修复、全量回归和文档闭环 | APPLIED |
| test-evidence | `.agents/skills/test-evidence/SKILL.md` | 适用：默认、真实HTTP/调度定向与全量PostgreSQL回归 | 记录命令、环境、沙箱Docker权限失败、退出码、断言与单JVM验证边界 | APPLIED；TE-20261128-09 |
| git-pr | `.agents/skills/git-pr/SKILL.md`、`docs/TEAM_WORKFLOW.md` | 适用：功能分支状态恢复与本单元提交门禁 | fetch首次权限失败后获准重试；确认ahead24/behind0；完整diff/`git diff --check`/测试后只暂存本单元；不合并、不改设置 | APPLIED |
| contract-change | `.agents/skills/contract-change/SKILL.md` | 不适用：只收紧默认认证策略并增加运行证据，现有公开路径与契约语义不变 | 未修改API/DB/ENUM/流程/冻结记录或Flyway | NOT APPLICABLE |

本记录只证明列出的文件读取与项目内步骤，不证明模型隐藏思考过程，也不替代独立人工审计。

## SC-20261128-10

| Skill | 实际读取文件 | 适用性 | 实际执行步骤 | 验证状态 |
|---|---|---|---|---|
| project-governance | 本轮延续已读的 `project-governance`，复核任务板/迁移/Mapper/Git | 适用：数据库性能证据与新脚本 | 从干净提交开始，限定只做可回滚微基准，保留失败/诊断轮次，同步强制文档 | APPLIED |
| test-evidence | `.agents/skills/test-evidence/SKILL.md` | 适用：EXPLAIN ANALYZE、缓冲区、退出码与数据回滚核验 | 记录首次门禁失败、类型诊断偏差、最终三条计划、耗时/BUFFERS与NOT RUN边界 | APPLIED；TE-20261128-10 |
| git-pr | `.agents/skills/git-pr/SKILL.md`、`docs/TEAM_WORKFLOW.md` | 适用：独立性能证据提交 | 确认分支/HEAD/干净工作树；只暂存脚本与本轮文档；提交前完整diff/`git diff --check`；不合并或改PR/设置 | APPLIED |
| contract-change | 本轮延续已读的 `.agents/skills/contract-change/SKILL.md` | 不适用：脚本只复制现有SQL访问模式作证据 | 未修改公共API/DB/ENUM/流程契约、Flyway或索引 | NOT APPLICABLE |

本记录只证明列出的文件读取与项目内步骤，不证明模型隐藏思考过程，也不替代独立人工审计。

## SC-20261128-11

| Skill | 实际读取文件 | 适用性 | 实际执行步骤 | 验证状态 |
|---|---|---|---|---|
| project-governance | `AGENTS.md`、`.agents/skills/project-governance/SKILL.md`、DEVELOPMENT、任务板、开发/审计日志 | 适用：GitHub协作结构、多分支/多PR和队友Review入口 | 恢复Git/GitHub真实状态，计算每段diff，选择不改史堆叠方案，核对连续base/head/范围，同步强制文档 | APPLIED |
| git-pr | `.agents/skills/git-pr/SKILL.md`、`docs/TEAM_WORKFLOW.md` | 适用：创建分支/PR、改base/标题/描述、请求Review | 快进发布历史checkpoint；创建#4~#9；更新#3；只请求#4 reviewer；不force push/合并/改设置 | APPLIED；TE-20261128-11 |
| test-evidence | `.agents/skills/test-evidence/SKILL.md` | 适用：PR元数据、diff规模、review request和连续性验证 | 记录`gh pr list/view`实测值与验证边界；明确0 review/0 checks不写成PASS | APPLIED；TE-20261128-11 |
| contract-change | 未重读（本轮不适用） | 不适用：只改PR组织和元数据，未修改契约内容/版本状态 | 所有PR描述如实声明契约/迁移影响，未将v1.0-rc写成已冻结 | NOT APPLICABLE |

本记录只证明列出的文件读取与项目内步骤，不证明模型隐藏思考过程，也不替代独立人工审计。

## SC-20261128-12

| Skill | 实际读取文件 | 适用性 | 实际执行步骤 | 验证状态 |
|---|---|---|---|---|
| project-governance | 本轮延续已读的 `AGENTS.md`、`.agents/skills/project-governance/SKILL.md`，复核任务板、开发与审计日志 | 适用：性能脚本、数据库执行证据、文档与Git闭环 | 从已同步PR链继续，限定回滚型测试库基线；记录真实规模矩阵和未安装JMeter边界；同步强制文档 | APPLIED |
| test-evidence | `.agents/skills/test-evidence/SKILL.md` | 适用：EXPLAIN计划、耗时、退出码、回滚与NOT RUN状态 | 记录三档命令/索引/执行时间、回滚计数和JMeter探测；不把微基准写成SLA | APPLIED；TE-20261128-12 |
| git-pr | `.agents/skills/git-pr/SKILL.md`、`docs/TEAM_WORKFLOW.md` | 适用：向堆叠最终层PR #3追加独立性能证据提交 | 只修改最终层文件；提交前完整diff、敏感信息扫描及`git diff --check`；不修改PR链、不合并 | APPLIED |
| contract-change | 未重读（本轮不适用） | 不适用：只参数化测试脚本并记录证据 | 未修改API/DB/ENUM/流程契约、Flyway或索引 | NOT APPLICABLE |

本记录只证明列出的文件读取与项目内步骤，不证明模型隐藏思考过程，也不替代独立人工审计。

## SC-20261129-01

| Skill | 实际读取文件 | 适用性 | 实际执行步骤 | 验证状态 |
|---|---|---|---|---|
| project-governance | `AGENTS.md`、`.agents/skills/project-governance/SKILL.md`、DEVELOPMENT、任务板、开发/操作/问题日志、API与架构文档 | 适用：新增性能测试资产、启动真实后端、文档与Git闭环 | 恢复本地/远端/PR状态；限定公开稳定端点和测试库；保留两次失败；同步强制文档，不越过R6-08/R6-11 | APPLIED |
| test-evidence | `.agents/skills/test-evidence/SKILL.md` | 适用：JMeter来源校验、真实HTTP压力、失败/复测、清理及边界 | 记录下载来源/SHA校验、环境、参数、样本、延迟、吞吐、错误、退出码与NOT RUN范围 | APPLIED；TE-20261129-01 |
| git-pr | `.agents/skills/git-pr/SKILL.md`、`docs/TEAM_WORKFLOW.md` | 适用：向堆叠最终层PR #3追加独立性能测试资产 | fetch确认0/0；只暂存本轮脚本与文档；提交前完整diff/敏感信息/`git diff --check`；不合并或改PR链 | APPLIED |
| contract-change | 未读取（本轮不适用） | 不适用：健康端点及响应契约未变，仅增加外部测试计划 | 未修改API/DB/ENUM/流程契约、Flyway、DTO或业务语义 | NOT APPLICABLE |

本记录只证明列出的文件读取与项目内步骤，不证明模型隐藏思考过程，也不替代独立人工审计。

## SC-20261129-02

| Skill | 实际读取文件 | 适用性 | 实际执行步骤 | 验证状态 |
|---|---|---|---|---|
| project-governance | `AGENTS.md`、`.agents/skills/project-governance/SKILL.md`、DEVELOPMENT、任务板、开发/操作/问题日志、API/DB/流程契约与支付实现 | 适用：支付业务HTTP并发、测试库fixture、安全令牌与Git闭环 | 恢复本地/远端/PR；确认既有同键重放契约；限定测试资产和`snowfield_test`；全过程定向清理并同步文档 | APPLIED |
| test-evidence | `.agents/skills/test-evidence/SKILL.md` | 适用：JMeter样本/延迟/错误、JWT边界、数据库不变量和清理核验 | 记录fixture初态、1000响应、支付/状态/历史计数、环境变量门禁、cleanup与NOT RUN范围 | APPLIED；TE-20261129-02 |
| git-pr | `.agents/skills/git-pr/SKILL.md`、`docs/TEAM_WORKFLOW.md` | 适用：向堆叠最终层PR #3追加独立业务性能测试资产 | fetch确认0/0；只暂存本轮脚本与文档；提交前完整diff/敏感信息/`git diff --check`；不合并或改PR链 | APPLIED |
| contract-change | 未读取（本轮不适用） | 不适用：测试严格复用已定义支付路径、DTO、幂等作用域与状态语义 | 未修改API/DB/ENUM/流程契约、Flyway、DTO、索引或业务代码 | NOT APPLICABLE |

本记录只证明列出的文件读取与项目内步骤，不证明模型隐藏思考过程，也不替代独立人工审计。

## SC-20261129-03

| Skill | 实际读取文件 | 适用性 | 实际执行步骤 | 验证状态 |
|---|---|---|---|---|
| project-governance | `AGENTS.md`、`.agents/skills/project-governance/SKILL.md`、DEVELOPMENT、任务板、开发/操作/问题日志、API/DB/ENUM/流程契约与支付实现 | 适用：支付失败恢复业务HTTP、测试库、安全令牌、文档和Git闭环 | 恢复本地/远端/PR；确认失败后新键契约；限定既有fixture与测试资产；保留构建失败并完成清理/文档同步 | APPLIED |
| test-evidence | `.agents/skills/test-evidence/SKILL.md` | 适用：两阶段JMeter、数据库不变量、构建失败/复测和清理 | 记录各阶段样本/延迟/错误、支付/状态/历史、构建退出码、NOT RUN范围与结果边界 | APPLIED；TE-20261129-03 |
| git-pr | `.agents/skills/git-pr/SKILL.md`、`docs/TEAM_WORKFLOW.md` | 适用：向堆叠最终层PR #3追加独立测试资产提交 | fetch确认0/0；仅提交本轮测试资产/文档；提交前完整diff、敏感信息和`git diff --check`；不合并或改PR链 | APPLIED |
| contract-change | 未读取（本轮不适用） | 不适用：严格复用失败同键重放、失败后新键重试和成功唯一性语义 | 未修改API/DB/ENUM/流程契约、Flyway、DTO、索引或业务代码 | NOT APPLICABLE |

本记录只证明列出的文件读取与项目内步骤，不证明模型隐藏思考过程，也不替代独立人工审计。

## SC-20261129-04

| Skill | 实际读取文件 | 适用性 | 实际执行步骤 | 验证状态 |
|---|---|---|---|---|
| project-governance | `AGENTS.md`、`.agents/skills/project-governance/SKILL.md`、DEVELOPMENT、任务板、TEAM_WORKFLOW、开发/操作/问题/测试/Skill日志及第五次审计报告 | 适用：审计整改、GitHub任务分配、数据库性能证据、文档与Git闭环 | 恢复本地/远端/PR/Issue状态；限定队友与成员A边界；创建可验收Issue；执行回滚型偏斜基线并同步强制文档 | APPLIED |
| git-pr | `.agents/skills/git-pr/SKILL.md`、`docs/TEAM_WORKFLOW.md` | 适用：fetch、PR审查状态核验、GitHub Issue分配及本轮后续提交门禁 | 确认功能分支远端0/0、PR #2 review request与0 review；Issue #10指派真实账号；不代Review、不合并、不改设置/历史 | APPLIED |
| test-evidence | `.agents/skills/test-evidence/SKILL.md` | 适用：EXPLAIN ANALYZE、偏斜造数、退出码、原始输出和回滚核验 | 保存完整psql输出；记录索引名、实际行、耗时、退出码、回滚计数和NOT RUN范围 | APPLIED；TE-20261129-04 |
| contract-change | 未读取（本轮不适用） | 不适用：仅扩展事务内性能测试数据分布和协作记录 | 未修改API/DB/ENUM/流程契约、Flyway、DTO、索引或业务语义 | NOT APPLICABLE |

本记录只证明列出的文件读取与项目内步骤，不证明模型隐藏思考过程，也不替代独立人工审计。

## SC-20261201-01

| Skill | 实际读取文件 | 适用性 | 实际执行步骤 | 验证状态 |
|---|---|---|---|---|
| project-governance | `AGENTS.md`、本Skill、DEVELOPMENT、任务板、协作流程、开发/操作/问题日志 | 适用：进度审查、治理重排、GitHub任务归属和文档闭环 | 恢复本地/远端/PR/Issue/保护规则；分类DOC+DESIGN+REVIEW+GIT；同步强制文档并完整检查diff | APPLIED |
| contract-change | 本Skill、DB/API/ENUM/BUSINESS_FLOWS、DATABASE_DESIGN、CONTRACT_FREEZE、REQUIREMENTS、任务板、确认/决策记录 | 有限适用：修改公共契约版本/审批状态，不改变具体业务语义 | 执行8项消费者检查；保持v1.0-rc；标记负责人授权实施与独立Review缺失；R5-04/R6-08/R6-11继续显式待决 | APPLIED_LIMITED |
| git-pr | 本Skill、TEAM_WORKFLOW、Git/GitHub状态 | 适用：fetch、PR/保护规则核验及Issue #10改派 | 核实分支/HEAD/分歧；只改Issue任务归属和评论；未提交/推送/合并/改保护/改历史 | APPLIED |
| test-evidence | 本Skill | 适用：记录文档静态检查、GitHub复核和NOT RUN边界 | 记录命令、输出摘要、退出码、任务板统计及产品测试未运行原因 | APPLIED；TE-20261201-01 |

本记录只证明列出的文件读取与项目内步骤，不证明模型隐藏思考过程，也不构成独立人工审计或第二人 Review。

## SC-20261201-02

| Skill | 实际读取文件 | 适用性 | 实际执行步骤 | 验证状态 |
|---|---|---|---|---|
| project-governance | AGENTS、本Skill、DEVELOPMENT、任务板、开发/操作/问题日志 | 适用：高风险仓库设置与治理闭环 | 恢复工作树和授权边界；仅修改批准数；读回其他保护；同步强制文档 | APPLIED |
| git-pr | 本Skill、TEAM_WORKFLOW | 适用：修改分支保护 | 有明确人工授权；PATCH单一字段；未合并/改历史/强推/改权限；读回验证 | APPLIED |
| test-evidence | 本Skill | 适用：GitHub规则修改验证 | 记录命令、返回值、退出码和不覆盖产品测试的边界 | APPLIED；TE-20261201-02 |
| contract-change | 本轮未重新触发八项业务语义流程 | 不适用：只同步审批/集成门禁状态，不改变DB/API/ENUM/业务流程语义 | 未改字段、约束、DTO、枚举、事务或Flyway | NOT APPLICABLE |

本记录不构成独立审查；平台批准数为0不替代负责人自审、测试和完整diff检查。

## SC-20261201-03

| Skill | 实际读取文件 | 适用性 | 实际执行步骤 | 验证状态 |
|---|---|---|---|---|
| project-governance | `AGENTS.md`、本Skill、DEVELOPMENT、任务板、开发/操作/问题/测试/Skill日志 | 适用：契约裁定、后端测试修正、数据库验证、文档与Git闭环 | 恢复分支/HEAD/工作区与授权边界；限定不触碰前端决策；同步强制文档并准备完整diff检查 | APPLIED |
| contract-change | 本Skill、DB/API/ENUM/BUSINESS_FLOWS、DATABASE_DESIGN、CONTRACT_FREEZE、REQUIREMENTS、任务板及确认/决策记录 | 适用：关闭R5-04并定义D-007公开价格规则语义 | 同步受影响消费者；ENUM与ER无字段/关系变化并保持不改；不修改既有V3迁移 | APPLIED |
| test-evidence | 本Skill | 适用：PostgreSQL报价、Web安全、环境失败与全量门禁 | 保留三类环境失败及首次172/173失败；记录46项、21项、54项与最终173项结果、退出码和验证边界 | APPLIED；TE-20261201-03 |
| git-pr | 本Skill、TEAM_WORKFLOW、Git状态 | 适用：本轮提交与推送；不涉及合并 | 核实当前分支和远端关系；提交前执行完整diff与空白检查；不合并、不强推、不改保护或身份 | APPLIED |

本记录只证明列出的项目内步骤，不证明隐藏思考过程，也不构成独立第二人 Review。

## SC-20261201-04

| Skill | 实际读取文件 | 适用性 | 实际执行步骤 | 验证状态 |
|---|---|---|---|---|
| project-governance | AGENTS、本Skill、DEVELOPMENT、任务板、最新开发/操作/问题日志、Git/GitHub状态 | 适用：跨catalog/booking契约与后端实现 | 恢复干净工作树和远端0/0；分类风险；限定不改前端与既有迁移；同步强制文档 | APPLIED |
| contract-change | 本Skill及DB/API/ENUM/流程/ER/冻结/需求/任务板/确认/决策 | 适用：关闭R6-08并定义D-008 | 同步6个受影响消费者；ENUM无新值、ER无关系变化明确无需修改；保留v1.0-rc | APPLIED |
| test-evidence | 本Skill | 适用：真实PostgreSQL开放规则与全量回归 | 记录定向27、默认21、全量175项的命令、环境、退出码和NOT RUN边界 | APPLIED；TE-20261201-04 |
| git-pr | 本Skill、TEAM_WORKFLOW | 适用：本单元提交/推送 | 在授权feature分支仅暂存本单元文件；不合并、不改历史或保护 | APPLIED |

本记录不构成独立第二人审查；D-008为项目负责人自审批准并以可执行证据补强。

## SC-20261201-05

| Skill | 实际读取文件 | 适用性 | 实际执行步骤 | 验证状态 |
|---|---|---|---|---|
| project-governance | AGENTS、本Skill、状态/任务板/日志/Git/GitHub | 适用：认证公共HTTP与错误契约 | 从已推送0411371恢复；限定只做后端；完整测试与强制文档闭环 | APPLIED |
| contract-change | 本Skill及API/DB/ENUM/流程/冻结/需求/确认/决策 | 适用：D-009与两个公共错误码 | 同步API及受影响消费者；DB/ENUM/ER无变化所以不改迁移/关系图 | APPLIED |
| test-evidence | 本Skill | 适用：安全与真实数据库证据 | 记录环境失败、行为失败、修复、4项定向、21项默认与179项全量 | APPLIED；TE-20261201-05 |
| git-pr | 本Skill、TEAM_WORKFLOW | 适用：后续提交/推送PR #3 | 独立认证提交；不合并、不强推、不改保护或身份 | APPLIED |

本记录不构成独立第二人Review；R6-11仅认证部分关闭。

## SC-20261201-06

| Skill | 实际读取文件 | 适用性 | 实际执行步骤 | 验证状态 |
|---|---|---|---|---|
| project-governance | AGENTS、本Skill、DEVELOPMENT、任务板、开发/操作/问题/测试日志及Git状态 | 适用：订单公共HTTP、V6迁移与跨模块权限 | 从已推送D-009基线恢复；限定后端范围；同步强制文档、完整diff和Git闭环 | APPLIED |
| contract-change | 本Skill及DB/API/ENUM/流程/冻结/需求/确认/决策 | 适用：D-010订单快照/HTTP语义及D-011枚举一致性 | 同步所有受影响消费者；新增V6而不改既有迁移；ER关系未变所以DATABASE_DESIGN不改 | APPLIED |
| test-evidence | 本Skill | 适用：真实HTTP/PostgreSQL、首次失败、全量回归与空库迁移 | 记录编译、2/3失败、3/3复测、21项默认、182项全量、V1~V6空库迁移及清理 | APPLIED；TE-20261201-06 |
| git-pr | 本Skill、TEAM_WORKFLOW | 适用：本单元提交、推送和PR #3证据同步 | 仅提交订单闭环单元；不合并、不强推、不改保护或冒用身份 | APPLIED |

本记录不构成独立第二人Review；用户授权负责人自审实施，P0-B消费者仍未完成。

## SC-20261201-07

| Skill | 实际读取文件 | 适用性 | 实际执行步骤 | 验证状态 |
|---|---|---|---|---|
| project-governance | AGENTS、本Skill、DEVELOPMENT、任务板、API/流程契约、最新日志与Git状态 | 适用：公共匿名HTTP、跨catalog/pricing/lodging编排 | 从已推送4f69cce恢复；限定后端；保持模块端口与查询快照边界；同步强制文档 | APPLIED |
| contract-change | 本Skill及DB/API/ENUM/流程/ER/冻结/需求/任务板/确认/决策 | 适用：D-012新增公共响应DTO和安全可见性 | API及受影响消费者同步；DB/ENUM/ER无变化，BUSINESS_FLOWS既有语义已覆盖并记录不改理由 | APPLIED |
| test-evidence | 本Skill | 适用：匿名HTTP、真实PostgreSQL过滤/报价及失败复测 | 记录socket/端口/fixture/URL编码失败，3项定向、21项默认、185项全量及NOT RUN范围 | APPLIED；TE-20261201-07 |
| git-pr | 本Skill、TEAM_WORKFLOW | 适用：后续独立提交/推送并同步PR #3 | 仅提交D-012后端与文档；不合并、不强推、不改保护或身份 | APPLIED |

本记录不构成独立第二人Review；D-012为负责人授权实施，查询结果不替代数据库并发约束。

## SC-20261201-08

| Skill | 实际读取文件 | 适用性 | 实际执行步骤 | 验证状态 |
|---|---|---|---|---|
| project-governance | AGENTS、本Skill、DEVELOPMENT、任务板、开发/操作/测试日志及Git状态 | 适用：P0-B跨订单/容量/核销数据库开发 | 从已推送8b20d5f恢复；限定后端数据库地基；任务保持IN_PROGRESS；同步强制文档并准备完整diff/Git闭环 | APPLIED |
| contract-change | 本Skill及DB/API/ENUM/流程/ER/冻结/需求/任务板/确认/决策 | 适用：V7公共表、枚举和不变量 | DB/ENUM及状态文件同步；API尚无实现，流程/ER/需求既有内容覆盖且明确记录不改理由；只追加V7 | APPLIED |
| test-evidence | 本Skill | 适用：真实PostgreSQL约束、失败复测与空库迁移 | 记录定向9项、默认21项、沙箱失败、全量194项、V1~V7空库及清理，未实现范围标NOT RUN | APPLIED；TE-20261201-08 |
| git-pr | 本Skill、TEAM_WORKFLOW | 适用：本单元提交、推送和PR #3证据同步 | 仅提交V7数据库地基与文档；不合并、不强推、不改保护或冒用身份 | APPLIED |

本记录不构成独立第二人Review；D-013只完成数据库开发单元，不把SKI/LIFT/VER业务任务写成完成。

## SC-20261201-09

| Skill | 实际读取文件 | 适用性 | 实际执行步骤 | 验证状态 |
|---|---|---|---|---|
| project-governance | AGENTS、本Skill、DEVELOPMENT、任务板、契约/日志/Git状态 | 适用：新迁移、公共HTTP和安全边界 | 从已推送04d15fd恢复；先识别价格缺口；限定后端；保持任务IN_PROGRESS并同步强制文档 | APPLIED |
| contract-change | 本Skill及DB/API/ENUM/流程/ER/冻结/需求/任务板/确认/决策 | 适用：V8价格列与公共响应DTO | 追加V8并同步API/DB；ENUM无新值，ER关系/需求/流程不变且记录理由 | APPLIED |
| test-evidence | 本Skill | 适用：真实匿名HTTP、迁移、失败复测与完整回归 | 记录21默认、11/12失败、12/12复测、197全量、V1~V8空库和NOT RUN边界 | APPLIED；TE-20261201-09 |
| git-pr | 本Skill、TEAM_WORKFLOW | 适用：独立提交/推送及PR #3证据 | 只提交D-014；不合并、不强推、不改保护或身份 | APPLIED |

本记录不构成独立第二人Review；公共查询结果不替代下单容量锁。

## SC-20261201-10

| Skill | 实际读取文件 | 适用性 | 实际执行步骤 | 验证状态 |
|---|---|---|---|---|
| project-governance | AGENTS、本Skill、DEVELOPMENT、任务板、开发/操作/测试日志、Git/GitHub状态 | 适用：跨booking/order/winter的事务开发 | 从已推送8b1c6ef恢复；限定后端；先核对取消/过期释放；同步强制文档并执行完整门禁 | APPLIED |
| contract-change | 本Skill及API/DB/流程/冻结/确认/决策/任务板 | 适用：启用公开CreateOrder选择和OrderItem响应 | D-015同步所有受影响消费者；无枚举、ER或Flyway变化并明确不适用理由；保持v1.0-rc | APPLIED |
| test-evidence | 本Skill | 适用：真实PostgreSQL行锁、事务回滚、HTTP与失败复测 | 记录环境/调度竞态失败、最终36/36定向、21/21默认、203/203全量及NOT RUN边界 | APPLIED；TE-20261201-10 |
| git-pr | 本Skill、TEAM_WORKFLOW | 适用：后续提交/推送和PR #3同步 | 仅提交D-015后端与文档；不合并、不强推、不改保护或身份 | APPLIED |

本记录不构成独立第二人Review；用户授权负责人自审实施，前端设计未被本单元决定。

## SC-20261201-11

| Skill | 实际读取文件 | 适用性 | 实际执行步骤 | 验证状态 |
|---|---|---|---|---|
| project-governance | AGENTS、本Skill、DEVELOPMENT、任务板、契约/决策/操作/测试日志与Git/GitHub状态 | 适用：新迁移、公共HTTP、安全与跨模块事务 | 从已推送70b581d恢复；fetch确认远端0/0与PR #3无新Review；四项歧义先请用户选择再实现；限定后端；同步强制文档 | APPLIED |
| contract-change | 本Skill及DB/API/ENUM/流程/冻结/确认/决策/任务板 | 适用：V9 failure_code、PaymentResponse/核销DTO、新错误码 | 八项消费者逐项：DATABASE_CONTRACT加V9与签发/VOID规则；API_CONTRACT加verificationCodes/核销语义/4错误码；ENUMS加VerificationStatus转换；BUSINESS_FLOWS改核销流程；DATABASE_DESIGN无新关系或候选码故不改；CONTRACT_FREEZE加版本记录；REQUIREMENTS业务范围已覆盖故不改；TEAM_TASK_BOARD更新验收。保持v1.0-rc | APPLIED |
| test-evidence | 本Skill | 适用：真实HTTP/PostgreSQL、迁移、并发与失败复测 | 记录环境/端口5533、定向11/11+6/6、默认21/21、空库V1→V9 9/9、全量两次失败与最终220/220、NOT RUN边界 | APPLIED_WITH_RETRIES；TE-20261201-11 |
| git-pr | 本Skill、TEAM_WORKFLOW | 适用：后续提交/推送和PR #3证据同步 | 只提交VER-01后端与文档；显式推feature分支；不合并、不强推、不改保护或身份 | APPLIED |

本记录只证明项目内可复核过程，不构成独立第二人Review；签发/VOID生命周期为负责人裁定，前端交互与视觉未被本单元决定。

## SC-20261201-12

| Skill | 实际读取文件 | 适用性 | 实际执行步骤 | 验证状态 |
|---|---|---|---|---|
| project-governance | AGENTS、本Skill、DEVELOPMENT、任务板、契约/决策/操作/测试日志与Git/GitHub状态 | 适用：新迁移与数据库结构变更 | 从已推送cb60d89恢复；fetch确认远端0/0与PR #3无新Review；两项结构歧义先请用户选择再实现；限定后端数据库 | APPLIED |
| contract-change | 本Skill及DB/API/ENUM/流程/ER/冻结/需求/任务板/确认/决策 | 适用：V10装备结构与package_component补建 | 八项消费者逐项：DATABASE_CONTRACT加V10结构与D-020~D-022；ENUMS补V10落库说明；BUSINESS_FLOWS加D-020/021落地；DATABASE_DESIGN补装备关系；CONTRACT_FREEZE加版本记录；REQUIREMENTS FR-F已覆盖不改；API_CONTRACT无端点/DTO变化不改；任务板更新。保持v1.0-rc | APPLIED |
| test-evidence | 本Skill | 适用：真实PostgreSQL约束/排斥/并发/触发器与空库迁移 | 记录空库V1→V10 9/9、定向四轮失败与10/10、默认21/21、全量230/230及NOT RUN边界 | APPLIED_WITH_RETRIES；TE-20261201-12 |
| git-pr | 本Skill、TEAM_WORKFLOW | 适用：后续提交/推送和PR #3证据同步 | 只提交EQ-01数据库地基；显式推feature分支；不合并、不强推、不改保护或身份 | APPLIED |

本记录只证明项目内可复核过程，不构成独立第二人Review；ASSET跨表排斥限制已登记，前端交互与视觉未被本单元决定。

## SC-20261201-13

| Skill | 实际读取文件 | 适用性 | 实际执行步骤 | 验证状态 |
|---|---|---|---|---|
| project-governance | AGENTS、本Skill、DEVELOPMENT、任务板、契约/决策/操作/测试日志与Git/GitHub状态 | 适用：跨模块新增、公共HTTP、安全白名单与并发 | 从已推送0f5a720恢复；fetch确认远端0/0与PR #3无新Review；四项歧义先请用户选择；限定后端；同步强制文档 | APPLIED |
| contract-change | 本Skill及API/DB/ENUM/流程/ER/冻结/确认/决策/任务板 | 适用：启用equipmentSelections、装备端点DTO与D-027幂等语义 | API_CONTRACT改装备段并新增DTO；DATABASE_CONTRACT补履约时间边界与`updated_at`说明；ENUMS/流程/E R已覆盖故不改并记录理由；D-023~D-027入决策日志；任务板EQ-02置DONE | APPLIED |
| test-evidence | 本Skill | 适用：真实HTTP/PostgreSQL、并发、跨表协同与多轮失败复测 | 记录四轮定向失败与修复、默认21/21、全量245含诊断类与删除后243/243、NOT RUN边界 | APPLIED_WITH_RETRIES；TE-20261201-13 |
| git-pr | 本Skill、TEAM_WORKFLOW | 适用：后续提交/推送与PR #3证据同步 | 只提交EQ-02后端与文档；显式推feature分支；不合并、不强推、不改保护或身份 | APPLIED |

本记录只证明项目内可复核过程，不构成独立第二人Review；D-027的幂等语义收敛与押金不单独退还均为负责人裁定，前端交互与视觉未被本单元决定。

## SC-20261201-14

| Skill | 实际读取文件 | 适用性 | 实际执行步骤 | 验证状态 |
|---|---|---|---|---|
| project-governance | AGENTS、本Skill、DEVELOPMENT、任务板、契约/决策/操作/测试日志与Git状态 | 适用：缺陷整改、跨模块事务、公共HTTP与文档状态修复 | 从已推送771c936恢复；检查分支/HEAD/工作区/远端分歧；先报告范围与授权；限制在装备后端、测试和文档；全量门禁闭环 | APPLIED |
| contract-change | 本Skill及DB/API/ENUM/流程/ER/冻结/需求/任务板/决策 | 适用：新增维修完成端点并收紧装备生命周期 | API/DB/流程/冻结/需求/任务板同步D-028；ENUMS与ER/数据库设计因无新值、表或关系不改并记录理由；版本保持v1.0-rc | APPLIED |
| test-evidence | 本Skill | 适用：真实HTTP/PostgreSQL、并发、回滚与失败复测 | 记录编译失败、容器名环境失败、19项断言失败与修复；无请求体契约复核后再次定向19/19、默认21/21、全量249/249，并记录NOT RUN边界 | APPLIED_WITH_RETRIES；TE-20261201-14 |
| git-pr | 本Skill、TEAM_WORKFLOW | 适用：检查分支/远端、常规提交推送与PR事实同步 | fetch确认远端功能分支0/0；主修复提交`2f00a54`并显式推送；读回并更新PR #3过期标题/正文；不合并、不改base/保护、不强推或改历史 | APPLIED |

本记录只证明项目内可复核过程，不构成独立第二人Review；D-028为负责人批准的缺陷修复，前端交互与视觉未被本单元决定。

## SC-20261201-15

| Skill | 实际读取文件 | 适用性 | 实际执行步骤 | 验证状态 |
|---|---|---|---|---|
| project-governance | AGENTS、本Skill、DEVELOPMENT、任务板、最新开发/操作/问题日志及Git/GitHub状态 | 适用：PR合并、冲突处理、集成回归与文档收口 | 恢复真实状态；先读全链拓扑；发现旧契约冲突时停止机械合并并调整为最终分支单次集成；合并后测试与文档闭环 | APPLIED |
| contract-change | 未读取 | 不适用：本轮不改变DB/API/ENUM/业务规则，只合并已批准历史并记录集成事实 | 未修改公共契约事实源语义；旧#2状态不恢复到当前树 | NOT APPLICABLE |
| git-pr | 本Skill、TEAM_WORKFLOW | 适用：合并、改PR base、冲突策略与分层PR关闭 | 记录分支/HEAD/远端；#2/#3合并；不rebase/强推/删分支；#5~#9仅在祖先检查通过后关闭为superseded | APPLIED |
| test-evidence | 本Skill | 适用：develop默认及PostgreSQL全量门禁 | 记录命令、环境、退出码、21/21与249/249、Flyway10迁移以及无CI/Review边界 | APPLIED；TE-20261201-15 |

本记录仅证明负责人授权下的项目内集成过程，不构成独立第二人Review或CI证据。

## SC-20261201-16

| Skill | 实际读取文件 | 适用性 | 实际执行步骤 | 验证状态 |
|---|---|---|---|---|
| project-governance | AGENTS、本Skill、DEVELOPMENT、任务板、开发/操作/问题日志、契约与Git/GitHub状态 | 适用：设计研究、契约核对与文档同步 | 恢复真实状态（分支/HEAD/工作树/远端/Issue #10）；任务分类RESEARCH+DESIGN+DOC+GIT；核对契约不改语义；同步强制文档并执行diff门禁 | APPLIED |
| contract-change | API/DB/ENUM/流程/冻结（只读核对） | 不适用：本轮不修改任何契约语义，仅登记G1~G9缺口待后续任务裁定 | 未修改公共契约事实源 | NOT APPLICABLE |
| git-pr | 本Skill、TEAM_WORKFLOW | 适用：docs分支提交/推送 | 记录分支/HEAD/远端；仅提交设计文档与治理日志；不合并、不强推、不改保护或身份 | APPLIED |
| test-evidence | 本Skill | 适用：记录无产品代码轮的NOT RUN边界与外部调研证据 | 记录参考站访问成败、`git diff --check`与后端测试NOT RUN | APPLIED；TE-20261201-16 |

本记录不构成独立第二人Review；设计方案待用户确认，不视为已批准实施。

## SC-20261201-17

| Skill | 实际读取文件 | 适用性 | 实际执行步骤 | 验证状态 |
|---|---|---|---|---|
| project-governance | 本Skill、开发/操作/问题日志、Git状态 | 适用：发现他人/并行会话未提交改动后的暂停、报告与用户裁定执行 | 识别交错改动→暂停提交→AskUserQuestion由用户裁定「合并保留两套」→去重与补登→diff门禁 | APPLIED |
| contract-change | 未读取 | 不适用：本轮不修改任何契约语义 | 未修改公共契约事实源 | NOT APPLICABLE |
| git-pr | 本Skill、TEAM_WORKFLOW | 适用：docs分支提交/推送与PR创建 | 提交合并后的完整工作区、推送、创建目标develop的PR；不合并、不强推、不改保护或身份 | APPLIED |
| test-evidence | 本Skill | 适用：记录无产品代码轮的NOT RUN边界与冲突核验 | 记录grep核验、diff --check与后端NOT RUN | APPLIED；TE-20261201-17 |

本记录不构成独立第二人Review；合并方式为用户明确裁定，非代理自行决定。

## SC-20261201-17

| Skill | 实际读取文件 | 适用性 | 实际执行步骤 | 验证状态 |
|---|---|---|---|---|
| project-governance | AGENTS、本Skill、DEVELOPMENT、任务板、`development-log/2026-12.md`（前段）、OPERATION_LOG、ISSUES、契约（API/DB/ENUM/流程/需求/范围）与 Git 状态 | 适用：设计研究、契约核对、文档同步 | 恢复真实状态（分支/HEAD/工作树/远端/`frontend/` 不存在）；任务分类 RESEARCH+DESIGN+DOC；核对契约后只登记缺口不改语义；发现并行产物后按用户裁定"两套分开、互不干扰"处理，未删除/覆盖任何他人或既有内容 | APPLIED |
| contract-change | API/DB/ENUM/流程/需求/范围（只读） | 不适用：本轮**未修改任何契约语义**，仅登记前端可交付性缺口 F-01~F-12 待后续裁定 | 未改动 API_CONTRACT、DATABASE_CONTRACT、ENUMS、BUSINESS_FLOWS 任何一行 | NOT APPLICABLE（只读核对） |
| test-evidence | 本Skill | 适用：记录无产品代码轮的 NOT RUN 边界与外部调研证据 | 记录三站抓取成功/失败/404、curl 失败、围栏配对检查、`git diff --check` 退出码与后端测试 NOT RUN | APPLIED；TE-20261201-17 |
| git-pr | 本Skill、TEAM_WORKFLOW | 适用：docs 分支提交/推送与 PR | 记录分支/HEAD/远端；仅提交设计文档与治理日志；不合并、不强推、不改保护、不冒用身份 | 该受限子会话曾因 `.git/index.lock` 权限而 BLOCKED；后续并行治理会话成功提交/推送 `d684d38`、`01e9345` 并创建 PR #12，最终为 APPLIED |
| diagnose-windows-sandbox-acl | SKILL.md 与其脚本 | 适用：`.git` 目录写入被拒 | 单次授权运行；`.git` 缺 WRITE_OWNER → 补授并验证 verified；受限模式复跑仍被拒，按 Skill 要求在报告中说明并交还用户决定 | APPLIED；修复已验证但原始受限操作仍失败 |

本记录只证明项目内可复核过程，不构成独立第二人 Review。设计方案（`F-*` 与 `G*` 两套并行）均待用户确认，均不视为已批准实施；`frontend/` 工程未创建。

## SC-20261201-18

| Skill | 实际读取文件 | 适用性 | 实际执行步骤 | 验证状态 |
|---|---|---|---|---|
| project-governance | AGENTS、本Skill、DEVELOPMENT、任务板、TEAM_WORKFLOW、契约、最新开发/操作/问题日志及 Git/GitHub 状态 | 适用：并行设计收口、文档一致性、问题登记与 PR 状态核对 | 恢复真实 HEAD/远端/PR/Issue；识别并保留他人/并行修改；只改设计与治理文档；记录 F-13 与验证边界 | APPLIED |
| contract-change | 本Skill及 API/DB/ENUM/流程/冻结/需求（只读） | 不适用：发现并登记 F-13，但本轮禁止且未修改公共契约语义 | 对照 Controller 与 API 契约；把差异记入 ISSUES，留待后续批准流程 | NOT APPLICABLE（只读核对） |
| test-evidence | 本Skill | 适用：文档结构、链接、范围、diff 检查与 NOT RUN 边界 | 记录围栏/Mermaid静态检查、相对链接、正式编号、范围和 `git diff --check`，产品测试如实 NOT RUN | APPLIED；TE-20261201-18 |
| git-pr | 本Skill、TEAM_WORKFLOW、PR #12 实时状态 | 适用：追加文档提交与推送到既有 PR | 核实分支/HEAD/远端/PR；只暂存明确文档；计划常规提交推送，不合并、不强推、不改保护或身份 | APPLIED（提交结果以本轮 Git 输出为准） |
| computer-use | bundled Skill、guidance、confirmations | 适用：实访参考网站并观察桌面/移动布局 | 只读访问 Whistler/Verbier/Campspot；Whistler 风控失败如实记录，Verbier/Campspot 观察成功；未提交表单或传输数据 | APPLIED |

本记录不构成独立 Review；浏览器截图仅作临时观察，未复制第三方图片/代码进仓库。F-13 是问题登记，不是已批准的契约变更。

## SC-20261202-01

| Skill | 实际读取文件 | 适用性 | 实际执行步骤 | 验证状态 |
|---|---|---|---|---|
| project-governance | AGENTS、本Skill、DEVELOPMENT、任务板、TEAM_WORKFLOW、最新设计/开发/审计记录及 Git/GitHub 状态 | 适用：研究、跨文档统一、开工门禁与 PR 更新 | 恢复分支/远端/PR/Issue；识别既知未跟踪目录；先统一文档，不越过 PR 合并门禁创建前端工程 | APPLIED |
| computer-use | bundled Skill、guidance、confirmations | 适用：真实浏览器观察三站首屏 | 只读观察 Verbier/Campspot/Whistler；未登录、提交表单、接受权限或绕过网站错误页 | APPLIED |
| test-evidence | 本Skill | 适用：记录外部请求、文档结构、范围与 NOT RUN 边界 | 记录三站请求/渲染差异、围栏、链接、路由、保护范围、临时文件删除和 `git diff --check` | APPLIED；TE-20261202-01 |
| git-pr | 本Skill、TEAM_WORKFLOW、PR #12 实时状态 | 适用：更新既有设计 PR | fetch 后确认双方无分歧；只暂存明确文档；`0b1b535`/`4087174` 常规推送；同步并回读 PR 描述；不合并、不强推、不改保护 | APPLIED；PR #12 OPEN |
| contract-change | 未触发语义修改 | 不适用：本轮只记录/统一消费者设计，F-01~F-13 状态未改，公共契约零差异 | 未修改 API_CONTRACT、DATABASE_CONTRACT、ENUMS、BUSINESS_FLOWS | NOT APPLICABLE |

本记录不构成独立 Review，也不把对第三方 HTML/CSS 的观察当作复制授权。用户已批准统一方向，但 PR 合并仍按 Git 门禁单独授权。

## SC-20261202-02

| Skill | 实际读取文件 | 适用性 | 实际执行步骤 | 验证状态 |
|---|---|---|---|---|
| project-governance | AGENTS、本Skill、DEVELOPMENT、任务板、开发/操作/测试日志、设计基线、API/ENUM契约及Git/GitHub状态 | 适用：PR合并、正式工程创建、代码/文档同步与结束闭环 | 恢复真实状态；确认明确授权；从合并后develop派生分支；限制到INF-05；保护既有未跟踪目录；同步强制文档与范围证据 | APPLIED |
| git-pr | 本Skill、TEAM_WORKFLOW、PR #12/#13实时状态 | 适用：合并设计PR、创建/推送feature分支与新PR | 按用户明确授权常规merge #12；验证祖先与develop基线；常规推送`edb95ab`并创建PR #13；不强推、不改保护/历史/身份，不合并前端PR | APPLIED |
| test-evidence | 本Skill | 适用：前端lint/build、首轮失败、视觉边界与NOT RUN状态 | 保留首轮TS构建失败及修复；记录最终lint/build退出码、桌面PASS、移动UNVERIFIED、后端NOT RUN | APPLIED；TE-20261202-02 |
| computer-use | bundled Skill、guidance、confirmations | 适用：本地页面浏览器视觉核验 | 浏览器控制通道 `Transport closed` 后停止复用；改用现有Edge headless只读本地页面；未登录、提交或传输数据 | APPLIED with fallback |
| contract-change | API/ENUM只读核对 | 不适用：本轮仅实现消费者类型/映射，未改变API、DB、ENUM或业务流程语义 | 公共契约文件零修改；F-01~F-13状态未擅自改变 | NOT APPLICABLE |

本记录不构成独立第二人 Review。基础页和基础设施模块仅证明 INF-05 工程初始化，不证明真实业务功能或端到端联调。

## SC-20261202-03

| Skill | 实际读取文件 | 适用性 | 实际执行步骤 | 验证状态 |
|---|---|---|---|---|
| project-governance | AGENTS、本Skill、DEVELOPMENT、任务板、最新开发/审计日志、ARCHITECTURE、API/ENUM与前端设计基线、Git/PR状态 | 适用：INF-06多文件公共层 | 恢复分支/远端/PR/工作树；限制到路由/守卫/四态；不触碰既有未跟踪目录；同步文档与结束门禁 | APPLIED |
| test-evidence | 本Skill | 适用：依赖安装失败、Node测试、lint/build、浏览器抽查与NOT RUN边界 | 保留Vitest安装失败、lint警告与首轮chunk警告；追加修复后复测；区分PASS/UNVERIFIED/NOT RUN | APPLIED；TE-20261202-03 |
| git-pr | 本Skill、TEAM_WORKFLOW、PR #13实时状态 | 适用：在已公开feature分支追加提交与更新PR | 核对0/0分歧；`01e2f08`常规推送并同步PR标题/正文；“继续”不解释为合并授权；不强推/改保护/历史 | APPLIED |
| contract-change | API/ENUM只读核对 | 不适用：Route壳和守卫只消费既有CUSTOMER/ADMIN与错误契约，未改变公共语义 | API/DB/ENUM/BUSINESS_FLOWS保持零修改 | NOT APPLICABLE |
| computer-use | 未再次调用桌面控制通道 | 不适用：本轮使用既有Edge headless命令读取本地页面，不控制Windows应用UI | 无第三方数据传输、登录或表单提交 | NOT NEEDED |

本记录不构成独立Review。静态Route壳明确标注未联调，不能作为真实预订、订单、支付、核销或管理功能证据。

## SC-20261202-04

| Skill | 实际读取文件 | 适用性 | 实际执行步骤 | 验证状态 |
|---|---|---|---|---|
| project-governance | AGENTS、本Skill、任务板、开发日志、API/DB/ENUM/流程契约、前端设计与Git/PR状态 | 适用：UI-01多文件正式实现与文档闭环 | 恢复HEAD/远端/PR/工作树；限制到认证消费者；保留既有未跟踪目录；同步强制文档和结束门禁 | APPLIED |
| test-evidence | 本Skill | 适用：Node/lint/build、真实API、浏览器与失败路径 | 记录首轮解析/构建/启动失败、最终11/11、lint/build、隔离数据库联调、ADMIN正向UNVERIFIED及NOT RUN边界 | APPLIED；TE-20261202-04 |
| git-pr | 本Skill、TEAM_WORKFLOW、PR #13状态 | 适用：向既有feature分支追加提交、推送和PR说明 | 起始0/0；`f59ed08`只暂存明确文件；用户“继续”不解释为合并授权；计划常规推送，不强推/改保护/历史/身份 | APPLIED |
| contract-change | API/DB/ENUM/流程及后端Identity DTO/Controller只读核对 | 不适用：UI-01严格消费冻结接口，没有修改公共语义 | 公共契约零修改；未增加接口、角色、状态或认证体系 | NOT APPLICABLE |
| computer-use | bundled guidance与confirmation policy | 适用：本地页面视觉和真实登录/角色边界 | 只对localhost和一次性测试账户执行登录；账户创建通过终端写入隔离测试库；未使用用户真实凭据、未向第三方传输数据 | APPLIED |

本记录不构成独立Review。测试账户只属于隔离测试数据库；真实ADMIN成功登录因无测试凭据仍为UNVERIFIED。

## SC-20261202-05

| Skill | 实际读取文件 | 适用性 | 实际执行步骤 | 验证状态 |
|---|---|---|---|---|
| project-governance | AGENTS、本Skill、DEVELOPMENT、任务板、开发/操作/测试日志、设计基线、API/DB/ENUM/流程及Git/PR状态 | 适用：UI-02多文件正式实现、真实写库验证和文档闭环 | 恢复HEAD/远端/PR/工作树；限制到第一纵向切片；保护既有未跟踪目录；同步强制文档与结束门禁 | APPLIED |
| test-evidence | 本Skill | 适用：单测/lint/build、首次失败、真实API、浏览器、数据库事实与NOT RUN边界 | 记录首轮lint/build/启动失败和最终16/16、lint/build、订单#4与响应式证据；支付及剩余流程明确NOT RUN | APPLIED；TE-20261202-05 |
| git-pr | 本Skill、TEAM_WORKFLOW、PR #13状态 | 适用：向已公开feature分支追加提交、推送和PR说明 | 起始0/0；只暂存明确文件，`34280ae`常规推送；同步PR标题/正文并回读OPEN、MERGEABLE、无Review/CI；用户“继续”不解释为合并授权，不强推/改保护/历史/身份 | APPLIED |
| contract-change | 本Skill与API/DB/ENUM/流程、后端Controller/DTO只读核对 | 不适用：严格消费现有住宿目录、报价与创建订单语义，未修改公共契约 | 公共契约零修改；未新增接口、状态、字段或数据库对象 | NOT APPLICABLE（只读核对） |
| computer-use | bundled guidance与confirmation policy | 适用：localhost真实浏览器主流程和响应式核验 | 使用隔离测试账户与测试数据完成登录/本地测试订单创建；未使用用户真实凭据、未真实支付或向第三方传输数据；临时视口完成后已reset | APPLIED |

本记录不构成独立Review。隔离数据库中的订单#4和`UI02-`夹具是测试证据，不是生产订单或迁移数据；模拟支付及UI-02其余子流程仍未完成。

## SC-20261202-06

| Skill | 实际读取文件 | 适用性 | 实际执行步骤 | 验证状态 |
|---|---|---|---|---|
| project-governance | AGENTS、本Skill、DEVELOPMENT、任务板、开发/操作/测试日志、设计基线、API/DB/ENUM/流程及Git/PR状态 | 适用：UI-02支付子切片、真实写库验证与文档闭环 | 恢复HEAD/远端/PR/工作树；限制到既有支付契约消费者；保护既有未跟踪目录；同步强制文档并执行结束门禁 | APPLIED |
| test-evidence | 本Skill | 适用：单测/lint/build、浏览器、数据库事实、环境失败与NOT RUN边界 | 记录首轮lint warning、端口/psql环境失败、最终19/19、lint/build、失败→成功与数据库计数，不泄露凭据或幂等键 | APPLIED；TE-20261202-06 |
| git-pr | 本Skill、TEAM_WORKFLOW、PR #13状态 | 适用：向现有feature分支追加提交、推送和PR说明 | 起始0/0；只暂存明确文件并提交`e456c2e`；用户“继续”不解释为合并授权；常规推送，不强推、不改保护/历史/身份 | APPLIED |
| contract-change | 本Skill与API/DB/ENUM/流程、支付Controller/DTO只读核对 | 不适用：严格消费已有模拟支付和核销码语义，没有改变公共合同 | 公共契约、后端和Flyway零修改 | NOT APPLICABLE（只读核对） |
| computer-use | bundled guidance与confirmation policy | 适用：localhost创建隔离测试订单、模拟失败/成功及移动端核验 | 仅使用合成测试账户和本地测试数据；明确为模拟支付，不收集金融信息、不向第三方传输；临时视口已reset | APPLIED |

本记录不构成独立Review。订单#5是隔离测试数据；住宿无核销码分支已验证，票务一次性核销码浏览器分支仍为UNVERIFIED。

## SC-20261202-07

| Skill | 实际读取文件 | 适用性 | 实际执行步骤 | 验证状态 |
|---|---|---|---|---|
| project-governance | AGENTS、本Skill、DEVELOPMENT、任务板、开发/操作/测试日志、设计基线、API/DB/ENUM/流程及Git/PR状态 | 适用：UI-03研究、正式实现、真实浏览器验证与文档闭环 | 恢复HEAD/远端/PR/工作树；限制到用户订单消费者；保护既有未跟踪目录；同步强制文档并执行结束门禁 | APPLIED |
| test-evidence | 本Skill | 适用：单测/lint/build、真实订单浏览器路径、环境失败与NOT RUN边界 | 记录22/22、lint/build、订单列表/详情/移动端、旧弃用warning修正；取消写、票务码及错误态如实标为NOT RUN/UNVERIFIED | APPLIED；TE-20261202-07 |
| git-pr | 本Skill、TEAM_WORKFLOW、PR #13状态 | 适用：向现有feature分支追加提交、推送和PR说明 | 起始0/0；只暂存明确文件；用户“继续”不解释为合并授权；常规提交/推送并同步PR，不强推、不改保护/历史/身份 | APPLIED |
| contract-change | 本Skill与API/DB/ENUM/流程、订单Controller/DTO只读核对 | 不适用：只消费既有订单分页/详情/取消与核销码语义，没有改变公共合同 | 公共契约、后端和Flyway零修改；F-01/F-02/F-08仅按已登记限制降级呈现 | NOT APPLICABLE（只读核对） |

本记录不构成独立Review。外部网站仅用于设计研究；取消确认弹窗已验证，但最终写操作没有执行，不得写成取消接口已端到端通过。

## SC-20261203-01

| Skill | 实际读取文件 | 适用性 | 实际执行步骤 | 验证状态 |
|---|---|---|---|---|
| project-governance | AGENTS、本Skill、DEVELOPMENT、任务板、开发/操作/测试/问题日志、Git与GitHub状态 | 适用：审计整改、跨前后端回归、文档与集成准备 | 恢复分支/远端/工作树；分类为REVIEW/MAINTENANCE/TEST/FRONTEND/DOC/GIT；先说明授权；保护范围；完整闭环 | APPLIED |
| test-evidence | 本Skill | 适用：前端、后端、PostgreSQL、浏览器与数据库事实 | 保留Node`spawn EPERM`、SQL歧义与测试用户外键清理失败；追加最终22/22、21/21、249/249及取消状态证据；未验证项继续标记 | APPLIED；TE-20261203-01 |
| git-pr | 本Skill、TEAM_WORKFLOW、PR #13实时查询与本地远端分歧 | 适用：本轮提交、PR #13集成和版本PR准备 | 用户已明确批准继续既定集成；合并前检查完整diff/测试/文档，禁止强推/改保护/历史；版本PR只创建不合并 | APPLIED |
| contract-change | 本Skill及四份事实源只读边界 | 不适用：本轮只验证既有取消/状态语义并修正文档状态，没有改变公共合同 | API/DB/ENUM/BUSINESS_FLOWS、后端Java及Flyway零修改；不重新实现已关闭D-028 | NOT APPLICABLE |
| computer-use | bundled Skill、guidance、confirmations、API | 适用：localhost真实空态、错误态与取消页面 | 使用一次性隔离账户；最终取消属于取消预订，按政策在动作时停下请求确认，由用户亲自点击；随后读取已取消页面与console 0 error/warn | APPLIED |

本记录不构成独立Review。所有账户、订单和资源仅位于`snowfield_test`，不连接真实支付或第三方系统。

## SC-20261203-02

| Skill | 实际读取文件 | 适用性 | 实际执行步骤 | 验证状态 |
|---|---|---|---|---|
| project-governance | AGENTS、本Skill、DEVELOPMENT、任务板、报告README、需求/架构/DB/流程事实源及Git/PR状态 | 适用：PR集成、版本PR和正式报告多文件任务 | 验证PR #13 CLEAN/MERGEABLE与锁定head；按明确授权合并；同步develop并创建不合并的版本PR；从最新develop派生报告分支；同步强制文档 | APPLIED |
| git-pr | 本Skill、TEAM_WORKFLOW、PR #13/#14实时状态 | 适用：合并、同步、分支和PR | #13合并SHA`02d5083`且祖先检查通过；#14仅创建保持OPEN；报告分支不直接写develop，不强推/删分支/改保护历史 | APPLIED |
| test-evidence | 本Skill | 适用：报告引用测试与文档静态检查 | 只引用TE-20261203-01等现有证据；文档单元产品测试NOT RUN；最终静态检查另行执行 | APPLIED；TE-20261203-02 |
| contract-change | 公共契约只读引用 | 不适用：报告转述当前事实，不改变API/DB/ENUM/业务语义 | 四份公共事实源零修改，`v1.0-rc`状态保持 | NOT APPLICABLE |

本记录不构成独立Review或最终报告验收；截图、视频和未运行性能场景仍需真实补齐。

## SC-20261203-03

| Skill | 实际读取文件 | 适用性 | 实际执行步骤 | 验证状态 |
|---|---|---|---|---|
| project-governance | AGENTS、本Skill、DEVELOPMENT、任务板、开发/审计日志、Git/PR实时状态 | 适用：新增性能脚本、真实运行和证据归档 | 从最新develop派生独立分支；先复核契约/现有runner；最小实现；真实运行；同步CHANGELOG、任务板、测试计划及OP/TE/SC | APPLIED |
| test-evidence | 本Skill | 适用：JMeter与数据库断言 | 记录环境、命令参数、两次前置失败、冒烟/正式指标、JTL路径、1/1/1副作用、0/0/0清理和诚实边界 | APPLIED；TE-20261203-03 |
| git-pr | 本Skill | 适用：分支及后续提交/PR | 分支来自`develop@02d5083`；报告PR #15保持OPEN；未合并、强推、删分支、改保护/权限/历史 | APPLIED |
| contract-change | API/DB/ENUM/BUSINESS_FLOWS只读核对 | 不适用：JMX消费现有创建订单契约，fixture只写测试数据，不改结构或语义 | 公共契约零修改，Flyway零修改 | NOT APPLICABLE |

本记录不构成独立Review；本机短时JMeter结果不代表生产SLA。

## SC-20261203-04

| Skill | 实际读取文件 | 适用性 | 实际执行步骤 | 验证状态 |
|---|---|---|---|---|
| project-governance | AGENTS、本Skill、DEVELOPMENT、任务板、开发/审计日志、Git/PR状态、路由和启动配置 | 适用：多PR集成、冲突解决和验收文档 | 恢复状态；锁定head合并；保留冲突两侧证据；从最新develop派生文档分支；同步强制文档并准备结束门禁 | APPLIED |
| git-pr | 本Skill、TEAM_WORKFLOW、PR #14/#15/#16实时状态 | 适用：合并、同步、分支、后续PR | #16/#15按用户授权常规merge并核验祖先；短SHA失败保留；#14待手册进入develop后合并；无强推/改历史/保护/权限 | APPLIED |
| test-evidence | 本Skill | 适用：合并门禁、报告/手册静态验证和已有产品证据引用 | 不重写既有测试；产品回归NOT RUN；静态门禁见TE-20261203-04 | APPLIED |
| contract-change | 公共契约只读核对 | 不适用：验收手册只消费现有路由、API和数据边界 | API/DB/ENUM/BUSINESS_FLOWS及Flyway零修改 | NOT APPLICABLE |

本记录不构成独立Review；最终人工产品验收由用户亲自执行并记录。

## SC-20261203-05

| Skill | 实际读取文件 | 适用性 | 实际执行步骤 | 验证状态 |
|---|---|---|---|---|
| project-governance | AGENTS、本Skill、DEVELOPMENT、验收手册、任务/开发/审计日志及Git状态 | 适用：环境诊断、脚本修复、文档和Git闭环 | 恢复分支/工作树/远端；区分环境与代码根因；最小修复；保留用户亲自验收边界；同步强制文档 | APPLIED |
| test-evidence | 本Skill | 适用：真实失败、Windows端口事实、脚本负路径及NOT RUN边界 | 保留Compose/模板原始失败；记录inspect/netsh/监听结果；执行语法解析；脚本负路径和产品验收按用户边界均NOT RUN | APPLIED；TE-20261203-05 |
| git-pr | 本Skill | 适用：修复分支、提交、推送和PR | 从最新develop派生；完整diff与`git diff --check`后常规提交/推送；未取得新PR合并授权，不合并 | APPLIED |
| contract-change | API/DB/ENUM/BUSINESS_FLOWS只读边界 | 不适用：只改本机端口说明与诊断脚本，不改变公共契约或数据库结构 | 四份公共事实源、Flyway、DTO及前后端产品代码零修改 | NOT APPLICABLE |

本记录不构成独立Review；脚本负路径通过不等于数据库或产品功能通过，最终人工验收由用户亲自执行。

## SC-20261204-06

| Skill | 实际读取文件 | 适用性 | 实际执行步骤 | 验证状态 |
|---|---|---|---|---|
| project-governance | AGENTS、本Skill、DEVELOPMENT、任务板、API契约、前端搜索代码、fixture、审计日志及Git状态 | 适用：人工验收故障诊断和前端修复 | 恢复真实分支；只读复现两个营地；区分fixture/API与前端根因；从develop创建独立分支；同步强制文档 | APPLIED |
| test-evidence | 本Skill | 适用：真实GET、Node测试、lint、build与用户验收边界 | 保留沙箱`spawn EPERM`；授权复测22/22、lint/build；真实ID1/ID7查询；浏览器流程NOT RUN | APPLIED；TE-20261204-06 |
| git-pr | 本Skill、TEAM_WORKFLOW及Git状态 | 适用：分支、后续提交/推送/PR | 与端口PR #18分离，从最新develop派生；完整diff和门禁后常规提交/PR，未经批准不合并 | APPLIED |
| contract-change | API_CONTRACT只读核对 | 不适用：前端开始消费既有`campgroundId`查询字段，不修改公共API、DTO、数据库、枚举或流程 | 公共契约和Flyway零修改 | NOT APPLICABLE |

本记录不构成独立Review；自动测试通过不等于用户浏览器全流程通过。


## SC-20261222-01

| Skill | 实际读取文件 | 适用性 | 实际执行步骤 | 验证状态 |
|---|---|---|---|---|
| project-governance | AGENTS、本Skill、DEVELOPMENT、TEAM_TASK_BOARD、API/DB 契约、审计日志、Git/GitHub 状态 | 适用：环境恢复、双修复合并、版本 PR、报告补齐 | 恢复真实分支/工作树/远端；分类 MAINTENANCE+GIT+TEST+DOC；先计划后执行并取得用户“批准，继续”；分支保护受阻即停止；结束同步 7 份治理文档 | APPLIED |
| git-pr | 本Skill、AGENTS、TEAM_WORKFLOW、Git/GitHub 状态 | 适用：合并、release 分支、PR #20 | 核对完整 diff→合并 #18→解决 #19 冲突（双方记录全保留）→合并后回归→release 分支→PR #20；受阻于保护规则时不绕过 | APPLIED |
| test-evidence | 本Skill、既有 TE 记录 | 适用：全量回归、干净库迁移、主流程 API、截图/视频证据 | 保留 228 errors 两轮真实失败与根因；记录命令/环境/退出码；249/249、V1→V10、API 全链路、22/22 均真实执行；JMeter 长稳态标 NOT RUN | APPLIED；TE-20261222-01/02 |
| contract-change | API_CONTRACT、DATABASE_CONTRACT、DATABASE_DESIGN | 不适用：未修改公共契约；`/resource-types` 缺参 500 只记录缺陷不改契约 | 契约与 Flyway 零修改；新增 demo 脚本不进入契约 | NOT APPLICABLE |
| computer-use | 本Skill | 适用：浏览器截图与视频录制 | 使用窗口级/CDP 操作自有浏览器实例，未操作用户已有标签页；未使用系统输入；结束后关闭自有页面 | APPLIED |

本记录不构成独立 Review；249/249 与截图通过不等于管理端、套餐、统计或长稳态性能已验证。


## SC-20261222-02

| Skill | 实际读取文件 | 适用性 | 实际执行步骤 | 验证状态 |
|---|---|---|---|---|
| project-governance | AGENTS、本Skill、Git/GitHub 状态、TEAM_TASK_BOARD | 适用：分支保护受阻后的合规处理 | 先恢复网络与真实远端状态；发现 Protected branch 后改走 PR 流程；遇到 review 硬限制即停止并报告 | APPLIED |
| git-pr | 本Skill、AGENTS §15 | 适用：分支、PR #21、release 同步、PR #20 | 建分支→推送→PR #21→合并→release 快进；PR #20 受阻时不修改保护、不自批、不冒用身份 | APPLIED |
| test-evidence | 本Skill、既有 TE | 适用：记录本轮阻塞与重试 | 如实记录 push rejected、review 被拒等真实输��与退出码 | APPLIED；TE-20261222-03 |
| contract-change | 无 | 不适用：无契约变更 | 契约与迁移零修改 | NOT APPLICABLE |

本记录不构成独立 Review；PR #20 仍待所有者本人批准。

## SC-20261223-01

| Skill | 实际读取文件 | 适用性 | 实际执行步骤 | 验证状态 |
|---|---|---|---|---|
| project-governance | AGENTS、本Skill、DEVELOPMENT、TEAM_TASK_BOARD、ISSUES、开发日志、报告草稿、Git/GitHub 状态 | 适用：协作核实与交接文档 | 先恢复真实分支/工作树/远端与保护状态；分类 DOC+RESEARCH；只做文档新增；结束时逐项同步开发日志、任务板、CHANGELOG、TE、OP、SC | APPLIED |
| git-pr | 本Skill、AGENTS §15、GitHub 保护与 PR 状态 | 部分适用：只执行只读核查与 `fetch` | 只执行 `git fetch origin --prune`；未提交、未推送、未建/合 PR、未审批、未改保护/权限/历史/全局配置 | APPLIED（只读范围） |
| test-evidence | 本Skill、既有 TE 记录 | 适用：记录本轮只读核查 | 如实记录默认 fetch 失败（退出码 1）与临时代理成功（退出码 0）；构建与测试全部标 **NOT RUN**，仅引用既有归档；保留报告封面过时引用 | APPLIED；TE-20261223-01 |
| contract-change | 无 | 不适用：无契约变更 | 未修改 API/DB/ENUM/业务流程任何事实源，未新增迁移 | NOT APPLICABLE |
| computer-use | 无 | 不适用：本轮无浏览器/GUI 操作 | 无 | NOT APPLICABLE |

本记录不构成独立 Review；交接文档不改变任何任务的真实完成状态，PR #20 仍待负责人决定。


## SC-20261223-02

| Skill | 实际读取文件 | 适用性 | 实际执行步骤 | 验证状态 |
|---|---|---|---|---|
| project-governance | AGENTS、本Skill、DEVELOPMENT、TEAM_TASK_BOARD、ISSUES、Git/GitHub 状态 | 适用：版本发布合并与合并后闭环 | 启动恢复真实分支/保护/review 状态；分类 GIT+TEST+DOC；用户授权后合并；main 复验；同步 AGENTS §7/TEAM_WORKFLOW/DEVELOPMENT/交接说明/任务板/CHANGELOG/审计 | APPLIED |
| git-pr | 本Skill、AGENTS §15、PR #20/#24 状态、分支保护 | 适用：合并 PR、同步分支、发 PR | 复查 PR #20 APPROVED/CLEAN→GraphQL 失败后确认未合并→REST merge commit；`main` 快进后新建 `docs/post-release-closure`；PR 到 develop（0 批准）并合并；develop→main 文档 PR 提审等待 Approve；未改保护/权限/历史/全局配置 | APPLIED |
| test-evidence | 本Skill、既有 TE | 适用：main 合并后回归 | 真实重跑并归档默认 21/21、PostgreSQL 249/249、前端 22/22、lint/build PASS，退出码 0；干净库/API 沿用旧归档标 NOT RUN；保留 GraphQL EOF 失败记录 | APPLIED；TE-20261223-02 |
| contract-change | 无 | 不适用：未修改公共契约 | API/DB/ENUM/业务流程四份事实源未改，Flyway 仍 V1–V10 | NOT APPLICABLE |
| computer-use | 无 | 不适用：本轮无浏览器/GUI 操作 | 无 | NOT APPLICABLE |

本记录不构成独立 Review；PR #20 的独立 Review 证据是 `Janovo2117` 于 2026-12-23T06:19:24Z 的 APPROVED（review 6474294277）。PR #24 未合并，main 文档发布仍待审。


## SC-20261223-03

> 编号说明：原 PR #24 分支内曾使用 `SC-20261223-01`，与 develop 同日条目重号；按追加式规则改号为 `SC-20261223-03`，原文不改写。作者：`Janovo2117`。

| Skill | 状态 | 证据 |
|---|---|---|
| project-governance | APPLIED | 核对分支、工作区、任务板与现有问题。修复限定为全局异常映射和接口回归，见 OP-20261223-03。 |
| git-pr | APPLIED | 核对 `HEAD`、`origin/develop` 与远端分支。本轮检查本地 diff，等待人工审查与集成。 |
| test-evidence | APPLIED | 保留环境失败、修复前回归失败和修复后通过的结果，见 TE-20261223-03。 |
| contract-change | NOT APPLICABLE | 使行为符合现有 HTTP 400 和 `VALIDATION_FAILED` 约定。 |


## SC-20261223-04

| Skill | 实际读取文件 | 适用性 | 实际执行步骤 | 验证状态 |
|---|---|---|---|---|
| project-governance | AGENTS、本Skill、TEAM_TASK_BOARD、ISSUES、Git/PR 状态 | 适用：PR #24 复核合并 | 启动恢复状态；分类 GIT+TEST+DOC；用户指令授权重开与合并；冲突按追加式规则解决；结束同步任务板/ISSUES/CHANGELOG/TE/OP/SC/开发日志 | APPLIED |
| git-pr | 本Skill、AGENTS §15、PR #24 状态 | 适用：重开、换基线、合并 | `gh pr reopen 24`→`CONFLICTING`→`git merge-tree` 定位→新建 `fix/api-validation-400-merge` 解决 5 个日志冲突→复核 23/23→合并到 develop；未强推、未改他人提交内容、未改保护 | APPLIED |
| test-evidence | 本Skill、既有 TE | 适用：复核测试 | 在原作者提交上真实复跑默认 23/23 PASS 并归档；`-Pdb` 标 **NOT RUN** 并说明理由；处理同日 TE/OP/SC 重号 | APPLIED；TE-20261223-03 |
| contract-change | API_CONTRACT、ISSUES | 不适用：未修改契约 | 仅使实现符合既有 400 `VALIDATION_FAILED` 约定；未改 API/DB/ENUM/业务流程事实源与迁移 | NOT APPLICABLE |
| computer-use | 无 | 不适用 | 无 | NOT APPLICABLE |


## SC-20261223-05

| Skill | 实际读取文件 | 适用性 | 实际执行步骤 | 验证状态 |
|---|---|---|---|---|
| project-governance | AGENTS、本Skill、TEAM_TASK_BOARD、ISSUES、TEST_EVIDENCE、Git 状态 | 适用：任务状态收口 | 启动恢复 develop 基线；分类 DOC+REVIEW；逐条核对验收标准与证据；在最新基线跑全量回归后才改状态；未列入清单的 BK-03 保留原状态并说明 | APPLIED |
| git-pr | 本Skill、AGENTS §15 | 部分适用：PR #24 收口流程 | `gh pr reopen 24`→换基线解决冲突→新分支 PR #27→合并；未强推原作者分支、未改保护/历史；PR #24 由 GitHub 自动标记 MERGED | APPLIED |
| test-evidence | 本Skill、既有 TE | 适用：收口回归 | `mvnw.cmd -B -Pdb test` 251/251 PASS 归档到 `mvn-db-test-after-pr24.log`；逐类核对各任务测试；长稳态与浏览器端标 NOT RUN | APPLIED；TE-20261223-04 |
| contract-change | API_CONTRACT、ISSUES | 不适用：无契约文本变更 | 实现符合既有 400 `VALIDATION_FAILED`；四份事实源与迁移未改 | NOT APPLICABLE |
| computer-use | 无 | 不适用 | 无 | NOT APPLICABLE |

本记录不构成独立 Review；10 个任务的 DONE 为负责人自审结论，附可复核测试证据。


## SC-20261223-06

| Skill | 实际读取文件 | 适用性 | 实际执行步骤 | 验证状态 |
|---|---|---|---|---|
| project-governance | AGENTS、本Skill、TEAM_TASK_BOARD、ISSUES、DECISION_LOG、REQUIREMENTS | 适用：契约变更任务 | 启动检查分支/工作区；分类 DESIGN+FEAT+TEST+DOC；先计划后写；结束同步任务板/ISSUES/CHANGELOG/TE/OP/SC/决策日志 | APPLIED |
| contract-change | 本Skill、API_CONTRACT、DATABASE_CONTRACT、ENUMS、BUSINESS_FLOWS、CONTRACT_FREEZE、REQUIREMENTS、TEAM_TASK_BOARD、DECISION_LOG | 适用：新增 `OrderItemResponse.equipment` | 读取四份事实源与冻结记录；用 `git log`/`git show` 确认历史来源；写明原因/范围/兼容性/版本/审批状态/影响；**8 项消费者逐条勾选并写明无需修改理由**；F-03 因存在两组合理解释而登记 D-030 `PENDING` 并暂停实现 | APPLIED |
| git-pr | 本Skill、AGENTS §15 | 适用：feature 分支与 PR | 自 `develop@0f3c427` 派生 `feature/contract-f08-equipment-item`；只暂存明确文件；提交前 `git diff --check`；PR 目标 `develop` | APPLIED |
| test-evidence | 本Skill、既有 TE | 适用：契约变更验证 | 真实运行定向 22/22 与全量 254/254 并归档；**三轮真实失败与根因完整保留**，未把失败写成通过；前端/干净库/长稳态标 NOT RUN | APPLIED；TE-20261223-05 |
| computer-use | 无 | 不适用 | 无 | NOT APPLICABLE |

本记录不构成独立 Review；D-029 为负责人自审批准（依据用户本轮指令），D-030 保持 `PENDING` 未实现。

### SC-20261223-D031
project-governance 启动检查、基线和范围见 OP-20261223-D031。git-pr 按 develop 新分支、本地检查和提交，未合并。test-evidence 见 TE-20261223-06。contract-change 已执行，负责人批准 B；API_CONTRACT、BUSINESS_FLOWS、CONTRACT_FREEZE、TEAM_TASK_BOARD 同步，DATABASE_CONTRACT、DATABASE_DESIGN 无表/关系变动，ENUMS 无新增状态，REQUIREMENTS 原 FR-B/C/D/G 已有目标，无需改写。非独立审查。

## SC-20261224-01

| Skill | 实际读取文件 | 适用性 | 实际执行步骤 | 验证状态 |
|---|---|---|---|---|
| project-governance | AGENTS、本Skill、TEAM_TASK_BOARD、ISSUES、审计日志、验收手册、Git 状态 | 适用：人工验收任务 | 恢复真实分支/工作树与 Docker 状态；分类 TEST+DOC；先读手册再逐步验收；只改文档与证据；结束同步 TEST_EVIDENCE/OPERATION_LOG/SC/开发日志/任务板/CHANGELOG/ISSUES | APPLIED |
| test-evidence | 本Skill、`docs/testing/MANUAL_ACCEPTANCE_GUIDE.md` §7.1 | 适用：验收证据 | 记录环境/基线/命令/退出与真实 DOM+API 结果；保留 11 条 4xx console log-error、fixture 编码异常与失败启动过程；未运行项标 NOT RUN，装备分支标 NOT APPLICABLE | APPLIED；TE-20261224-01 |
| computer-use | 本Skill | 适用：浏览器人工验收 | 仅查询 Capabilities；因用户已有 Edge 在用，改用独立 Edge profile/CDP 9223 与独立 BrowserContext，未操作或激活用户窗口、未用系统输入；截图存证据目录 | APPLIED |
| git-pr | AGENTS §6/§15、本Skill | 部分适用：本地提交 | 仅在本轮 `feature/admin-lodging` 上做一次文档/证据提交并跑 `git diff --check`；未 push、未建/合 PR、未改分支保护/历史/全局配置 | APPLIED（只读/本地范围） |
| contract-change | MANUAL_ACCEPTANCE_GUIDE、相关页面与控制器只读 | 不适用：未改公共契约 | 未改 API/DB/ENUM/业务流程、Flyway 或产品代码；新登记 ISSUE 待裁定 | NOT APPLICABLE |

本记录不构成独立 Review；验收结论属负责人自审证据，Console 4xx 口径问题已如实留待负责人裁定。

## SC-20261224-02
project-governance、git-pr、test-evidence 见 OP-20261224-02、TE-20261224-02。contract-change 对手册修订不适用（无产品契约变更）。D-030 尚待批准。验收归属负责人，未作独立 Review。

## SC-20261224-03 | D-030
project-governance 及 git-pr 见 OP-20261224-03；test-evidence 见 TE-20261224-03。contract-change 依据负责人本轮批准，已同步 DATABASE_CONTRACT、API_CONTRACT、BUSINESS_FLOWS、DATABASE_DESIGN、CONTRACT_FREEZE、TEAM_TASK_BOARD 与实现、Springdoc、前端类型、测试；ENUMS 无新状态，REQUIREMENTS FR-G 既有统计范围未变。无独立审查。

## SC-20261224-04
project-governance、git-pr、test-evidence 见 OP/TE-20261224-04。仅确认验收，contract-change 不适用。无独立 Review。

## SC-20261224-05
project-governance、git-pr 见 OP-20261224-05，test-evidence 见 TE-20261224-05。contract-change 按 D-032 同步 API_CONTRACT、BUSINESS_FLOWS、CONTRACT_FREEZE、TEAM_TASK_BOARD、前端和测试。数据库契约与设计无表关系变更，ENUMS 无新状态，REQUIREMENTS 已覆盖混合订单，原 DTO 和 Springdoc 接口未改。无独立 Review。

## SC-20261224-06
project-governance、git-pr、test-evidence 见 OP/TE-20261224-06。验收记录不涉及契约变更，contract-change 随下一单元 D-033 执行。

## SC-20261225-HOME
project-governance、git-pr、test-evidence 见 OP/TE-20261225-HOME。ui-ux-pro-max 用于首页原型、触控焦点及断点检查，按已选 A 与 Alpine Clarity 实施。contract-change 不适用，复用现有路由、DTO 和接口，未改公共契约。未独立 Review。

## SC-20261225-STAY
project-governance、git-pr、test-evidence 见 OP/TE-20261225-STAY。ui-ux-pro-max 用于搜索入口、状态和响应式验证。contract-change 不适用，未改公共契约。无独立 Review。

## SC-20261225-WINTER
project-governance、git-pr、test-evidence 见 OP/TE-20261225-WINTER。ui-ux-pro-max 用于表单标签、导航、首屏与响应式检查。contract-change 不适用，既有接口、枚举、计费和库存语义不变。无独立 Review。

## SC-20261225-CHECKOUT
project-governance、git-pr、test-evidence 见 OP/TE-20261225-CHECKOUT。ui-ux-pro-max 用于表单、视觉层级和响应式验证。contract-change 不适用，沿用现有 API、状态和计价，无独立审查。

## SC-20261225-ACCOUNT
project-governance、git-pr、test-evidence 见 OP/TE-20261225-ACCOUNT。ui-ux-pro-max 用于表单、订单布局及响应式检查。contract-change 不适用，未修改公共契约。无独立审查。

## SC-20261225-OPS
project-governance、git-pr、test-evidence 见 OP/TE-20261225-OPS。ui-ux-pro-max 用于数据布局、响应式与键盘检查。contract-change 不适用，前端类型映射已冻结的 VerificationRequest/Response，未改变契约。无独立审查。

## SC-20261225-SITE
project-governance、git-pr、test-evidence 见 OP/TE-20261225-SITE。ui-ux-pro-max 用于全站适配、键盘焦点与视觉抽查。contract-change 不适用，未改变字段、接口、权限或数据库。无独立审查。

## SC-20261225-DB11
project-governance、git-pr、test-evidence 见 OP/TE-20261225-DB11。contract-change 不适用，执行已有 V11，不改契约或迁移。未做 UI 设计修改。无独立 Review。

## SC-20261225-LIVE
project-governance、git-pr、test-evidence 见 OP/TE-20261225-LIVE。ui-ux-pro-max 用于响应式复核。contract-change 不适用，未改契约。无独立审查。

## SC-20261225-D034
project-governance、git-pr、test-evidence 见 OP/TE-20261225-D034。contract-change 评估见 D-034，现有契约足够。ui-ux-pro-max 用于 React 日期交互、焦点和响应式视觉复核。无独立审查。

## SC-20261225-D035A
project-governance、git-pr 见 OP-20261225-D035A；contract-change 对照 2882736、70b581d 和候选稿八项消费者，按第 6 条待确认后实施。test-evidence 见 TE-20261225-D035A。已查 UI/UX Pro Max 无障碍清单，本轮未改界面。未进行独立审查。

## SC-20261225-D035B
project-governance、git-pr 见 OP-20261225-D035B。contract-change 按 D-035 批准 A 同步八项消费者，保留 v1.0-rc。UI/UX Pro Max 使用 Alpine Clarity 现有规范，运行 design-system 与 React 数据获取检索并检查四档布局、焦点及异常状态。test-evidence 见 TE-20261225-D035B。无独立 Review。

## SC-20261226-D036A
project-governance 与 git-pr 见 OP-20261226-D036A。contract-change 第 6 条要求选择未决时暂停受影响实现，候选方案与八项消费者见 D-036 设计稿。test-evidence 见 TE-20261226-D036A。ui-ux-pro-max 本单元无需执行，界面和交互未改。无独立审查。

## SC-20261226-D036B
project-governance 与 git-pr 见 OP-20261226-D036B。contract-change 依据 d71ff77 后确认同步八项消费者，v1.0-rc 不升级。UI/UX Pro Max 沿用 Alpine Clarity，设计检索与 React 检索（后者无结果），核对桌面和手机布局。test-evidence 见 TE-20261226-D036B。无独立审查。

## SC-20261226-AB
project-governance、git-pr 见 OP-20261226-AB。contract-change 核对既有日期价、套餐及多日报价契约，无新增字段或迁移，D-037 依第 6 条等待范围确认。UI/UX Pro Max 按 Alpine Clarity、React 键盘焦点检索和实机浏览器截图核对。test-evidence 见 TE-20261226-AB。无独立审查。

## SC-20261226-D037
project-governance、git-pr 见 OP-20261226-D037，test-evidence 见 TE-20261226-D037。UI/UX Pro Max 对照 Alpine Clarity 和 React 表单检索，验证窄屏。contract-change 根据 393e97d 后确认实施。八项核对：API_CONTRACT、BUSINESS_FLOWS、CONTRACT_FREEZE、REQUIREMENTS、TEAM_TASK_BOARD 已同步。DATABASE_CONTRACT 与 DATABASE_DESIGN 复用既有列、主外键和关系，无需修改。ENUMS 复用 DISCOUNT_RATE、PRICE_CHANGED 和既有错误码，无需修改。无独立 Review。

## SC-20261226-D037-E2E
project-governance、git-pr 见 OP-20261226-D037-E2E。test-evidence 见同编号 TE，UI/UX Pro Max 依现有 Alpine 规范核对移动结算与改价确认。contract-change 不适用，未改变接口、数据库、枚举或流程。无独立审查。

## SC-20261226-A38-FIX
project-governance 与 git-pr 见 OP-20261226-A38-FIX，test-evidence 见同编号 TE。contract-change 复查 48a5aba、4f69cce 的取消条件及核销流程。八项核对：DATABASE_CONTRACT、API_CONTRACT、BUSINESS_FLOWS、REQUIREMENTS、TEAM_TASK_BOARD 补充互斥和验收；ENUMS 无新值或状态转换，DATABASE_DESIGN 无实体或关系变化，CONTRACT_FREEZE 维持 v1.0-rc，三者无需修改。第 6 条涉及 A38-02，状态聚合待负责人选择。无 UI 改动，ui-ux-pro-max 不适用。未作独立 Review。

## SC-20261226-A3802 | 2026-12-26 | 负责人授权 Codex
project-governance 核查恢复状态、任务板、开发日志及分支。contract-change 按负责人答复记录 A38-02，更新 API_CONTRACT、DATABASE_CONTRACT、ENUMS、BUSINESS_FLOWS、REQUIREMENTS、TEAM_TASK_BOARD。关系不变，DATABASE_DESIGN 无需调整，CONTRACT_FREEZE 维持 v1.0-rc。无新 DTO 或迁移。git-pr 限同名任务分支，test-evidence 见 TE-20261226-A3802。ui-ux-pro-max 的 React 键盘状态检索无匹配，依现有规范复核顾客页面，前端未改。无独立审查。

## SC-20261226-D033UI | 2026-12-26
project-governance 检查工作树、任务板、日志和协作。git-pr 限同名分支。contract-change 采用已批准 D-033 与 A38-02，更新 API_CONTRACT、BUSINESS_FLOWS、CONTRACT_FREEZE、REQUIREMENTS、TEAM_TASK_BOARD。无新表、关系或枚举，DATABASE_CONTRACT、DATABASE_DESIGN、ENUMS 无需变化。保留 v1.0-rc。ui-ux-pro-max 检索运营台设计，沿用 React、Ant Design 和既有运营导航。test-evidence 见 TE-20261226-D033UI。无独立审查。

## SC-20261227-D038 | 2026-12-27
project-governance 复核分支、任务板、开发日志、协作。contract-change 依据负责人确认方案 B，更新 API_CONTRACT、DATABASE_CONTRACT、ENUMS、BUSINESS_FLOWS、CONTRACT_FREEZE、REQUIREMENTS、TEAM_TASK_BOARD。DATABASE_DESIGN 无需修改，表关系未变，保留 v1.0-rc。ui-ux-pro-max 检索酒店运营场景，按既有 React 管理界面及前一轮酒店操作调研实施，不采用营销页布局。git-pr 只同步同名任务分支。test-evidence 见 TE-20261227-D038。无独立审查。

## SC-20261227-A39P1 | 2026-12-27
project-governance 核对工作树、协作、任务板及开发日志。contract-change 依据负责人同意 P1 修复更新 API_CONTRACT、DATABASE_CONTRACT、BUSINESS_FLOWS、CONTRACT_FREEZE、REQUIREMENTS 和 TEAM_TASK_BOARD。ENUMS 不变，D-002 已规定未归还持续占用，DATABASE_DESIGN 无关系变动。v1.0-rc、OpenAPI 参数、DTO、错误码及迁移不变。ui-ux-pro-max 检索装备运营场景，沿用 React 管理台与 Ant Design 弹窗，复查窄屏与键盘。test-evidence 见 TE-20261227-A39P1。git-pr 只操作同名任务分支。无独立审查。

## SC-20261227-COURSE
project-governance 检查工作树、任务板、协作与日志。git-pr 仅同步当前任务分支，test-evidence 见 TE-20261227-COURSE。documents 与 pdf 用于本地排版导出和分页验证。contract-change 不适用，未修改公共契约。ui-ux-pro-max 不适用，仅采集现有页面作为报告证据。

## SC-20261227-R40
project-governance、git-pr、test-evidence 用于分支检查、启动验证与发布。contract-change 不适用，本轮仅改启动工具及文档。ui-ux-pro-max 不适用，无页面改动。未代替协作者审阅。

## SC-20270101-TRIP

按 project-governance、git-pr 和 test-evidence 检查独立工作树、改动与测试输出。沿用装备目录、租期和订单契约，contract-change 不适用。未加载额外 UI 技能，页面复用现有组件。

## SC-20261230-ROOM
按 project-governance、git-pr 和 test-evidence 检查分支、任务板、既有测试及实际日志。记录失败和复测，候选修复另列。未改公共契约或页面，contract-change 和 UI 技能不适用。

## SC-20270101-ROOM-LOCK

按 project-governance、git-pr 和 test-evidence 核对 test/room-race、工作区差异、联合回归日志和 Surefire 复测报告。只调整事务内锁模式，未改公共契约或页面，contract-change 和 UI 技能不适用。

## SC-20270102-3739
使用 project-governance、git-pr、test-evidence 核查基线、差异、验收和分支。ui-ux-pro-max 检查表单与结算，documents、pdf 核对报告。无公共契约和迁移变更，contract-change 不适用。

## SC-20270102-IN39
沿用 project-governance、git-pr、test-evidence。仅处理文档冲突和集成，未再改 UI 或公共契约，无需 contract-change。

## SC-20270102-CONTACT
project-governance、git-pr、test-evidence 见 TE-20270102-CONTACT。contract-change 核对结果：订单输入格式收紧，字段、响应与错误码不变，API 文档及任务板已同步，待负责人复核。设计图对齐 V3、V4 可空外键。数据库契约、枚举、业务流程、需求和冻结状态无变化，不改历史决议。
