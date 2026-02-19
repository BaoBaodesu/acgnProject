package com.acgn.service.impl.novel;

import com.acgn.common.ContentType;
import com.acgn.entity.Content;
import com.acgn.entity.ContentStats;
import com.acgn.entity.Novel;
import com.acgn.entity.NovelChapter;
import com.acgn.entity.NovelChapterContent;
import com.acgn.entity.NovelVolume;
import com.acgn.mapper.NovelVolumeMapper;
import com.acgn.service.content.ContentService;
import com.acgn.service.content.ContentStatsService;
import com.acgn.service.novel.NovelChapterContentService;
import com.acgn.service.novel.NovelChapterService;
import com.acgn.service.novel.NovelImportService;
import com.acgn.service.novel.NovelService;
import com.acgn.service.notify.ContentUpdateNotifyService;
import com.acgn.service.novel.dto.ChapterChunk;
import com.acgn.service.novel.dto.NovelImportOptions;
import com.acgn.service.novel.dto.NovelImportResult;
import com.acgn.service.storage.StorageService;
import com.acgn.util.EpubSanitizer;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;
import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.NodeList;

import javax.xml.parsers.DocumentBuilderFactory;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.Map;
import java.util.Objects;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import java.nio.file.Paths;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;
import java.util.zip.ZipInputStream;

@Slf4j
@Service
@RequiredArgsConstructor
public class NovelImportServiceImpl implements NovelImportService {

    private static final String EPUB_META_PREFIX = "renderType=EPUB_HTML\n";
    private static final String RENDER_TYPE_TEXT = "TEXT";

    private final StorageService storageService;
    private final NovelService novelService;
    private final ContentService contentService;
    private final ContentStatsService statsService;
    private final NovelChapterService chapterService;
    private final NovelChapterContentService chapterContentService;
    private final ContentUpdateNotifyService contentUpdateNotifyService;
    private final NovelVolumeMapper novelVolumeMapper;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public NovelImportResult importFromFile(MultipartFile file, NovelImportOptions options) {
        if (file == null || file.isEmpty()) {
            throw new IllegalArgumentException("上传文件为空");
        }
        if (options == null || options.getNovelId() == null) {
            throw new IllegalArgumentException("缺少小说ID");
        }
        Novel novel = novelService.getById(options.getNovelId());
        if (novel == null) {
            throw new IllegalArgumentException("小说不存在");
        }
        ensureNovelContentConsistency(novel);

        String ext = getExt(file.getOriginalFilename());
        if ("epub".equals(ext)) {
            return importEpub(file, novel, options);
        }
        if ("zip".equals(ext)) {
            return importArchiveText(file, novel, options);
        }
        return importPlainText(file, novel, options);
    }

    private NovelImportResult importPlainText(MultipartFile file, Novel novel, NovelImportOptions options) {
        String rawPath;
        try {
            rawPath = storageService.saveNovelRaw(file, options.getNovelId(), file.getOriginalFilename());
        } catch (IOException e) {
            throw new IllegalStateException("原始文件保存失败", e);
        }

        String content = readText(file, options);
        List<ChapterChunk> chunks = splitChapters(content, options.resolvedPattern());
        if (chunks.isEmpty()) {
            throw new IllegalArgumentException("未解析到章节内容");
        }

        ImportStats stats = rewriteChapters(novel.getId(), chunks, RENDER_TYPE_TEXT, options);
        refreshNovelStats(novel.getId());
        notifyLatestNovelChapter(novel.getId(), chunks);

        NovelImportResult result = new NovelImportResult();
        result.setNovelId(novel.getId());
        result.setInsertedCount(stats.inserted);
        result.setReplacedCount(stats.replaced);
        result.setClearedCount(stats.cleared);
        result.setErrorCount(0);
        result.setMessage("导入完成: " + rawPath);
        return result;
    }

