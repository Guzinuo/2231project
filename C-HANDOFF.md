# NexusMind — Member C 交接清单与开发说明

**模块：Markdown Notes & Bidirectional Linking**  
**交付人：Yuhan Liu（Member C）**  
**交付版本：V5（Recycle Bin）**  
**开发分支：`feature/notes`**  
**技术基线：Java 21 / Spring Boot 3.4.4 / Vaadin 24.6.10 / Spring Data JPA / H2 / Maven**

> 本说明对应 V5 源码与 Eclipse 中实际完成的 JUnit 结果。V6 Wiki Link 自动补全未安装、未纳入交付；自动保存、AI 推荐也不是本版本功能。团队合并后的全量运行仍待验证。

## 1. 现在可验收

在 A 的主项目基础上安装 C 的代码，保留团队 `pom.xml`、公共实体和服务。在含 `pom.xml` 的目录中执行 `mvn test`，再执行 `mvn spring-boot:run`，访问 `http://localhost:8080/notes`。也可在 Eclipse 中运行 `com.nexusmind.NexusMindApplication`。

| 验收项 | V5 行为 | 验证状态 |
| --- | --- | --- |
| 笔记 CRUD | 新建、编辑、保存、删除 | 本地页面已操作 |
| Markdown Preview | 标题、粗体、斜体、无序列表、代码块等基础格式 | 页面截图确认基础格式；辅助类测试通过 |
| Wiki Links / Backlinks | `[[Title]]` 解析、关联、反向查找；侧栏跳转 | 本地已验证链接与反向链接显示；恢复双向关系有集成测试 |
| 文献关联 | `Associated paper (optional)` 绑定已有 Paper | 页面截图确认选择；恢复文献关联有集成测试 |
| Missing Notes | 全工作区缺失标题、去重计数、显示原名称 | 页面截图确认计数；辅助类测试通过 |
| Live Search | 输入即筛选、结果数量、清除搜索、空结果提示 | 用户确认本地 V5 验收完成 |
| Recently Deleted | 删除、恢复正文及标题、同名保护、剩余天数 | 用户确认本地 V5 验收完成；服务测试通过 |
| 数据持久化与清理 | H2 回收站记录、30 天到期限制、定时清理 | 用户确认本地 V5 验收完成；时间规则与数据库清理测试通过 |
| 合并 B/D 后整体联调 | 统一包、路由、文献及知识图谱 | 待团队完成 |

### 最短演示路径

- 新建 `Target Demo`，正文写 `# Target Demo` 和一段文字，保存。
- 新建 `Source Demo`，正文写 `Related: [[Target Demo]]`，保存。
- 点击 Source 的 Wiki links 中 `Target Demo`，查看 Target 的 Backlinks。
- 在 Search notes 中逐字输入 `Tar`，不按 Enter，观察列表更新；清空后恢复完整列表。
- 删除 `Target Demo`，查看 Link checks 的缺失计数及 Recently deleted 的原标题、剩余天数与 Restore。
- 点击 Restore，检查原正文及标题恢复，并确认 Source 的有效引用重新关联；复测文献关联（如原笔记有绑定）。
- 若要测试重启持久化，删除测试笔记后停止并重新启动应用，再检查回收站并恢复。
- 30 天边界由 JUnit 测试验证，不需要修改操作系统日期。

## 2. 文件清单（10 个 Java 文件）

