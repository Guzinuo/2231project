# NexusMind 成员 B 交接清单

## 现在可验收

在含 `pom.xml` 的目录执行 `mvn test`，再执行 `mvn spring-boot:run`，访问 http://127.0.0.1:8080/papers。点击「下载演示 PDF」后上传该文件，搜索 `GRAPH THEORY`，点击结果打开阅读页。完整验收步骤和端口排查见 README。

| 验收项 | 已验证 |
| --- | --- |
| PDF 上传与落盘 | 演示 PDF 上传后写入本地存储，H2 的 Paper 可定位原文件 |
| 全文提取与检索 | PDFBox 同步提取，搜索大小写变化和字面量 `25%` 能命中 |
| 浏览器阅读 | Chrome 可从文献列表进入阅读页，文件接口支持 HTTP Range |
| 错误处理及持久化 | 伪装 PDF 有页面提示，无效和超限文件不入库，重启后可检索并读取已上传文件 |

## 合并前由 A 确认

- [ ] 发主仓库和目标分支，确认 `Paper`、`PaperRepository`、`MainLayout` 所在位置，以及 Java、Spring Boot 和 Vaadin 版本。
- [ ] 确认 `Paper` 的 ID 类型、标题、文件标识、提取全文和上传时间如何映射。当前独立版文件标识包含 `.pdf` 后缀，存于 `nexusmind.pdf.storage` 指定目录。团队若采用纯 UUID，需要在读取和写入时统一约定，并验证旧数据仍可读取。
- [ ] 确认 H2 配置、种子 Paper 是否自带原始 PDF 或全文，以及缺失时的预期页面提示。
- [ ] 确认文献库、阅读页和二进制接口路由，确定 `MainLayout` 注册方式，并核对 Vaadin 上传与主项目的 multipart 配置。

## 发给 A、C 和 D 的调用说明

| 接收人 | 独立版提供的接口 |
| --- | --- |
| A | `PaperRepository.count()` 提供文献总数。`PdfService.listPapers()` 返回按上传时间倒序排列的 ID、标题和时间，可用于 Dashboard 最近文献。 |
| D | 同一列表可作 Paper 节点输入。点击节点跳转 `/papers/read/{id}`。确需提取文本时，调用 `PdfService.findPaper(id)`，再读取 `getExtractedText()`。 |
| C | 如果 MVP 确认需要笔记跳原文，可使用 `Paper.id` 和 `/papers/read/{id}`，由 A、C 先确认关联字段。 |

以上包名、模型和路由以独立版为准。待 A 确认后，将 PDF 模块接入现有应用，保留团队的应用入口和公共实体，再用统一种子数据验收 Dashboard、图谱和阅读跳转。