    private NovelImportResult importArchiveText(MultipartFile file, Novel novel, NovelImportOptions options) {
        String rawPath;
        try {
            rawPath = storageService.saveNovelRaw(file, options.getNovelId(), file.getOriginalFilename());
        } catch (IOException e) {
            throw new IllegalStateException("原始文件保存失败", e);
        }

        String content = readTextFromArchive(file, options);
        List<ChapterChunk> chunks = splitChapters(content, options.resolvedPattern());
        if (chunks.isEmpty()) {
            throw new IllegalArgumentException("压缩包内未解析到章节内容");
        }

        ImportStats stats = rewriteChapters(novel.getId(), chunks, RENDER_TYPE_TEXT, options);
        refreshNovelStats(novel.getId());
        notifyLatestNovelChapter(novel.getId(), chunks);

        NovelImportResult result = new NovelImportResult();
        result.setNovelId(novel.getId());
        result.setInsertedCount(stats.inserted);
        result.setReplacedCount(stats.replaced);
        result.setClearedCount(stats.cleared);
        result.setErrorCount(0);
        result.setMessage("压缩包导入完成: " + rawPath);
        return result;
    }

    private NovelImportResult importEpub(MultipartFile file, Novel novel, NovelImportOptions options) {
        Long novelId = novel.getId();
        Long requestedVolumeId = normalizeVolumeId(options == null ? null : options.getVolumeId());
        NovelVolume volume = ensureVolume(
                novelId,
                requestedVolumeId,
                file == null ? null : file.getOriginalFilename(),
                "",
                ""
        );
        Long volumeId = volume.getId();
        try {
            Path epubPath = storageService.saveNovelVolumeRawEpub(file, novelId, volumeId);
            Path extractRoot = storageService.extractNovelEpub(novelId, volumeId, epubPath);

            String opfPath = parseContainer(extractRoot);
            OpfData opf = parseOpf(extractRoot, epubPath, opfPath);
            List<TocItem> toc = parseNcx(extractRoot, opf.ncxPath);
            if (toc.isEmpty()) {
                throw new IllegalArgumentException("未解析到NCX目录");
            }

            volume = ensureVolume(novelId, volumeId, file == null ? null : file.getOriginalFilename(), opf.contentRoot, opf.coverRelPath);
            volumeId = volume.getId();
            ImportStats stats = rewriteEpubVolume(novelId, volumeId, opf, toc, options);
            refreshNovelStats(novelId);

            NovelImportResult result = new NovelImportResult();
            result.setNovelId(novelId);
            result.setVolumeId(volumeId);
            result.setInsertedCount(stats.inserted);
            result.setReplacedCount(stats.replaced);
            result.setClearedCount(stats.cleared);
            result.setErrorCount(0);
            result.setTotalChapters(toc.size());
            result.setTotalParsed(toc.size());
            result.setMessage("EPUB导入成功");
            return result;
        } catch (IOException e) {
            // #region agent log
            Map<String, Object> failData = new HashMap<>();
            failData.put("error", e.getMessage());
            appendDebugLog("NovelImportServiceImpl.importEpub.fail", "EPUB import failed", failData);
            // #endregion
            throw new IllegalStateException("EPUB导入失败", e);
        }
    }

    private static void appendDebugLog(String location, String message, Map<String, Object> data) {
        try {
            java.nio.file.Path logPath = Paths.get("debug-8bb5fb.log");
            String line = String.format("{\"sessionId\":\"8bb5fb\",\"location\":\"%s\",\"message\":\"%s\",\"data\":%s,\"timestamp\":%d}%n",
                    location.replace("\"", "\\\""), message.replace("\"", "\\\""), toJsonMap(data), System.currentTimeMillis());
            Files.write(logPath, line.getBytes(StandardCharsets.UTF_8), java.nio.file.StandardOpenOption.CREATE, java.nio.file.StandardOpenOption.APPEND);
        } catch (Throwable ignored) { }
    }