| 文件（相对于项目根目录） | 操作 | 职责 |
| --- | --- | --- |
| `src/main/java/com/nexusmind/view/NotesView.java` | 修改 | Notes 页面、CRUD、Markdown 预览、实时检索、双向链接、缺失诊断、回收站及恢复交互 |
| `src/main/java/com/nexusmind/notes/NotesMarkdownSupport.java` | 新增 | Markdown 子集渲染、Wiki Link 提取、工作区缺失标题统计 |
| `src/main/java/com/nexusmind/notes/DeletedNote.java` | 新增 | 独立 JPA 回收站快照实体 |
| `src/main/java/com/nexusmind/notes/DeletedNoteRepository.java` | 新增 | 按有效期查询、加锁恢复读取、过期批量删除 |
| `src/main/java/com/nexusmind/notes/NotesRecycleBinService.java` | 新增 | 事务式删除与恢复、关联重建、定期清理 |
| `src/main/java/com/nexusmind/notes/RecycleBinPolicy.java` | 新增 | 30 天保留策略和剩余天数计算 |
| `src/main/java/com/nexusmind/notes/NotesRecycleBinConfiguration.java` | 新增 | `@EnableScheduling` 启用定时任务 |
| `src/test/java/com/nexusmind/notes/NotesMarkdownSupportTest.java` | 新增 | Markdown 与缺失标题逻辑测试（11 项） |
| `src/test/java/com/nexusmind/notes/NotesRecycleBinServiceTest.java` | 新增 | H2/JPA 服务集成测试（4 项） |
| `src/test/java/com/nexusmind/notes/RecycleBinPolicyTest.java` | 新增 | 时间策略测试（5 项） |

此外，项目根目录新增本交接文档 `C-HANDOFF.md`。没有为 C 增加新的 Maven 依赖，也没有修改 A 的公共 Note、Paper、NoteLink 实体、原 Repository、Service 或 MainLayout。开发机曾为 H2 `AUTO_SERVER` 主机名问题修改 `application.properties`，这是本地运行设置，不属于 C 的交付代码，不能随本提交上传。不要提交 H2 文件、target、IDE 临时配置或旧版 ZIP。

## 3. 开发过程、设计动机及实现方式

### V1 — 基础笔记模块与 Markdown Preview

**问题与动机**

- 学术阅读中的原文、摘录和思考需要集中保存，单独阅读 PDF 不足以形成可检索的知识体系。
- 使用 Markdown 可保留轻量的文本编辑方式，同时给用户清晰的层级结构和阅读反馈。
- 直接复用 A 的公共模型与服务，可以避免重复定义实体、数据库和应用入口，降低集成成本。

**实现方式**

- `NotesView` 使用 Vaadin `@Route(value = "notes", layout = MainLayout.class)`，通过构造函数注入服务。
- 页面包含搜索框、笔记列表、Title、Markdown content、可选 Paper、操作按钮、Preview 和连接检查侧栏。
- 新建和更新使用 `NoteService.addNote(...)`、`updateNote(...)`；标题为空时提供提示，不保存。
- `NotesMarkdownSupport.render(...)` 使用 Java 正则及字符串处理渲染基础 Markdown，先转义 HTML 特殊字符，再生成受支持的标签；避免直接把用户输入作为 HTML 注入。不是完整 CommonMark 实现。
- 支持 1–6 级标题、无序列表、段落、粗体、斜体、行内代码、围栏代码块和 Wiki Link 文本标签。
- Paper 下拉选项来自 `PaperService.getAllPapers()`。创建时传入 Paper ID；更新已有笔记的 Paper 时，通过 `NoteRepository` 单独保存该关联，因为原 `updateNote` 只处理标题与正文。

**交互设计**：用户可以在同一页面编辑与预览，降低页面切换成本；通知反馈保存成功或失败，符合 Visibility of System Status。当前为手动 Save 与 Refresh preview，不是自动保存。

### V1 — Wiki Links 与 Backlinks

**问题与动机**

- 学习笔记之间存在概念联系，例如梯度下降与机器学习；单纯的文件列表不能呈现这些关联。
- 用户希望从 A 笔记导航到 B，也能从 B 查看哪些笔记引用了它，无需人工维护两份链接。

**实现方式**

