package com.acgn.service.impl.novel;

import com.acgn.common.ContentType;
import com.acgn.entity.Content;
import com.acgn.entity.ContentStats;
import com.acgn.entity.Novel;
import com.acgn.entity.NovelChapter;
import com.acgn.entity.NovelChapterContent;
import com.acgn.entity.NovelVolume;
import com.acgn.mapper.NovelVolumeMapper;
import com.acgn.service.cache.ContentCacheInvalidationService;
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
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.Map;
import java.util.Objects;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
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
    private final ContentCacheInvalidationService contentCacheInvalidationService;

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
        Long novelId = novel.getId();
        Long requestedVolumeId = normalizeVolumeId(options == null ? null : options.getVolumeId());
        if (requestedVolumeId == null) {
            throw new IllegalArgumentException("上传文件前必须先创建卷");
        }
        NovelVolume volume = novelVolumeMapper.selectById(requestedVolumeId);
        if (volume == null || !novelId.equals(volume.getNovelId())) {
            throw new IllegalArgumentException("卷不存在或不属于该小说");
        }
        Long volumeId = volume.getId();

        String rawPath;
        try {
            rawPath = storageService.saveNovelRaw(file, novelId, file.getOriginalFilename());
        } catch (IOException e) {
            throw new IllegalStateException("原始文件保存失败", e);
        }

        String content = readText(file, options);
        List<ChapterChunk> chunks = splitChapters(content, options.resolvedPattern());
        if (chunks.isEmpty()) {
            throw new IllegalArgumentException("未解析到章节内容");
        }

        ImportStats stats = rewriteChapters(novelId, volumeId, chunks, RENDER_TYPE_TEXT, options);
        refreshNovelStats(novelId);
        notifyLatestNovelChapter(novelId, chunks);

        NovelImportResult result = new NovelImportResult();
        result.setNovelId(novelId);
        result.setVolumeId(volumeId);
        result.setInsertedCount(stats.inserted);
        result.setReplacedCount(stats.replaced);
        result.setClearedCount(stats.cleared);
        result.setErrorCount(0);
        result.setMessage("导入完成: " + rawPath);
        return result;
    }

    private NovelImportResult importArchiveText(MultipartFile file, Novel novel, NovelImportOptions options) {
        Long novelId = novel.getId();
        Long requestedVolumeId = normalizeVolumeId(options == null ? null : options.getVolumeId());
        if (requestedVolumeId == null) {
            throw new IllegalArgumentException("上传文件前必须先创建卷");
        }
        NovelVolume volume = novelVolumeMapper.selectById(requestedVolumeId);
        if (volume == null || !novelId.equals(volume.getNovelId())) {
            throw new IllegalArgumentException("卷不存在或不属于该小说");
        }
        Long volumeId = volume.getId();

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

        ImportStats stats = rewriteChapters(novelId, volumeId, chunks, RENDER_TYPE_TEXT, options);
        refreshNovelStats(novelId);
        notifyLatestNovelChapter(novelId, chunks);

        NovelImportResult result = new NovelImportResult();
        result.setNovelId(novelId);
        result.setVolumeId(volumeId);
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
        if (requestedVolumeId == null) {
            throw new IllegalArgumentException("上传文件前必须先创建卷");
        }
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
            List<TocItem> toc = parseToc(extractRoot, opf);
            if (toc.isEmpty()) {
                throw new IllegalArgumentException("未解析到EPUB目录");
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
            throw new IllegalStateException("EPUB导入失败", e);
        }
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
        int chapterInVolume = 0;
        for (TocItem item : toc) {
            String title = item.title == null ? "" : item.title.trim();
            if ("封面".equals(title)) {
                continue;
            }
            chapterInVolume++;
            NovelChapter chapter = new NovelChapter();
            chapter.setNovelId(novelId);
            chapter.setVolumeId(vid);
            Objects.requireNonNull(chapter.getVolumeId(), "EPUB导入场景下volumeId不能为空");
            chapter.setChapterInVolume(chapterInVolume);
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

    private ImportStats rewriteChapters(Long novelId, Long volumeId, List<ChapterChunk> chunks, String renderType, NovelImportOptions options) {
        List<NovelChapter> existing = chapterService.listByVolume(novelId, volumeId);
        List<Long> chapterIds = existing.stream().map(NovelChapter::getId).collect(Collectors.toList());
        int cleared = 0;
        if (!chapterIds.isEmpty()) {
            chapterContentService.removeByChapterIdsForce(chapterIds);
            chapterService.removeByIdsForce(chapterIds);
            cleared = chapterIds.size();
        }

        int inserted = 0;
        LocalDateTime now = LocalDateTime.now();
        int maxChapterIndex = chapterService.listByNovel(novelId).stream()
                .map(NovelChapter::getChapterIndex)
                .filter(Objects::nonNull)
                .mapToInt(Integer::intValue)
                .max()
                .orElse(0);
        int maxChapterInVolume = existing.stream()
                .map(NovelChapter::getChapterInVolume)
                .filter(Objects::nonNull)
                .mapToInt(Integer::intValue)
                .max()
                .orElse(0);
        int chapterIndexSeed = maxChapterIndex;
        int chapterInVolumeSeed = maxChapterInVolume;
        for (ChapterChunk chunk : chunks) {
            String chunkTitle = chunk.getTitle() == null ? "" : chunk.getTitle().trim();
            if ("封面".equals(chunkTitle)) {
                continue;
            }
            chapterIndexSeed++;
            chapterInVolumeSeed++;
            NovelChapter chapter = new NovelChapter();
            chapter.setNovelId(novelId);
            chapter.setVolumeId(volumeId);
            chapter.setChapterIndex(chapterIndexSeed);
            chapter.setChapterInVolume(chapterInVolumeSeed);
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
        Path containerPath = resolveInside(extractRoot, "META-INF/container.xml", "container.xml");
        String containerXml = EpubSanitizer.readFile(containerPath);
        Document doc = parseXml(containerXml.getBytes(StandardCharsets.UTF_8));
        NodeList roots = elementsByLocalName(doc, "rootfile");
        if (roots.getLength() == 0) {
            throw new IllegalArgumentException("container.xml缺少rootfile");
        }
        Element root = (Element) roots.item(0);
        return normalizeRel(root.getAttribute("full-path"));
    }

    private OpfData parseOpf(Path extractRoot, Path epubPath, String opfPath) throws IOException {
        resolveInside(extractRoot, opfPath, "OPF");
        String fixedOpf = readAndFixOpfFromEpub(epubPath, opfPath);
        Document doc = parseXml(fixedOpf.getBytes(StandardCharsets.UTF_8));

        String contentRoot = "";
        int idx = opfPath.lastIndexOf('/');
        if (idx >= 0) {
            contentRoot = ensureTrailingSlash(normalizeRel(opfPath.substring(0, idx)));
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
        if (StringUtils.hasText(ncxHref)) {
            data.ncxPath = joinRel(contentRoot, ncxHref);
            resolveInside(extractRoot, data.ncxPath, "NCX");
        }
        String coverHref = idToHref.get(coverId);
        data.coverRelPath = StringUtils.hasText(coverHref) ? joinRel(contentRoot, coverHref) : "";
        data.manifestPathById = idToHref;
        data.spineItemIds = parseSpineItemIds(doc);
        return data;
    }

    private List<String> parseSpineItemIds(Document doc) {
        List<String> ids = new ArrayList<>();
        NodeList itemRefs = elementsByLocalName(doc, "itemref");
        for (int i = 0; i < itemRefs.getLength(); i++) {
            Element itemRef = (Element) itemRefs.item(i);
            String idref = itemRef.getAttribute("idref");
            if (StringUtils.hasText(idref)) {
                ids.add(idref);
            }
        }
        return ids;
    }

    private List<TocItem> parseToc(Path extractRoot, OpfData opf) throws IOException {
        List<TocItem> fromNcx = new ArrayList<>();
        if (opf != null && StringUtils.hasText(opf.ncxPath)) {
            try {
                fromNcx = parseNcx(extractRoot, opf.ncxPath);
            } catch (Exception ex) {
                log.warn("NCX解析失败，回退Spine: {}", ex.getMessage());
            }
        }
        if (!fromNcx.isEmpty()) {
            return fromNcx;
        }
        return parseFromSpine(extractRoot, opf);
    }

    private List<TocItem> parseFromSpine(Path extractRoot, OpfData opf) throws IOException {
        List<TocItem> list = new ArrayList<>();
        if (opf == null || opf.manifestPathById == null || opf.spineItemIds == null) {
            return list;
        }
        LinkedHashSet<String> unique = new LinkedHashSet<>();
        for (String id : opf.spineItemIds) {
            String href = opf.manifestPathById.get(id);
            if (!StringUtils.hasText(href)) {
                continue;
            }
            String resourcePath = joinRel(opf.contentRoot, href);
            String lower = resourcePath.toLowerCase(Locale.ROOT);
            if (!(lower.endsWith(".xhtml") || lower.endsWith(".html") || lower.endsWith(".htm"))) {
                continue;
            }
            resolveInside(extractRoot, resourcePath, "Spine章节资源");
            unique.add(resourcePath);
        }
        int idx = 1;
        for (String path : unique) {
            TocItem item = new TocItem();
            item.title = "第" + idx + "章";
            item.resourcePath = path;
            list.add(item);
            idx++;
        }
        return list;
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
        String ncxXml = EpubSanitizer.readFile(ncxPath);
        Document doc = parseXml(ncxXml.getBytes(StandardCharsets.UTF_8));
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
        contentCacheInvalidationService.evictNovel(novelId);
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

    private String ensureTrailingSlash(String value) {
        if (!StringUtils.hasText(value)) {
            return "";
        }
        return value.endsWith("/") ? value : value + "/";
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
        private Map<String, String> manifestPathById;
        private List<String> spineItemIds;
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