    private static String toJsonMap(Map<String, Object> data) {
        if (data == null || data.isEmpty()) return "{}";
        StringBuilder sb = new StringBuilder("{");
        for (Map.Entry<String, Object> e : data.entrySet()) {
            if (sb.length() > 1) sb.append(",");
            sb.append("\"").append(e.getKey().replace("\"", "\\\"")).append("\":");
            Object v = e.getValue();
            if (v instanceof Number) sb.append(v);
            else sb.append("\"").append(String.valueOf(v).replace("\\", "\\\\").replace("\"", "\\\"")).append("\"");
        }
        return sb.append("}").toString();
    }

    private ImportStats rewriteEpubVolume(Long novelId,
                                          Long volumeId,
                                          OpfData opf,
                                          List<TocItem> toc,
                                          NovelImportOptions options) {
        NovelVolume volume = ensureVolume(novelId, volumeId, null, opf.contentRoot, opf.coverRelPath);
        Long vid = volume.getId();
        List<NovelChapter> existing = chapterService.listByVolume(novelId, vid);
        List<Long> chapterIds = existing.stream().map(NovelChapter::getId).collect(Collectors.toList());
        int cleared = 0;
        if (!chapterIds.isEmpty()) {
            boolean removedContents = chapterContentService.removeByChapterIdsForce(chapterIds);
            boolean removedChapters = chapterService.removeByIdsForce(chapterIds);
            if (!removedContents || !removedChapters) {
                throw new IllegalStateException("清理旧章节失败");
            }
            cleared = chapterIds.size();
        }

        int inserted = 0;
        int maxChapterIndex = chapterService.listByNovel(novelId).stream()
                .map(NovelChapter::getChapterIndex)
                .filter(Objects::nonNull)
                .mapToInt(Integer::intValue)
                .max()
                .orElse(0);
        AtomicInteger chapterIndexSeed = new AtomicInteger(maxChapterIndex);
        LocalDateTime now = LocalDateTime.now();
        for (int i = 0; i < toc.size(); i++) {
            TocItem item = toc.get(i);
            NovelChapter chapter = new NovelChapter();
            chapter.setNovelId(novelId);
            chapter.setVolumeId(vid);
            Objects.requireNonNull(chapter.getVolumeId(), "EPUB导入场景下volumeId不能为空");
            chapter.setChapterInVolume(i + 1);
            chapter.setChapterIndex(chapterIndexSeed.incrementAndGet());
            chapter.setTitle(item.title);
            chapter.setIsVip(options != null && Boolean.TRUE.equals(options.getIsVip()) ? 1 : 0);
            chapter.setWordCount(0L);
            chapter.setPublishTime(now);
            chapterService.save(chapter);

            NovelChapterContent content = new NovelChapterContent();
            content.setChapterId(chapter.getId());
            content.setContentText(toEpubMetaContent(opf.coverRelPath, opf.contentRoot, item.resourcePath));
            chapterContentService.save(content);
            inserted++;
        }
        return new ImportStats(inserted, 0, cleared);
    }

    private NovelVolume ensureVolume(Long novelId,
                                     Long volumeId,
                                     String volumeTitle,
                                     String contentRoot,
                                     String coverRelPath) {
        if (novelId == null) {
            throw new IllegalArgumentException("缺少小说ID");
        }
        Long normalizedVolumeId = normalizeVolumeId(volumeId);
        if (normalizedVolumeId != null) {
            NovelVolume existed = novelVolumeMapper.selectById(normalizedVolumeId);
            if (existed == null || !Objects.equals(existed.getNovelId(), novelId)) {
                throw new IllegalStateException("卷不存在/已被删除，请刷新后重试");
            }
            if (StringUtils.hasText(contentRoot) || StringUtils.hasText(coverRelPath) || StringUtils.hasText(volumeTitle)) {
                NovelVolume update = new NovelVolume();
                update.setId(existed.getId());
                if (StringUtils.hasText(volumeTitle)) {
                    update.setTitle(resolveVolumeTitle(volumeTitle));
                }
                if (StringUtils.hasText(contentRoot)) {
                    update.setContentRoot(contentRoot);
                }
                if (StringUtils.hasText(coverRelPath)) {
                    update.setCoverRelPath(coverRelPath);
                }
                novelVolumeMapper.updateById(update);
                return novelVolumeMapper.selectById(existed.getId());
            }
            return existed;
        }

        int maxVolumeIndex = novelVolumeMapper.selectMaxVolumeIndexByNovelId(novelId);
        NovelVolume created = new NovelVolume();
        created.setNovelId(novelId);
        created.setTitle(resolveVolumeTitle(volumeTitle));
        created.setContentRoot(contentRoot);
        created.setCoverRelPath(coverRelPath);
        created.setVolumeIndex(maxVolumeIndex + 1);
        novelVolumeMapper.insert(created);
        return created;
    }