- 使用正则 `\\[\\[([^\\]]+)\\]\\]` 提取 `[[Title]]` 中的标题，保留出现顺序及重复项供诊断。
- 保存时对标题进行 trim 及 `Locale.ROOT` 大小写归一化，在现有 Note 中查找目标。排除当前笔记的 ID，并使用 `linkExists` 避免重复写入相同方向的边。
- 通过 `NoteLinkService.createLink(sourceId, targetId)` 持久化有向边。`A -> B` 表示 A 引用 B；Backlinks 是对相同边的反向查询，并非自动写入 `B -> A`。
- Wiki links 按正文提取的标题提供目标按钮；Backlinks 读取 `getAllLinks()` 后按 target ID 筛选并显示 source。这样规避基线 `getIncomingLinks` 可能按 source 查找的问题，未修改 A 的共享服务。
- 自引用不建边；重复标题显示歧义警告，普通保存仍使用首个匹配；重复引用可提示但不重复建边。
- 对已保存但正文不再引用的旧边，显示 `stale link` 诊断。V5 不自动删除这类边，以免误删共享图谱中其他来源创建的关联。

**交互设计**：侧栏提供明确的上下文导航和关联反馈。预览中的 Wiki Link 当前是 `<span>` 文本标签，不是可点击超链接；跳转在侧栏完成。

### V2–V3 — Missing Notes：删除后自动检测缺失

**问题与动机**

- 原版本需要手动输入不存在的标题才能明显看到缺失提示；实际工作中更常见的情况是删除了已存在的笔记。
- 删除后清空编辑器可能使原先依赖选中笔记的诊断面板变空，用户不知道发生了什么。
- 用户要求显示缺失数量和原有标题，而不是仅显示模糊的错误信息。

**实现方式**

- 删除目标时保留其他笔记正文中的 `[[Title]]`，但通过 A 的 NoteService 清除指向已删除实体的数据库边。
- `missingWikiLinkTitles(...)` 比较正文引用与当前可用标题集合；`workspaceMissingNoteTitles(...)` 汇总全工作区未解析引用及删除标题。
- 通过归一化后的标题键去重，保留首次出现的名称；同名活动笔记存在时不计为缺失。
- 将 Missing notes 面板从当前编辑器状态中独立出来；清空编辑器后仍显示全局统计。
- 删除后若存在受影响的引用笔记，自动打开按标题和 ID 排序后的首篇受影响笔记；没有引用时仍能看到回收站记录（V5）。
- 右侧面板设最小宽度，避免标题及数字被中间编辑区域过度挤压。
- V3 的会话级删除记录已在 V5 被 H2 持久化快照取代。无需保留 V3 的旧代码。

**交互设计**：及时显示系统状态，区分真正缺失的知识和可恢复的已删笔记，降低用户检查多篇笔记的负担。

### V4 — Live Search & Result Feedback

**问题与动机**

- 原搜索输入后列表未立即刷新，需要额外操作，打断检索流程。
- 用户不一定记得完整的笔记标题，检索时需要部分匹配与即时反馈。

**实现方式**

- 在 `searchField` 设置 `ValueChangeMode.EAGER`，监听每次输入值变化，并调用 `refreshNoteList()`。
- 复用 `NoteService.searchNotes(keyword)`，由原服务执行标题包含匹配（忽略大小写），不增加新搜索数据库或修改 B 的 PDF 全文搜索。
- 在页面显示 `n matching note(s)` 或 `n note(s)`；无匹配显示 `No notes found.`；清空后恢复完整列表。
- 使用不区分大小写的标题排序；刷新列表不主动清空当前编辑正文。

**交互设计**：Immediate Feedback、Efficiency of Use、Recognition rather than Recall。每次输入可能进行一次数据库查询，小型课程项目适用；大型数据可考虑 LAZY 防抖、分页或索引，当前未实施。

### V5 — Recently Deleted / Recycle Bin 与 30 天自动清理

**问题与动机**

- 原删除操作不可逆，仅记录标题不足以恢复笔记；误删会造成研究记录和知识关联丢失。
- V3/V4 的会话级删除记录在重启后会丢失。
- 参考手机相册的最近删除功能，给用户明确的纠错窗口，同时避免无限积累被删除的数据。

