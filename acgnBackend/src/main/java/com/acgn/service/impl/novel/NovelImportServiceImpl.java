package com.acgn.service.impl.novel;

import com.acgn.common.ContentType;
import com.acgn.entity.Content;
import com.acgn.entity.ContentStats;
import com.acgn.entity.Novel;
import com.acgn.entity.NovelChapter;
import com.acgn.entity.NovelChapterContent;
import com.acgn.entity.NovelVolume;
import com.acgn.service.content.ContentService;
import com.acgn.service.content.ContentStatsService;
import com.acgn.service.novel.NovelChapterContentService;
import com.acgn.service.novel.NovelChapterService;
import com.acgn.service.novel.NovelImportService;
import com.acgn.service.novel.NovelService;
import com.acgn.service.novel.NovelVolumeService;
import com.acgn.service.novel.dto.ChapterChunk;
import com.acgn.service.novel.dto.NovelImportOptions;
import com.acgn.service.novel.dto.NovelImportResult;
import com.acgn.service.storage.StorageService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.CollectionUtils;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.Node;
import org.w3c.dom.NodeList;

import javax.xml.parsers.DocumentBuilderFactory;
import java.io.ByteArrayInputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardOpenOption;
import java.util.LinkedHashMap;
import java.util.HashMap;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class NovelImportServiceImpl implements NovelImportService {

    private final StorageService storageService;
    private final NovelService novelService;
    private final ContentService contentService;
    private final ContentStatsService statsService;
    private final NovelChapterService chapterService;
    private final NovelChapterContentService chapterContentService;
    private final NovelVolumeService volumeService;

    @Override
    @Transactional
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

        String rawPath;
        try {
            rawPath = storageService.saveNovelRaw(file, options.getNovelId(), file.getOriginalFilename());
        } catch (IOException e) {
            throw new IllegalStateException("原始文件保存失败", e);
        }

        String content = readText(file, options);
        List<ChapterChunk> chunks = splitChapters(content, options.resolvedPattern());
        if (CollectionUtils.isEmpty(chunks)) {
            throw new IllegalArgumentException("未解析到章节内容");
        }

        List<NovelChapter> existing = chapterService.listByNovel(novel.getId());
        Map<Integer, NovelChapter> byIndex = existing.stream()
                .collect(Collectors.toMap(NovelChapter::getChapterIndex, c -> c, (a, b) -> a));
        int maxIndex = existing.stream()
                .map(NovelChapter::getChapterIndex)
                .filter(Objects::nonNull)
                .max(Integer::compareTo)
                .orElse(0);

        int cleared = 0;
        if (options.getImportMode() == NovelImportOptions.ImportMode.CLEAR_AND_IMPORT) {
            List<Long> chapterIds = existing.stream().map(NovelChapter::getId).collect(Collectors.toList());
            if (!chapterIds.isEmpty()) {
                chapterContentService.removeByChapterIds(chapterIds);
                cleared = chapterIds.size();
            }
            chapterService.removeByNovelId(novel.getId());
            byIndex.clear();
            maxIndex = 0;
        }

        int inserted = 0;
        int replaced = 0;
        int nextIndex = resolveStartIndex(options);
        if (options.getImportMode() == NovelImportOptions.ImportMode.APPEND && options.isContinueIndex()) {
            maxIndex = Math.max(maxIndex, nextIndex - 1);
        }
        LocalDateTime now = LocalDateTime.now();

        for (ChapterChunk chunk : chunks) {
            int targetIndex = chunk.getIndex() != null ? chunk.getIndex() : 0;
            if (options.getImportMode() == NovelImportOptions.ImportMode.APPEND && options.isContinueIndex()) {
                targetIndex = ++maxIndex;
            } else if (targetIndex <= 0) {
                targetIndex = nextIndex++;
            }

            NovelChapter existingChapter = byIndex.get(targetIndex);
            if (existingChapter != null && options.getImportMode() == NovelImportOptions.ImportMode.REPLACE_SAME_INDEX) {
                existingChapter.setTitle(chunk.getTitle());
                existingChapter.setWordCount(chunk.getWordCount());
                existingChapter.setUpdateTime(now);
                applyVipOption(existingChapter, options);
                chapterService.updateById(existingChapter);
                saveOrUpdateContent(existingChapter.getId(), chunk.getText());
                replaced++;
            } else if (existingChapter != null && options.getImportMode() == NovelImportOptions.ImportMode.APPEND) {
                targetIndex = ++maxIndex;
                NovelChapter chapter = buildChapter(novel.getId(), targetIndex, chunk, now, options);
                chapterService.save(chapter);
                saveOrUpdateContent(chapter.getId(), chunk.getText());
                inserted++;
            } else {
                NovelChapter chapter = existingChapter;
                if (chapter == null) {
                    chapter = buildChapter(novel.getId(), targetIndex, chunk, now, options);
                    chapterService.save(chapter);
                    inserted++;
                } else {
                    chapter.setTitle(chunk.getTitle());
                    chapter.setWordCount(chunk.getWordCount());
                    chapter.setUpdateTime(now);
                    applyVipOption(chapter, options);
                    chapterService.updateById(chapter);
                    replaced++;
                }
                saveOrUpdateContent(chapter.getId(), chunk.getText());
            }
            if (targetIndex > maxIndex) {
                maxIndex = targetIndex;
            }
        }

        refreshNovelStats(novel.getId());

        return NovelImportResult.builder()
                .novelId(novel.getId())
                .totalParsed(chunks.size())
                .inserted(inserted)
                .replaced(replaced)
                .cleared(cleared)
                .rawPath(rawPath)
                .build();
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

    private void saveOrUpdateContent(Long chapterId, String text) {
        Optional<NovelChapterContent> existing = chapterContentService.findByChapterId(chapterId);
        NovelChapterContent content = existing.orElseGet(NovelChapterContent::new);
        content.setChapterId(chapterId);
        content.setContentText(text);
        if (content.getId() == null) {
            chapterContentService.save(content);
        } else {
            chapterContentService.updateById(content);
        }
    }

    private NovelChapter buildChapter(Long novelId, int index, ChapterChunk chunk, LocalDateTime now, NovelImportOptions options) {
        NovelChapter chapter = new NovelChapter();
        chapter.setNovelId(novelId);
        chapter.setChapterIndex(index);
        chapter.setTitle(chunk.getTitle());
        chapter.setIsVip(resolveVipValue(options));
        chapter.setWordCount(chunk.getWordCount());
        chapter.setPublishTime(now);
        return chapter;
    }

    private void applyVipOption(NovelChapter chapter, NovelImportOptions options) {
        if (chapter == null || options == null || options.getIsVip() == null) {
            return;
        }
        chapter.setIsVip(options.getIsVip() ? 1 : 0);
    }

    private Integer resolveVipValue(NovelImportOptions options) {
        if (options == null || options.getIsVip() == null) {
            return 0;
        }
        return options.getIsVip() ? 1 : 0;
    }

    private int resolveStartIndex(NovelImportOptions options) {
        if (options == null || options.getStartIndex() == null || options.getStartIndex() < 1) {
            return 1;
        }
        return options.getStartIndex();
    }

    private String readText(MultipartFile file, NovelImportOptions options) {
        String ext = getExt(file.getOriginalFilename());
        if ("txt".equals(ext)) {
            return readTextFile(file, resolveEncoding(options));
        }
        if ("zip".equals(ext) || "epub".equals(ext)) {
            return readTextFromArchive(file, resolveEncoding(options));
        }
        throw new IllegalArgumentException("暂不支持的小说格式: " + ext);
    }

    private String readTextFile(MultipartFile file, Charset charset) {
        try {
            byte[] bytes = file.getBytes();
            return new String(bytes, charset);
        } catch (IOException e) {
            throw new IllegalStateException("读取小说文件失败", e);
        }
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

    private String readTextFromArchive(MultipartFile file, Charset charset) {
        List<ArchiveEntry> entries = new ArrayList<>();
        try (ZipInputStream zis = new ZipInputStream(file.getInputStream())) {
            ZipEntry entry;
            while ((entry = zis.getNextEntry()) != null) {
                if (entry.isDirectory()) {
                    continue;
                }
                String name = entry.getName();
                String ext = getExt(name);
                if (!isTextEntry(ext)) {
                    continue;
                }
                String raw = readZipEntry(zis, charset);
                String content = isHtmlEntry(ext) ? stripHtml(raw) : raw;
                if (StringUtils.hasText(content)) {
                    entries.add(new ArchiveEntry(name, content));
                }
            }
        } catch (IOException e) {
            throw new IllegalStateException("读取压缩包失败", e);
        }
        if (entries.isEmpty()) {
            throw new IllegalArgumentException("压缩包内未找到可解析文本");
        }
        entries.sort(Comparator.comparing(ArchiveEntry::getName));
        return entries.stream()
                .map(ArchiveEntry::getContent)
                .collect(Collectors.joining("\n\n"));
    }

    private String readZipEntry(ZipInputStream zis, Charset charset) throws IOException {
        ByteArrayOutputStream outputStream = new ByteArrayOutputStream();
        byte[] buffer = new byte[4096];
        int len;
        while ((len = zis.read(buffer)) > 0) {
            outputStream.write(buffer, 0, len);
        }
        return new String(outputStream.toByteArray(), charset);
    }

    private boolean isTextEntry(String ext) {
        return "txt".equals(ext) || "html".equals(ext) || "htm".equals(ext) || "xhtml".equals(ext);
    }

    private boolean isHtmlEntry(String ext) {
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

    private List<ChapterChunk> splitChapters(String text, String pattern) {
        List<ChapterChunk> chapters = new ArrayList<>();
        if (!StringUtils.hasText(text)) {
            return chapters;
        }
        java.util.regex.Pattern p = java.util.regex.Pattern.compile(pattern, java.util.regex.Pattern.MULTILINE);
        java.util.regex.Matcher m = p.matcher(text);
        List<Integer> starts = new ArrayList<>();
        List<String> titles = new ArrayList<>();
        while (m.find()) {
            starts.add(m.start());
            titles.add(m.group().trim());
        }
        if (starts.isEmpty()) {
            chapters.add(new ChapterChunk(1, "第1章", text.trim(), countWords(text)));
            return chapters;
        }
        for (int i = 0; i < starts.size(); i++) {
            int start = starts.get(i);
            int end = (i + 1 < starts.size()) ? starts.get(i + 1) : text.length();
            String title = titles.get(i);
            String body = text.substring(start, end).trim();
            chapters.add(new ChapterChunk(i + 1, title, body, countWords(body)));
        }
        return chapters;
    }

    @Override
    @Transactional
    public NovelImportResult importEpubVolume(Long novelId, Long volumeId, MultipartFile epubFile) {
        if (novelId == null) {
            throw new IllegalArgumentException("缺少小说ID");
        }
        if (epubFile == null || epubFile.isEmpty()) {
            throw new IllegalArgumentException("上传文件为空");
        }
        Novel novel = novelService.getById(novelId);
        if (novel == null) {
            throw new IllegalArgumentException("小说不存在");
        }
        ensureNovelContentConsistency(novel);

        NovelVolume volume = volumeId == null ? null : volumeService.getById(volumeId);
        if (volume == null) {
            volume = new NovelVolume();
            volume.setNovelId(novelId);
            volume.setVolumeIndex(volumeService.nextVolumeIndex(novelId));
        } else if (!novelId.equals(volume.getNovelId())) {
            throw new IllegalArgumentException("卷不属于当前小说");
        }
        volumeService.saveOrUpdate(volume);

        try {
            storageService.deleteNovelVolumeAssets(novelId, volume.getId());
            storageService.saveNovelVolumeRaw(epubFile, novelId, volume.getId(), "book");
            Path extractRoot = storageService.ensureNovelVolumeExtractDir(novelId, volume.getId());
            unzip(epubFile, extractRoot);

            EpubPackage pkg = parseEpubPackage(extractRoot);
            List<TocItem> tocItems = parseNcx(extractRoot.resolve(pkg.ncxPath));
            if (tocItems.isEmpty()) {
                throw new IllegalArgumentException("未解析到目录");
            }

            List<NovelChapter> oldChapters = chapterService.listByVolume(novelId, volume.getId());
            List<Long> oldIds = oldChapters.stream().map(NovelChapter::getId).collect(Collectors.toList());
            if (!oldIds.isEmpty()) {
                chapterContentService.removeByChapterIds(oldIds);
                this.chapterService.removeByIds(oldIds);
            }

            int maxChapterIndex = chapterService.listByNovel(novelId).stream()
                    .map(NovelChapter::getChapterIndex)
                    .filter(Objects::nonNull)
                    .max(Integer::compareTo)
                    .orElse(0);
            int index = maxChapterIndex + 1;
            LocalDateTime now = LocalDateTime.now();
            for (TocItem item : tocItems) {
                NovelChapter chapter = new NovelChapter();
                chapter.setNovelId(novelId);
                chapter.setVolumeId(volume.getId());
                chapter.setChapterIndex(index++);
                chapter.setTitle(item.title);
                chapter.setIsVip(0);
                chapter.setWordCount(0L);
                chapter.setPublishTime(now);
                chapter.setChapterKind(resolveChapterKind(item));
                chapterService.save(chapter);

                NovelChapterContent content = new NovelChapterContent();
                content.setChapterId(chapter.getId());
                content.setRenderType("EPUB_HTML");
                content.setResourcePath(joinPath(pkg.contentRoot, removeFragment(item.src)));
                content.setContentText("");
                chapterContentService.save(content);
            }

            volume.setTitle(StringUtils.hasText(pkg.title) ? pkg.title : novel.getTitle());
            volume.setTotalChapters(tocItems.size());
            volume.setContentRoot(pkg.contentRoot);
            volume.setCoverRelPath(pkg.coverRelPath);
            volume.setCoverUrl("/portal/novels/" + novelId + "/volumes/" + volume.getId() + "/res/" + pkg.coverRelPath);
            volume.setExtractRootPath(extractRoot.toString());
            volumeService.updateById(volume);

            List<NovelChapter> all = chapterService.listByNovel(novelId);
            novel.setTotalChapters(all.size());
            if (!all.isEmpty()) {
                NovelChapter latest = all.get(all.size() - 1);
                novel.setLatestChapterId(latest.getId());
                novel.setLatestChapterTitle(latest.getTitle());
                novel.setLatestUpdateTime(now);
            }
            novelService.updateById(novel);

            return NovelImportResult.builder()
                    .novelId(novelId)
                    .totalParsed(tocItems.size())
                    .inserted(tocItems.size())
                    .replaced(0)
                    .cleared(oldIds.size())
                    .rawPath(volume.getExtractRootPath())
                    .build();
        } catch (IOException e) {
            throw new IllegalStateException("导入EPUB失败", e);
        }
    }

    private void unzip(MultipartFile file, Path extractRoot) throws IOException {
        try (ZipInputStream zis = new ZipInputStream(file.getInputStream())) {
            ZipEntry entry;
            while ((entry = zis.getNextEntry()) != null) {
                if (entry.isDirectory()) {
                    continue;
                }
                Path target = extractRoot.resolve(entry.getName()).normalize();
                if (!target.startsWith(extractRoot)) {
                    throw new IllegalArgumentException("EPUB路径非法");
                }
                Files.createDirectories(target.getParent());
                byte[] data = readZipEntryBytes(zis);
                Files.write(target, data, StandardOpenOption.CREATE, StandardOpenOption.TRUNCATE_EXISTING);
            }
        }
    }

    private byte[] readZipEntryBytes(ZipInputStream zis) throws IOException {
        ByteArrayOutputStream outputStream = new ByteArrayOutputStream();
        byte[] buffer = new byte[4096];
        int len;
        while ((len = zis.read(buffer)) > 0) {
            outputStream.write(buffer, 0, len);
        }
        return outputStream.toByteArray();
    }

    private EpubPackage parseEpubPackage(Path extractRoot) throws IOException {
        Path containerPath = extractRoot.resolve("META-INF/container.xml");
        Document container = parseXml(Files.readAllBytes(containerPath), false);
        NodeList rootfiles = container.getElementsByTagName("rootfile");
        if (rootfiles.getLength() == 0) {
            throw new IllegalArgumentException("未找到OPF");
        }
        Element rootFile = (Element) rootfiles.item(0);
        String opfPath = rootFile.getAttribute("full-path");
        Path opfFile = extractRoot.resolve(opfPath).normalize();
        String opfText = new String(Files.readAllBytes(opfFile), StandardCharsets.UTF_8);
        if (opfText.startsWith("﻿")) {
            opfText = opfText.substring(1);
        }
        opfText = opfText.replace(" mlns=\"http://www.idpf.org/2007/opf\"", " xmlns=\"http://www.idpf.org/2007/opf\"");
        Document opf = parseXml(opfText.getBytes(StandardCharsets.UTF_8), true);

        String title = textByTag(opf, "dc:title");
        String coverId = findCoverId(opf);
        java.util.Map<String, String> manifest = parseManifest(opf);
        String coverHref = manifest.get(coverId);
        String ncxHref = findNcxHref(opf, manifest);

        String opfDir = "";
        int idx = opfPath.lastIndexOf('/');
        if (idx >= 0) {
            opfDir = opfPath.substring(0, idx + 1);
        }
        String contentRoot = opfDir;
        String coverRelPath = StringUtils.hasText(coverHref) ? joinPath(opfDir, coverHref) : "";
        String ncxPath = joinPath(opfDir, ncxHref);
        return new EpubPackage(title, contentRoot, coverRelPath, ncxPath);
    }

    private List<TocItem> parseNcx(Path ncxPath) throws IOException {
        Document doc = parseXml(Files.readAllBytes(ncxPath), false);
        NodeList navPoints = doc.getElementsByTagName("navPoint");
        List<TocItem> result = new ArrayList<>();
        for (int i = 0; i < navPoints.getLength(); i++) {
            Element navPoint = (Element) navPoints.item(i);
            NodeList labels = navPoint.getElementsByTagName("text");
            NodeList contents = navPoint.getElementsByTagName("content");
            if (contents.getLength() == 0) {
                continue;
            }
            String title = labels.getLength() > 0 ? labels.item(0).getTextContent().trim() : ("章节" + (i + 1));
            String src = ((Element) contents.item(0)).getAttribute("src");
            if (StringUtils.hasText(src)) {
                result.add(new TocItem(title, src));
            }
        }
        return result;
    }

    private Document parseXml(byte[] bytes, boolean namespaceAware) {
        try {
            DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
            factory.setNamespaceAware(namespaceAware);
            return factory.newDocumentBuilder().parse(new ByteArrayInputStream(bytes));
        } catch (Exception e) {
            throw new IllegalArgumentException("XML解析失败", e);
        }
    }

    private String textByTag(Document doc, String tagName) {
        NodeList list = doc.getElementsByTagName(tagName);
        if (list.getLength() == 0) {
            return "";
        }
        return list.item(0).getTextContent().trim();
    }

    private String findCoverId(Document opf) {
        NodeList metas = opf.getElementsByTagName("meta");
        for (int i = 0; i < metas.getLength(); i++) {
            Element meta = (Element) metas.item(i);
            if ("cover".equals(meta.getAttribute("name"))) {
                return meta.getAttribute("content");
            }
        }
        return "";
    }

    private java.util.Map<String, String> parseManifest(Document opf) {
        java.util.Map<String, String> map = new HashMap<>();
        NodeList items = opf.getElementsByTagName("item");
        for (int i = 0; i < items.getLength(); i++) {
            Element item = (Element) items.item(i);
            map.put(item.getAttribute("id"), item.getAttribute("href"));
        }
        return map;
    }

    private String findNcxHref(Document opf, java.util.Map<String, String> manifest) {
        NodeList spines = opf.getElementsByTagName("spine");
        if (spines.getLength() > 0) {
            Element spine = (Element) spines.item(0);
            String toc = spine.getAttribute("toc");
            if (StringUtils.hasText(toc) && manifest.containsKey(toc)) {
                return manifest.get(toc);
            }
        }
        for (java.util.Map.Entry<String, String> entry : manifest.entrySet()) {
            if (entry.getValue() != null && entry.getValue().toLowerCase(Locale.ROOT).endsWith(".ncx")) {
                return entry.getValue();
            }
        }
        throw new IllegalArgumentException("未找到NCX目录");
    }

    private String removeFragment(String src) {
        if (!StringUtils.hasText(src)) {
            return src;
        }
        int idx = src.indexOf('#');
        return idx >= 0 ? src.substring(0, idx) : src;
    }

    private String joinPath(String prefix, String rel) {
        String a = StringUtils.hasText(prefix) ? prefix : "";
        String b = StringUtils.hasText(rel) ? rel : "";
        if (a.startsWith("/")) {
            a = a.substring(1);
        }
        if (b.startsWith("/")) {
            b = b.substring(1);
        }
        if (!a.isEmpty() && !a.endsWith("/")) {
            a = a + "/";
        }
        return (a + b).replaceAll("/+", "/");
    }

    private String resolveChapterKind(TocItem item) {
        String title = item.title == null ? "" : item.title.trim();
        String path = removeFragment(item.src);
        if ("封面".equals(title) || "coverpage.html".equalsIgnoreCase(path)) {
            return "COVER";
        }
        if ("彩插".equals(title)) {
            return "ILLUSTRATION";
        }
        return "NORMAL";
    }

    private long countWords(String text) {
        if (!StringUtils.hasText(text)) {
            return 0;
        }
        String normalized = text.replaceAll("\\s+", "");
        return normalized.length();
    }

    private String getExt(String name) {
        if (name == null) {
            return "";
        }
        int i = name.lastIndexOf('.') + 1;
        if (i <= 0 || i >= name.length()) {
            return "";
        }
        return name.substring(i).toLowerCase(Locale.ROOT);
    }

    private static class EpubPackage {
        private final String title;
        private final String contentRoot;
        private final String coverRelPath;
        private final String ncxPath;

        private EpubPackage(String title, String contentRoot, String coverRelPath, String ncxPath) {
            this.title = title;
            this.contentRoot = contentRoot;
            this.coverRelPath = coverRelPath;
            this.ncxPath = ncxPath;
        }
    }

    private static class TocItem {
        private final String title;
        private final String src;

        private TocItem(String title, String src) {
            this.title = title;
            this.src = src;
        }
    }

    private static class ArchiveEntry {
        private final String name;
        private final String content;

        private ArchiveEntry(String name, String content) {
            this.name = name;
            this.content = content;
        }

        public String getName() {
            return name;
        }

        public String getContent() {
            return content;
        }
    }
}