    private Long normalizeVolumeId(Long volumeId) {
        if (volumeId == null || volumeId <= 0) {
            return null;
        }
        return volumeId;
    }

    private String resolveVolumeTitle(String volumeTitle) {
        if (!StringUtils.hasText(volumeTitle)) {
            return "新卷";
        }
        String normalized = volumeTitle.trim();
        int idx = normalized.lastIndexOf('.');
        if (idx > 0) {
            return normalized.substring(0, idx);
        }
        return normalized;
    }

    private ImportStats rewriteChapters(Long novelId, List<ChapterChunk> chunks, String renderType, NovelImportOptions options) {
        List<NovelChapter> existing = chapterService.listByNovel(novelId);
        List<Long> chapterIds = existing.stream().map(NovelChapter::getId).collect(Collectors.toList());
        int cleared = 0;
        if (!chapterIds.isEmpty()) {
            chapterContentService.removeByChapterIdsForce(chapterIds);
            chapterService.removeByNovelIdForce(novelId);
            cleared = chapterIds.size();
        }

        int inserted = 0;
        LocalDateTime now = LocalDateTime.now();
        for (ChapterChunk chunk : chunks) {
            NovelChapter chapter = new NovelChapter();
            chapter.setNovelId(novelId);
            chapter.setChapterIndex(chunk.getIndex());
            chapter.setTitle(chunk.getTitle());
            chapter.setIsVip(options != null && Boolean.TRUE.equals(options.getIsVip()) ? 1 : 0);
            chapter.setWordCount(chunk.getWordCount());
            chapter.setPublishTime(now);
            chapterService.save(chapter);

            NovelChapterContent content = new NovelChapterContent();
            content.setChapterId(chapter.getId());
            content.setContentText("renderType=" + renderType + "\n" + chunk.getText());
            chapterContentService.save(content);
            inserted++;
        }
        return new ImportStats(inserted, 0, cleared);
    }


    private void notifyLatestNovelChapter(Long novelId, List<ChapterChunk> chunks) {
        if (novelId == null || chunks == null || chunks.isEmpty()) {
            return;
        }
        List<NovelChapter> chapters = chapterService.listByNovel(novelId);
        if (chapters == null || chapters.isEmpty()) {
            return;
        }
        NovelChapter latest = chapters.get(chapters.size() - 1);
        if (latest.getId() == null || latest.getChapterIndex() == null) {
            return;
        }
        Map<String, Object> extra = new HashMap<String, Object>();
        extra.put("chapterIndex", latest.getChapterIndex());
        extra.put("chapterTitle", latest.getTitle());
        extra.put("importBatchCount", chunks.size());
        contentUpdateNotifyService.notifyContentUpdated(
                ContentType.NOVEL.getCode(),
                novelId,
                "CH_" + latest.getId(),
                "第" + latest.getChapterIndex() + "章",
                "/novel/" + novelId + "?chapterId=" + latest.getId(),
                extra,
                false
        );
    }