**实现方式**

- 独立 JPA 实体 `DeletedNote` 保存原标题、Markdown 正文、可选 Paper ID、删除时间及到期时间。它不依赖已删除 Note 的外键。
- `moveToTrash(Long noteId)` 在同一事务中先保存数据库快照，再调用 A 的 `NoteService.deleteNote` 删除活动笔记及关联边。删除不重写其他笔记正文。
- `recoverableNotes()` 仅返回到期时间严格大于当前 `Instant.now()` 的快照，并按删除时间倒序排列。
- `restore(Long snapshotId)` 事务中通过悲观写锁读取记录，重新检查过期状态和同名活动笔记；若有冲突则拒绝，不覆盖数据。
- 通过 A 的 `addNote` 恢复原标题和原正文，Paper ID 仍存在时恢复文献关联，否则将关联置空。恢复后的 Note 生成新 ID。
- 遍历当前活动笔记的显式 Wiki Link，只重建涉及恢复笔记、且目标唯一的入边及出边；不恢复无正文依据的历史边。恢复成功后删除回收站快照。
- Link checks 下展示 `Recently deleted (n)`、标题、剩余天数、到期的本地时间、Restore 按钮。未解析但无快照的链接提示 `Unresolved reference — no recoverable copy.`；同名冲突禁用 Restore，并提示重命名现有笔记。
- 使用 `Duration.ofDays(30)` 和 `Instant` 计算真实的 30 × 24 小时期限，不依赖时区或夏令时变化。`now >= expiresAt` 时立即禁止恢复；剩余天数向上取整。
- `@EnableScheduling` 配合 `@Scheduled(initialDelay = 0, fixedDelay = 3_600_000)` 在应用启动时及每次任务完成后一小时执行清理，JPQL 删除 `expiresAt <= now` 的快照。服务器关闭期间不运行定时任务，下次启动补清理。
- 用户可点击 Refresh link checks 更新剩余天数和列表。当前界面不做每秒倒计时；后台在恢复时会再次检查到期状态。

**交互设计**

- Error Recovery：降低误删的不可逆风险。
- User Control and Freedom：用户主动选择恢复，不自动复活已删除笔记。
- Visibility of System Status：展示剩余保留期限、原名称和恢复状态。
- Error Prevention：同名冲突时阻止覆盖。
- Data Lifecycle Management：过期快照自动清理，减少无效数据积累。
- Knowledge Integrity：恢复有效的知识边和仍存在的文献关联。

## 4. 数据库设计与团队接口

### 新增表 `member_c_deleted_notes`

| Java 字段 | 类型 / 存储 | 含义 |
| --- | --- | --- |
| `id` | Long / identity 主键 | 快照 ID，不是原 Note ID |
| `title` | String / 非空，长度 200 | 原标题 |
| `content` | String / LOB | 原 Markdown 正文 |
| `paperId` | Long，可空 | 原关联 Paper ID，无数据库外键约束 |
| `deletedAt` | Instant / `deleted_at` | 真实删除时刻 |
| `expiresAt` | Instant / `expires_at` | 删除时刻加 30 天，带 `idx_member_c_expiry` 索引 |

不存储完整原 Note ID、创建时间或原边集合；恢复时新建活动 Note 并重建有效 Wiki Link。保留现有 H2 数据库文件；A 的 `ddl-auto=update` 基线可自动建立新增表。若团队改用迁移脚本或禁用自动建表，需要 A 纳入数据库迁移方案。禁止为安装 C 随意删除生产/开发数据文件。

### 与 A 的接口（保留原公共模型）

