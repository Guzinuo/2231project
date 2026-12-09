# NexusMind 成员 B · PDF 文献模块

请先在解压目录验收独立版。只有在拿到小组主仓库、目标分支和已确认的公共接口后，才按文末步骤接入主项目。验收结果请记录命令、通过项和遇到的错误。

## 启动

独立演示版使用 Java 21、Spring Boot 3.5、Vaadin 24.10、H2 和 PDFBox 3。请准备 JDK 21 或以上、Maven 3.9，以及初次下载依赖所需的网络。Vaadin 开发模式首次启动会准备前端运行依赖。

1. 从 Git 获取时进入仓库根目录。使用 ZIP 时，解压并进入 `NexusMind-Member-B/`。确认当前目录下有 `pom.xml`。ZIP 附带演示 PDF，Git 仓库可在应用启动后通过页面下载。
2. 执行 `java -version` 和 `mvn -v`，确认 Maven 使用 JDK 21 或以上。执行 `mvn test`，预期测试结果为 **2 项通过、0 失败、0 错误**。如果失败，先根据终端输出或 `target/surefire-reports/` 排查，再继续。
3. 测试通过后执行 `mvn spring-boot:run`，让该命令在终端持续运行。

打开 http://127.0.0.1:8080/papers。建议用启用了内置 PDF 查看器的 Edge 或 Chrome。

等终端出现 `Started NexusMindApplication` 后再访问，演示期间保持终端运行。该地址指向当前电脑，组员需各自在自己的电脑启动。若 8080 已被占用，可在 PowerShell 执行 `mvn spring-boot:run "-Dspring-boot.run.arguments=--server.port=8081"`，然后访问 http://127.0.0.1:8081/papers。按 Ctrl+C 停止。

可在第二个终端用以下命令检查服务。Windows PowerShell 使用 `curl.exe`。如果启动时改用了 8081，替换下列命令中的端口。

```sh
curl --fail --silent --show-error -o nexusmind-library-check.html http://127.0.0.1:8080/papers
curl --fail --silent --show-error -o nexusmind-demo-check.pdf http://127.0.0.1:8080/api/papers/demo.pdf
```

两条命令都应返回退出码 0，第二条下载的文件应可作为 PDF 打开。命令只验证 HTTP 服务和下载接口。上传、搜索和嵌入阅读仍按下面的浏览器步骤验收。如果工具无法操作浏览器，在验收记录里注明哪些步骤尚未验证。

## 演示和验收

1. 点击页面上的「下载演示 PDF」，再上传下载的文件。如果使用 ZIP，也可直接上传 `data/demo/nexusmind-demo.pdf`。
2. 等待「上传成功，全文已保存」。检查 `data/pdfs/` 下新生成的 UUID 文件和 `data/db/` 中的 H2 数据。上传完成时，提取文本和对应的 `Paper` 记录已保存。
3. 搜索 `GRAPH THEORY` 或 `25%`，应命中演示文献。用不存在的短语搜索，应看到空结果。搜索支持大小写不敏感的全文子串匹配，`%` 和 `_` 按字面量处理。
4. 点击文献标题，确认阅读页能嵌入显示 PDF，并可在新标签页打开。重启后应仍可搜索并阅读已上传的 PDF。
5. 试传超过 10 MiB 的 PDF、普通非 PDF 文件及改名为 `.pdf` 的文本文件，应有明确提示。加密或损坏文件会被拒绝。只有图像的 PDF 可以阅读，搜索结果取决于原文件是否带文本层。

演示文件由 `GET /api/papers/demo.pdf` 实时生成，源码保存到 Git 即可复现演示。数据库、上传文件、演示 PDF 二进制和构建目录由 `.gitignore` 排除。

`mvn test` 运行两项集成测试，覆盖 PDF 落盘、全文持久化、LIKE 搜索、内联文件与 Range 响应，以及无效和超限文件不落盘、不入库。完整页面流程按上面的演示步骤验收。

## 与成员 A 确认的接口

这个工作区没有小组 Git 仓库或成员 A 的骨架，以下是独立演示版的暂定约定。

| 对接项 | 独立演示版 |
| --- | --- |
| 公共模型 | `edu.nexusmind.paper.Paper`，字段为 `id`、`title`、`storageKey`、`extractedText`、`uploadedAt` |
| 文件与全文 | `storageKey` 是相对存储根目录的 UUID 文件名。全文写入 H2 的 CLOB。存储根目录通过 `nexusmind.pdf.storage` 配置 |
| 小组可调用的方法 | `PdfService.listPapers()`、`search(keyword)` 返回含 ID、标题和上传时间的摘要。 `findPaper(id)` 可读取正文。数量可通过团队的 `PaperRepository.count()` 取得 |
| 页面 | 文献库 `/papers`，阅读 `/papers/read/{id}`。图谱或笔记可在团队确认后使用阅读路由跳转 |
| 文件接口 | `GET /api/papers/{id}/pdf` 提供浏览器内嵌阅读和 Range 请求，UI 上传由 Vaadin 处理 |

### 接入步骤

1. 在主项目的目标分支定位现有的 `pom.xml`、应用启动类、`Paper`、`PaperRepository`、`MainLayout` 和种子数据。把差异记录到 [B-HANDOFF.md](B-HANDOFF.md) 的确认清单中。若文献 ID 类型、存储键或路由仍未确定，先与 A 对齐，独立版可继续验收。
2. 将本包 `src/main/java/edu/nexusmind/pdf/` 下的 `PdfService`、`PdfController`、`PaperLibraryView`、`ReaderView` 迁入主项目约定的包。以 A 的启动类和 `pom.xml` 为入口，按需补充 PDFBox 依赖及 `nexusmind.pdf.storage` 配置。使用 A 的公共 `Paper` 和 Repository，按已确认的字段、ID 类型与存储键适配查询和 `PaperSummary`。独立版的 `storageKey` 包含 `.pdf` 后缀，转换时须同时核对已有文件和种子记录。
3. 用 A 的 `MainLayout` 注册文献列表与阅读页，将首页交给主项目并删除独立版的 `@RouteAlias("")`。确认最终阅读和文件接口路由。独立版配置了 `spring.servlet.multipart.enabled=false`，若主项目也有 Spring MVC 上传入口，先核对两种上传方式的配置再改全局属性。
4. 按项目约定迁入或适配 `src/test/java/edu/nexusmind/pdf/PdfModuleTest.java`，在主项目根目录执行 `mvn test`。启动主项目后用团队种子数据复查文献列表、上传、搜索、阅读及旧记录缺少文件时的提示。将确认后的阅读路由同步给 C 和 D，并检查图谱的 Paper 节点可跳到对应文献。笔记到文献的关联由 C 与 A 确认后接入。