    private String parseContainer(Path extractRoot) throws IOException {
        // #region agent log
        Path containerPath = extractRoot.resolve("META-INF/container.xml");
        byte[] containerBytes = Files.readAllBytes(containerPath);
        Map<String, Object> entryData = new HashMap<>();
        entryData.put("size", containerBytes.length);
        entryData.put("firstByte", containerBytes.length > 0 ? (containerBytes[0] & 0xFF) : 0);
        appendDebugLog("NovelImportServiceImpl.parseContainer.entry", "container.xml read", entryData);
        // #endregion
        Document doc = parseXml(containerBytes);
        NodeList roots = elementsByLocalName(doc, "rootfile");
        if (roots.getLength() == 0) {
            throw new IllegalArgumentException("container.xml缺少rootfile");
        }
        Element root = (Element) roots.item(0);
        String opfPath = normalizeRel(root.getAttribute("full-path"));
        // #region agent log
        Map<String, Object> exitData = new HashMap<>();
        exitData.put("opfPath", opfPath);
        appendDebugLog("NovelImportServiceImpl.parseContainer.exit", "container parsed", exitData);
        // #endregion
        return opfPath;
    }

    private OpfData parseOpf(Path extractRoot, Path epubPath, String opfPath) throws IOException {
        resolveInside(extractRoot, opfPath, "OPF");
        String fixedOpf = readAndFixOpfFromEpub(epubPath, opfPath);
        Document doc = parseXml(fixedOpf.getBytes(StandardCharsets.UTF_8));

        String contentRoot = "";
        int idx = opfPath.lastIndexOf('/');
        if (idx >= 0) {
            contentRoot = normalizeRel(opfPath.substring(0, idx));
        }

        NodeList manifests = elementsByLocalName(doc, "item");
        Map<String, String> idToHref = new HashMap<>();
        String ncxHref = null;
        for (int i = 0; i < manifests.getLength(); i++) {
            Element item = (Element) manifests.item(i);
            String id = item.getAttribute("id");
            String href = item.getAttribute("href");
            idToHref.put(id, href);
            if ("application/x-dtbncx+xml".equals(item.getAttribute("media-type"))) {
                ncxHref = href;
            }
        }
        if (!StringUtils.hasText(ncxHref)) {
            NodeList spines = elementsByLocalName(doc, "spine");
            if (spines.getLength() > 0) {
                String tocId = ((Element) spines.item(0)).getAttribute("toc");
                if (StringUtils.hasText(tocId)) {
                    ncxHref = idToHref.get(tocId);
                }
            }
        }
        if (!StringUtils.hasText(ncxHref)) {
            throw new IllegalArgumentException("OPF缺少NCX目录文件");
        }

        String coverId = null;
        NodeList metas = elementsByLocalName(doc, "meta");
        for (int i = 0; i < metas.getLength(); i++) {
            Element meta = (Element) metas.item(i);
            if ("cover".equals(meta.getAttribute("name"))) {
                coverId = meta.getAttribute("content");
                break;
            }
        }

        OpfData data = new OpfData();
        data.contentRoot = contentRoot;
        data.ncxPath = joinRel(contentRoot, ncxHref);
        resolveInside(extractRoot, data.ncxPath, "NCX");
        String coverHref = idToHref.get(coverId);
        data.coverRelPath = StringUtils.hasText(coverHref) ? joinRel(contentRoot, coverHref) : "";
        // #region agent log
        Map<String, Object> opfExitData = new HashMap<>();
        opfExitData.put("contentRoot", contentRoot);
        opfExitData.put("ncxPath", data.ncxPath);
        opfExitData.put("coverRelPath", data.coverRelPath);
        appendDebugLog("NovelImportServiceImpl.parseOpf.exit", "OPF parsed", opfExitData);
        // #endregion
        return data;
    }

    private String readAndFixOpfFromEpub(Path epubPath, String opfPath) throws IOException {
        try (ZipFile utf8Zip = new ZipFile(epubPath.toFile(), StandardCharsets.UTF_8)) {
            return EpubSanitizer.readAndFixOpf(utf8Zip, opfPath);
        } catch (IOException firstEx) {
            Charset gbk = Charset.forName("GBK");
            try (ZipFile gbkZip = new ZipFile(epubPath.toFile(), gbk)) {
                return EpubSanitizer.readAndFixOpf(gbkZip, opfPath);
            } catch (IOException secondEx) {
                secondEx.addSuppressed(firstEx);
                throw secondEx;
            }
        }
    }