| 依赖 | 使用方式 |
| --- | --- |
| `NoteService` | `getAllNotes()`, `getNoteById(id)`, `searchNotes(keyword)`, `addNote(title, content, paperId)`, `updateNote(id, title, content)`, `deleteNote(id)` |
| `NoteLinkService` | `getAllLinks()`, `linkExists(sourceId, targetId)`, `createLink(sourceId, targetId)` |
| `PaperService` | `getAllPapers()` |
| `NoteRepository` | `findById`, `findAll`, `save`（更新 Paper 关联、恢复时访问活动笔记） |
| `PaperRepository` | `existsById`（恢复时确认原文献仍存在） |
| 公共实体 | `com.nexusmind.entity.Note`, `Paper`, `NoteLink`；ID 类型 `Long` |
| `MainLayout` | Notes 路由的共享布局；保持已有导航及应用入口 |

### 与 B 的对接（PDF Library / Reader）

- B 的独立交付分支为 `member-b-delivery`，截图显示其 Java 包为 `edu.nexusmind`，而 A/C 使用 `com.nexusmind`。
- B 独立版自带 `Paper`、`PaperRepository`、`NexusMindApplication`、`pom.xml`、`application.properties`。这些不是 C 的新增文件。
- 合并前请 A/B 统一包名、Paper ID 类型和字段映射、文献存储标识及路由，保留统一的应用入口和数据库配置。不能简单把两套实体与配置同时引入。
- C 只需要共享 `Paper` 的 ID、标题、发表年份及文献列表；不依赖 PDFBox、上传接口或全文提取实现。
- C 的 Paper 关联应在 B 合并后复测：上传一篇真实 PDF，在 Notes 选择该 Paper，保存并重新打开；删除并恢复该笔记，确认 Paper 仍存在时关联正确。
- B 的交接截图确认了其独立版已验收 PDF 上传、全文检索、浏览器阅读及重启可读；这是 B 的独立验收，不等于 C/B 已联调。

### 与 D 的对接（Knowledge Graph）

- 知识图谱节点应从活动 `Note` 读取，边从共享 `NoteLink` 读取；`sourceNote -> targetNote` 为引用方向。不要将 Backlinks 视为另一条物理边。
- `DeletedNote` 是回收站快照，不属于活动图谱节点；不能将其 ID 当作 Note ID。
- 删除活动笔记后，图谱应不再显示该节点和指向它的已删除边；恢复后需要重新加载活动图及边，不能继续使用原 Note ID。
- C 不写入 D 的 GraphView 或图谱布局代码。D 需确认缓存刷新策略，以及如何处理 C 标记为 stale 的既存边。
- 建议 A 修正共享 `getIncomingLinks` 的方向查询问题；C 目前通过筛选 `getAllLinks()` 规避。

## 5. 实际测试记录

2026-12-12/13 本地 Eclipse JUnit 5 截图确认如下（以用户实际截图为依据，不把独立 smoke test 计入本表）。

| 测试类 | Runs | Errors | Failures | 结果 |
| --- | ---: | ---: | ---: | --- |
| `NotesMarkdownSupportTest` | 11/11 | 0 | 0 | PASS |
| `NotesRecycleBinServiceTest` | 4/4 | 0 | 0 | PASS |
| `RecycleBinPolicyTest` | 5/5 | 0 | 0 | PASS |
| **合计** | **20/20** | **0** | **0** | **100%（已运行测试）** |

### 测试范围

- Markdown 辅助类：链接顺序及重复项、Markdown 渲染、原始 HTML 转义、空值安全、删除导致缺失、大小写及去重、重新创建同名目标、跨工作区统计、无人引用的删除记录、删除与缺失的合并去重。
- 回收站服务：使用 `@DataJpaTest` 的 H2 测试数据库；验证删除后原实体及边消失、正文不变，恢复新 ID、标题、正文、Paper 和双向关联；过期拒绝恢复；清理仅移除过期快照；同名冲突不覆盖活动笔记。
- 时间策略：恰好 30 天、到期前 1 纳秒、到期时、到期后、剩余天数向上取整。

### 如何复跑

Eclipse：展开 `src/test/java/com/nexusmind/notes`，分别右键三个测试类 → Run As → JUnit Test。期待绿色条、20 项累计通过。若运行整个项目 `mvn test`，可能还包含其他成员的测试，团队总数不一定是 20。

