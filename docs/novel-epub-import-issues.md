# 轻小说 EPUB 导入与媒资上传 — 问题与设计说明

## 一、流程概览

- **入口**：管理端「轻小说管理」→ 某本书 →「章节管理」→「上传小说文件导入章节」→ 选择 .epub → 提交。
- **后端**：`POST /admin/novel/{id}/imports`（multipart: file + options）→ 异步任务 → `NovelImportServiceImpl.importEpub` → container.xml → OPF → NCX → 拆章写入 `novel_chapter` / `novel_chapter_content`，卷信息写入 `novel_volume`，解压到 `novels/{novelId}/volumes/{volumeId}/extract/`。
- **阅读**：章节内容为 `renderType=EPUB_HTML` 时，前端用 `contentRootUrl` + `resourceUrl` 加载 iframe HTML，静态资源相对路径基于 contentRoot。

你给出的样例结构：`META-INF/container.xml` → `OPS/fb.opf`；OPF 存在 BOM + `mlns=` 拼写；NCX `OPS/fb.ncx`；章节 `coverpage.html` + `chapter1.html`～`chapter12.html`；资源相对路径基于 `OPS/`，故 contentRoot 固定为 `OPS/` 即可稳定解析。

---

## 二、存在的问题

### 2.1 container.xml 未做 BOM/编码处理

- **位置**：`NovelImportServiceImpl.parseContainer()` 使用 `Files.readAllBytes(extractRoot.resolve("META-INF/container.xml"))` 后直接交给 `parseXml(byte[])`。
- **问题**：若 container.xml 带 UTF-8 BOM（前 3 字节 `EF BB BF`），部分 XML 解析器会报「Content is not allowed in prolog」等错误；若为 GBK 等编码，也会解析失败。
- **对比**：OPF 通过 `EpubSanitizer.readAndFixOpf()` 已做 BOM 剥离和编码探测，container 没有同等处理。
- **建议**：对 container.xml 也做一次「读字节 → 去 BOM → 按 UTF-8/GBK 解码」再解析，或复用与 OPF 类似的工具方法（仅解码+去 BOM，不做 mlns 修复）。

### 2.2 OPF：BOM + mlns 已覆盖

- **位置**：`EpubSanitizer.readEntry()` 去 BOM；`fixCommonOpfIssues()` 将 ` mlns=` 替换为 ` xmlns=`。
- **结论**：对「BOM + mlns 拼写错误」的 OPF（如 OPS/fb.opf）当前实现可以正确解析，无需改代码。

### 2.3 contentRoot 未统一为带尾部斜杠的「OPS/」

- **现状**：`parseOpf` 中 `contentRoot = normalizeRel(opfPath.substring(0, idx))`，`normalizeRel` 会去掉首尾斜杠，因此得到的是 `"OPS"` 而非 `"OPS/"`。DB 默认值为 `'OPS/'`，但导入后写入的是 `"OPS"`。
- **影响**：读者端 `buildResUrl(novelId, volumeId, contentRoot)` 得到的是 `.../res/OPS`（无尾部斜杠）。若前端把该 URL 作为 iframe 的 base URL，则章节 HTML 内相对路径如 `href="chapter2.html"` 会相对 `.../res/` 解析成 `.../res/chapter2.html`，而不是 `.../res/OPS/chapter2.html`，导致 404。
- **建议**：二选一或同时做：
  - 在写入/返回 contentRoot 时统一为带尾部斜杠（如 `OPS/`），且 `buildResUrl` 对 contentRoot 不做去掉尾部斜杠的处理；或
  - 前端在使用 contentRootUrl 作为 iframe base 时，若末尾无 `/` 则补上，再作为 base URL。
- **你提到的「contentRoot 固定 OPS/ 即可稳定解析」**：实现上应保证最终给前端的 base 是 `.../res/OPS/`，这样相对路径都基于 OPS 目录，与「资源相对路径基于 OPS/」一致。

### 2.4 NCX 文件本身若有 BOM/错误编码

- **位置**：`parseNcx()` 使用 `Files.readAllBytes(ncxPath)` 后直接 `parseXml()`。
- **问题**：与 container 相同，NCX（如 OPS/fb.ncx）若带 BOM 或非 UTF-8 编码，可能解析失败。
- **建议**：对 NCX 的字节同样做去 BOM + 编码探测（UTF-8/GBK）再解析。

### 2.5 前端未传 volumeId，EPUB 无法指定导入卷

- **后端**：`NovelImportOptions` 有 `volumeId` 字段，EPUB 导入时 `importEpub` 会调用 `ensureVolume(novelId, requestedVolumeId, ...)`，若传了合法 volumeId 会写入该卷，否则新建卷。
- **前端**：`startNovelImportTask` 的 payload 里没有 `volumeId`，options 只含 `importMode`、`splitStrategy`、`chapterPattern`、`continueIndex`、`encoding`、`startIndex`、`isVip`。
- **影响**：多卷场景下无法选择「导入到第 X 卷」，只能每次导入新建一卷或导入到默认卷。
- **建议**：管理端「上传小说文件导入」时，若当前小说已有卷列表，增加「导入到卷」选择（或「新建卷」）；前端把选中的 `volumeId` 放入 options 传给 `POST .../imports`。