    private List<TocItem> parseNcx(Path extractRoot, String ncxRelPath) throws IOException {
        Path ncxPath = resolveInside(extractRoot, ncxRelPath, "NCX");
        String ncxRoot = "";
        Path parent = ncxPath.getParent();
        if (parent != null && !parent.equals(extractRoot)) {
            ncxRoot = normalizeRel(extractRoot.relativize(parent).toString());
        }
        Document doc = parseXml(Files.readAllBytes(ncxPath));
        NodeList navPoints = elementsByLocalName(doc, "navPoint");
        List<TocItem> list = new ArrayList<>();
        for (int i = 0; i < navPoints.getLength(); i++) {
            Element point = (Element) navPoints.item(i);
            NodeList labels = elementsByLocalName(point, "text");
            NodeList contents = elementsByLocalName(point, "content");
            if (labels.getLength() == 0 || contents.getLength() == 0) {
                continue;
            }
            String title = labels.item(0).getTextContent();
            Element content = (Element) contents.item(0);
            String src = content.getAttribute("src");
            String cleanSrc = src.contains("#") ? src.substring(0, src.indexOf('#')) : src;
            if (!StringUtils.hasText(cleanSrc)) {
                continue;
            }
            TocItem item = new TocItem();
            item.title = StringUtils.hasText(title) ? title.trim() : "未命名章节";
            String resourcePath = joinRel(ncxRoot, cleanSrc);
            resolveInside(extractRoot, resourcePath, "NCX章节资源");
            item.resourcePath = resourcePath;
            list.add(item);
        }
        // #region agent log
        Map<String, Object> ncxExitData = new HashMap<>();
        ncxExitData.put("tocSize", list.size());
        appendDebugLog("NovelImportServiceImpl.parseNcx.exit", "NCX parsed", ncxExitData);
        // #endregion
        return list;
    }

    private Document parseXml(byte[] xmlBytes) {
        Exception firstError = null;
        try {
            return parseXmlStrict(xmlBytes);
        } catch (Exception ex) {
            firstError = ex;
        }
        byte[] fixed = tryFixMalformedNamespace(xmlBytes);
        if (fixed != null) {
            try {
                return parseXmlStrict(fixed);
            } catch (Exception ex) {
                throw new IllegalArgumentException("XML解析失败", ex);
            }
        }
        throw new IllegalArgumentException("XML解析失败", firstError);
    }

    private Document parseXmlStrict(byte[] xmlBytes) throws Exception {
        DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
        factory.setNamespaceAware(true);
        return factory.newDocumentBuilder().parse(new ByteArrayInputStream(xmlBytes));
    }

    private byte[] tryFixMalformedNamespace(byte[] xmlBytes) {
        String raw = new String(xmlBytes, StandardCharsets.ISO_8859_1);
        if (!raw.contains(" mlns=\"http://www.idpf.org/2007/opf\"")) {
            return null;
        }
        String fixed = raw.replace(" mlns=\"http://www.idpf.org/2007/opf\"", " xmlns=\"http://www.idpf.org/2007/opf\"");
        return fixed.getBytes(StandardCharsets.ISO_8859_1);
    }

    private NodeList elementsByLocalName(Document document, String localName) {
        NodeList nodes = document.getElementsByTagNameNS("*", localName);
        if (nodes.getLength() > 0) {
            return nodes;
        }
        return document.getElementsByTagName(localName);
    }

    private NodeList elementsByLocalName(Element element, String localName) {
        NodeList nodes = element.getElementsByTagNameNS("*", localName);
        if (nodes.getLength() > 0) {
            return nodes;
        }
        return element.getElementsByTagName(localName);
    }