服务测试使用内存 H2 及 `create-drop`，不应接入正式笔记数据库。真实 UI 重启与定时调度仍需在团队整合后的环境回归验证；手动调用 purge 的测试不等于验证每小时调度已在最终部署中运行。

## 6. 已知限制与未来可改进方向

- Markdown 是基础子集，不包含完整 CommonMark、表格、嵌套列表、图像渲染等全部语法；预览的 Wiki Link 不是可点击超链接。
- 标题是 Wiki Link 的文本标识，重命名不会批量改写其他笔记正文；普通保存对重复标题取首个匹配，恢复采用更严格的唯一目标规则。
- 移除正文中的引用不自动删除已存在的边，图谱可能仍看到 stale 边；团队应统一边的来源及清理规则。
- 缺失统计是工作区级的不同标题数，不是回收站记录数；同名活动笔记可能清除缺失计数，但旧快照仍在回收站，过期后无正文引用的缺失名称也会消失。
- 以前 V3/V4 已删除但没有快照的笔记不能追溯恢复。无快照的缺失链接、过期记录不可恢复。
- 回收站只保存已持久化内容，未保存的编辑内容不会成为快照；恢复不保留原 ID、原创建时间和不具备正文依据的手动边。
- 恢复同名检测和快照行锁可保护常规流程，但没有全局标题唯一数据库约束；多用户并发创建同名笔记仍需进一步约束与测试。
- 自动清理是数据库逻辑删除，不承诺磁盘或备份上的安全擦除。
- 实时搜索和全工作区诊断适合课程项目规模；大型数据应考虑分页、查询索引、防抖和批量读取。当前没有自动保存、Wiki Link 自动补全或 AI 推荐算法。

## 7. 合并前由 A/B/D 确认（Checklist）

- [ ] A：确认目标分支及 Java 21 / Spring Boot / Vaadin 基线，保留单一应用入口和 MainLayout。
- [ ] A：确认 `com.nexusmind.notes` 在实体及 Repository 扫描范围内，H2 新增表可正常建立，已有数据不被清空；确认定时任务配置生效。
- [ ] A：确认共享 NoteService、NoteLinkService、PaperService 方法签名不变；若有改动，在整合分支同步适配并重跑测试。
- [ ] A/B：统一独立 PDF 模块的包名、Paper 数据模型、ID、文件存储及路由，复测 Notes 的 Paper 选择和恢复。
- [ ] A/D：确认图谱使用活动 Note/NoteLink，复测删除、恢复新 ID、双向关系及 stale 边的处理。
- [ ] 团队：运行整个项目 `mvn test`；启动应用，回归 Dashboard、PDF Library、Reader、Notes、Graph。
- [ ] 团队：备份开发数据，确认 `.gitignore` 排除本地 H2 文件、构建产物、上传 PDF 和临时 IDE 文件。
- [ ] A：审核 PR 后合并，不直接覆盖其他成员独立分支或共享配置。

## 8. C 的 Git 交付方式

在个人 `feature/notes` 分支，将本文件放在项目根目录，只暂存 C 自己的代码与交接说明：

```bash
git add src/main/java/com/nexusmind/view/NotesView.java
git add src/main/java/com/nexusmind/notes/
git add src/test/java/com/nexusmind/notes/
git add C-HANDOFF.md
git diff --cached --stat
git status --short
```

确认只有上述 10 个 Java 文件和本交接文件被暂存，`application.properties` 仍为未暂存的本机配置修改。不要使用 `git add .`。

审核通过后执行：

```bash
git commit -m "feat: implement notes, wiki links, live search and recycle bin"
git push origin feature/notes
```

然后在 GitHub 创建由 `feature/notes` 到 `main` 的 Pull Request（如 A 指定其他整合目标则以团队约定为准）。当前 C 的测试已通过，但尚未完成 B/D 合并联调，不应把独立测试结果描述为全团队验收通过。