### 2.6 导入模式与 EPUB 行为不一致

- **现状**：前端有「仅追加 / 覆盖同编号 / 清空后导入」，但 EPUB 分支在 `rewriteEpubVolume` 中固定为「清空该卷下所有章节再按 NCX 顺序插入」，未根据 `options.importMode` 做追加或覆盖。
- **影响**：用户选「仅追加」时，EPUB 仍会清空该卷再导入，与文案不符。
- **建议**：要么在 EPUB 导入时根据 `importMode` 实现追加/覆盖语义（例如追加时只插入新章节、覆盖时按 spine 或 NCX 顺序匹配章节号再替换），要么在 UI 上对 EPUB 单独说明「当前为整卷替换」。

### 2.7 解压 ZIP 时未指定编码

- **位置**：`NovelStorageServiceImpl.extractEpub()` 使用 `new ZipInputStream(Files.newInputStream(epubFile))`，未传 charset。
- **问题**：ZIP 条目名称使用默认编码（通常 UTF-8），部分老旧 EPUB 或 Windows 制作的 ZIP 可能用 GBK 文件名，会导致解压后文件名乱码甚至路径错误，进而 `resolveInside(extractRoot, opfPath, "OPF")` 等找不到文件。
- **建议**：若遇此类 EPUB，可尝试用 `ZipInputStream` + 指定 Charset（如 UTF-8/GBK）解析条目名，或使用 `ZipFile(epubPath, Charset)` 先读条目列表再按需解压（与当前 `readAndFixOpfFromEpub` 用 ZipFile 一致）。

---

## 三、前端设计问题

- **EPUB 与 txt/zip 共用同一表单**：编码、分章策略、正则、导入模式对 EPUB 无效（EPUB 以 NCX/OPF 为准），容易让用户误解。建议对 .epub 隐藏「分章正则/策略」或单独一栏「EPUB 选项」。
- **无卷选择**：见 2.5；多卷时无法选择目标卷。
- **contentRootUrl 的用法**：若读者页用 contentRootUrl 作为 iframe base，必须保证末尾有 `/`，否则相对路径解析错误（见 2.3）。

---

## 四、后端设计问题

- **contentRoot 存储与使用不统一**：DB 默认 `OPS/`，代码里 normalize 成 `OPS`，读者 buildResUrl 又未补尾斜杠，易导致 404。应统一约定「存储与返回均为带尾斜杠」或「返回给前端的 base 始终带尾斜杠」。
- **container/NCX 与 OPF 处理不对称**：OPF 有 BOM/编码/mlns 修复，container 和 NCX 没有，建议统一走一套「读字节 → 去 BOM → 解码」再解析。
- **EPUB 导入与 importMode 脱节**：见 2.6；若保留「仅追加/覆盖」语义，需在 EPUB 分支中实现对应逻辑。

---

## 五、验证建议

1. **用你提供的 EPUB 跑一遍导入**：确认 container → OPS/fb.opf → OPS/fb.ncx → 13 章（coverpage + chapter1～12）均能解析并写入；查看 `novel_volume.content_root` 与章节 `content_text` 中的 `contentRoot`/`resourcePath`。
2. **读者页**：打开任意 EPUB 章节，看 iframe 内 HTML 及图片/CSS 是否 200；若 404，检查地址栏是否为 `.../res/OPS/...`（含 OPS/）。
3. **日志**：已在 `NovelImportServiceImpl` 中加调试日志（parseContainer 入/出、parseOpf 出、parseNcx 出、importEpub 异常），复现后查看 `debug-8bb5fb.log`（若从 acgnBackend 目录启动则为 `acgnBackend/debug-8bb5fb.log`）以确认 opfPath、contentRoot、tocSize 及异常信息。

---

## 六、小结

| 项目         | 状态 | 说明 |
|--------------|------|------|
| container.xml | 需修 | 未去 BOM/未做编码探测，易解析失败 |
| OPF BOM+mlns | 已支持 | EpubSanitizer 已处理 |
| contentRoot 尾斜杠 | 需修 | 当前为 "OPS"，读者 base 应为 "OPS/" 才能正确解析相对路径 |
| NCX 编码/BOM | 需修 | 与 container 同类问题 |
| 前端 volumeId | 缺 | 未传，无法指定导入卷 |
| EPUB 与 importMode | 不一致 | 固定整卷替换，未实现追加/覆盖 |
| ZIP 条目名编码 | 可选 | 部分 EPUB 文件名乱码时可考虑指定 Charset |

实现「轻小说 EPUB 导入拆章 + 卷管理」在现有结构下是可行的：拆章与卷已实现，主要需补足 container/NCX 解析鲁棒性、contentRoot 统一为 OPS/、以及前端卷选择与（可选）EPUB 与 importMode 的对应关系。