    private String toEpubMetaContent(String coverRelPath, String contentRoot, String resourcePath) {
        return EPUB_META_PREFIX
                + "coverRelPath=" + (coverRelPath == null ? "" : coverRelPath)
                + "\ncontentRoot=" + (contentRoot == null ? "" : contentRoot)
                + "\nresourcePath=" + resourcePath;
    }

    private String readText(MultipartFile file, NovelImportOptions options) {
        try {
            byte[] bytes = file.getBytes();
            Charset charset = resolveEncoding(options);
            return new String(bytes, charset);
        } catch (IOException e) {
            throw new IllegalStateException("读取小说文件失败", e);
        }
    }

    private String readTextFromArchive(MultipartFile file, NovelImportOptions options) {
        Charset charset = resolveEncoding(options);
        List<String> texts = new ArrayList<>();
        try (ZipInputStream zis = new ZipInputStream(file.getInputStream())) {
            ZipEntry entry;
            while ((entry = zis.getNextEntry()) != null) {
                if (entry.isDirectory()) {
                    continue;
                }
                String ext = getExt(entry.getName());
                if (!isTextExt(ext)) {
                    continue;
                }
                byte[] bytes = readAllBytes(zis);
                String raw = new String(bytes, charset);
                texts.add(isHtmlExt(ext) ? stripHtml(raw) : raw);
            }
        } catch (IOException e) {
            throw new IllegalStateException("读取压缩包失败", e);
        }
        return texts.stream().filter(StringUtils::hasText).collect(Collectors.joining("\n\n"));
    }

    private byte[] readAllBytes(ZipInputStream zis) throws IOException {
        ByteArrayOutputStream os = new ByteArrayOutputStream();
        byte[] buf = new byte[4096];
        int len;
        while ((len = zis.read(buf)) != -1) {
            os.write(buf, 0, len);
        }
        return os.toByteArray();
    }

    private boolean isTextExt(String ext) {
        return "txt".equals(ext) || "html".equals(ext) || "htm".equals(ext) || "xhtml".equals(ext);
    }

    private boolean isHtmlExt(String ext) {
        return "html".equals(ext) || "htm".equals(ext) || "xhtml".equals(ext);
    }

    private String stripHtml(String raw) {
        if (!StringUtils.hasText(raw)) {
            return "";
        }
        String cleaned = raw.replaceAll("(?is)<script[^>]*>.*?</script>", " ");
        cleaned = cleaned.replaceAll("(?is)<style[^>]*>.*?</style>", " ");
        cleaned = cleaned.replaceAll("(?is)<[^>]+>", " ");
        cleaned = cleaned.replace("&nbsp;", " ");
        return cleaned.replaceAll("\\s+", " ").trim();
    }

    private Charset resolveEncoding(NovelImportOptions options) {
        if (options == null || !StringUtils.hasText(options.getEncoding())) {
            return StandardCharsets.UTF_8;
        }
        try {
            return Charset.forName(options.getEncoding());
        } catch (Exception ex) {
            return StandardCharsets.UTF_8;
        }
    }

    private List<ChapterChunk> splitChapters(String text, String pattern) {
        List<ChapterChunk> chapters = new ArrayList<>();
        if (!StringUtils.hasText(text)) {
            return chapters;
        }
        Pattern p = Pattern.compile(pattern, Pattern.MULTILINE);
        Matcher m = p.matcher(text);
        List<Integer> starts = new ArrayList<>();
        List<String> titles = new ArrayList<>();
        while (m.find()) {
            starts.add(m.start());
            titles.add(m.group().trim());
        }
        if (starts.isEmpty()) {
            ChapterChunk fallback = new ChapterChunk();
            fallback.setIndex(1);
            fallback.setTitle("第1章");
            fallback.setText(text.trim());
            fallback.setWordCount((long) fallback.getText().length());
            chapters.add(fallback);
            return chapters;
        }
        for (int i = 0; i < starts.size(); i++) {
            int start = starts.get(i);
            int bodyStart = start + titles.get(i).length();
            int end = i + 1 < starts.size() ? starts.get(i + 1) : text.length();
            String body = text.substring(Math.min(bodyStart, text.length()), end).trim();
            ChapterChunk chunk = new ChapterChunk();
            chunk.setIndex(i + 1);
            chunk.setTitle(titles.get(i));
            chunk.setText(body);
            chunk.setWordCount((long) body.length());
            chapters.add(chunk);
        }
        return chapters;
    }

    private void ensureNovelContentConsistency(Novel novel) {
        if (novel == null || novel.getId() == null) {
            return;
        }
        Content content = contentService.getById(novel.getId());
        if (content == null) {
            Content created = new Content();
            created.setId(novel.getId());
            created.setTitle(novel.getTitle());
            created.setContentType(ContentType.NOVEL.getCode());
            created.setStatus(novel.getStatus());
            contentService.save(created);
        }
        ContentStats stats = statsService.getById(novel.getId());
        if (stats == null) {
            ContentStats createdStats = new ContentStats();
            createdStats.setContentId(novel.getId());
            createdStats.setContentType(ContentType.NOVEL.getCode());
            createdStats.setViewCount(0L);
            createdStats.setLikeCount(0L);
            createdStats.setCollectCount(0L);
            createdStats.setShareCount(0L);
            createdStats.setCommentCount(0L);
            statsService.save(createdStats);
        }
    }

    private void refreshNovelStats(Long novelId) {
        List<NovelChapter> all = chapterService.listByNovel(novelId);
        all.sort(Comparator.comparing(NovelChapter::getChapterIndex));
        long totalWords = all.stream()
                .map(NovelChapter::getWordCount)
                .filter(Objects::nonNull)
                .mapToLong(Long::longValue)
                .sum();
        Novel update = new Novel();
        update.setId(novelId);
        update.setWordCount(totalWords);
        update.setTotalChapters(all.size());
        if (!all.isEmpty()) {
            NovelChapter last = all.get(all.size() - 1);
            update.setLatestChapterId(last.getId());
            update.setLatestChapterTitle(last.getTitle());
            update.setLatestUpdateTime(LocalDateTime.now());
        }
        novelService.updateById(update);
    }

    private String getExt(String fileName) {
        if (!StringUtils.hasText(fileName) || !fileName.contains(".")) {
            return "";
        }
        return fileName.substring(fileName.lastIndexOf('.') + 1).toLowerCase(Locale.ROOT);
    }

    private String joinRel(String base, String rel) {
        String left = normalizeRel(base);
        String right = normalizeRel(rel);
        if (!StringUtils.hasText(left)) {
            return right;
        }
        if (!StringUtils.hasText(right)) {
            return left;
        }
        return (left + "/" + right).replace("//", "/");
    }

    private String normalizeRel(String value) {
        if (!StringUtils.hasText(value)) {
            return "";
        }
        return value.replace('\\', '/').replaceAll("^/+", "").replaceAll("/+$", "");
    }

    private Path resolveInside(Path root, String relPath, String label) {
        String normalized = normalizeRel(relPath);
        if (!StringUtils.hasText(normalized)) {
            throw new IllegalArgumentException(label + "路径为空");
        }
        Path base = root.toAbsolutePath().normalize();
        Path resolved = base.resolve(normalized).normalize();
        if (!resolved.startsWith(base)) {
            throw new IllegalArgumentException(label + "路径越界: " + relPath);
        }
        if (!Files.exists(resolved) || Files.isDirectory(resolved)) {
            throw new IllegalArgumentException(label + "文件不存在: " + relPath);
        }
        return resolved;
    }

    private static class TocItem {
        private String title;
        private String resourcePath;
    }

    private static class OpfData {
        private String contentRoot;
        private String ncxPath;
        private String coverRelPath;
    }

    private static class ImportStats {
        private final int inserted;
        private final int replaced;
        private final int cleared;

        private ImportStats(int inserted, int replaced, int cleared) {
            this.inserted = inserted;
            this.replaced = replaced;
            this.cleared = cleared;
        }
    }
}
