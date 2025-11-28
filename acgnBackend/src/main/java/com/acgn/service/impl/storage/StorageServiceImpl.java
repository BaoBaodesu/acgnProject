// src/main/java/com/acgn/service/storage/impl/StorageServiceImpl.java
package com.acgn.service.impl.storage;

import java.io.OutputStream;
import com.acgn.config.FileUploadProperties;
import com.acgn.entity.Comic;
import com.acgn.entity.ComicChapter;
import com.acgn.entity.ComicPage;
import com.acgn.entity.VideoEpisode;
import com.acgn.entity.VideoMedia;
import com.acgn.service.comic.ComicChapterService;
import com.acgn.service.comic.ComicPageService;
import com.acgn.service.comic.ComicService;
import com.acgn.service.storage.StorageService;
import com.acgn.service.storage.dto.ComicArchiveResult;
import com.acgn.service.storage.dto.ComicPageInfo;
import com.acgn.service.storage.dto.UploadStatus;
import com.acgn.service.video.VideoEpisodeService;
import com.acgn.service.video.VideoMediaService;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.util.CollectionUtils;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

import javax.annotation.PostConstruct;
import javax.annotation.PreDestroy;
import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import java.util.stream.StreamSupport;
import java.util.stream.Stream;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;

import com.github.junrar.Archive;
import com.github.junrar.exception.RarException;
import com.github.junrar.rarfile.FileHeader;
import org.apache.commons.compress.archivers.sevenz.SevenZArchiveEntry;
import org.apache.commons.compress.archivers.sevenz.SevenZFile;

@Slf4j
@Service
@RequiredArgsConstructor
public class StorageServiceImpl implements StorageService {

    private final FileUploadProperties props;
    private final VideoMediaService videoMediaService;
    private final VideoEpisodeService episodeService;
    private final ComicService comicService;
    private final ComicChapterService comicChapterService;
    private final ComicPageService comicPageService;

    private static final ObjectMapper OBJECT_MAPPER = new ObjectMapper();
    private static final List<String> SUPPORTED_IMAGE_EXTENSIONS = Arrays.asList("jpg", "jpeg", "png", "webp");
    private static final Pattern INVALID_FILENAME_CHARS = Pattern.compile("[\\\\/:*?\"<>|]+");
    private static final Pattern WHITESPACE_PATTERN = Pattern.compile("\\s+");

    private ExecutorService transcodeExecutor;
    private ExecutorService comicExecutor;

    @PostConstruct
    public void init() {
        transcodeExecutor = Executors.newFixedThreadPool(resolveThreadPoolSize(props.getTranscodeThreadPoolSize()));
        comicExecutor = Executors.newFixedThreadPool(resolveThreadPoolSize(props.getComicThreadPoolSize()));
    }

    @PreDestroy
    public void destroy() {
        shutdownExecutor(transcodeExecutor);
        shutdownExecutor(comicExecutor);
    }

    /* ==================== 封面保存 ==================== */
    @Override
    public String saveCover(MultipartFile file, String category,
                            Long contentId, String fileNameHint) throws IOException {
        if (file == null || file.isEmpty()) {
            throw new IllegalArgumentException("上传文件为空");
        }
        Path base = Paths.get(props.getCoverPath()).toAbsolutePath().normalize();
        Path dir = base.resolve(StringUtils.hasText(category) ? category : "default");
        Files.createDirectories(dir);

        String hint = StringUtils.hasText(fileNameHint) ? fileNameHint : "cover";
        String ext = getExt(file.getOriginalFilename());
        if (!StringUtils.hasText(ext)) ext = "jpg";
        String stamp = DateTimeFormatter.ofPattern("yyyyMMddHHmmss").format(LocalDateTime.now());
        String safe = stamp + "_" + hint.replaceAll("[\\\\/:*?\"<>|\\s]+", "_") + "." + ext;

        Path target = dir.resolve(safe);
        Files.copy(file.getInputStream(), target, StandardCopyOption.REPLACE_EXISTING);

        return normalizeUrl(props.getCoverAccessPath(), category, safe);
    }

    /* ==================== 视频保存 ==================== */
    @Override
    public String saveVideo(MultipartFile file, Long animeId, String animeTitle,
                            Integer episodeNo, String quality, Integer durationSeconds) throws IOException {
        if (file == null || file.isEmpty()) {
            throw new IllegalArgumentException("上传文件为空");
        }
        if (animeId == null) {
            throw new IllegalArgumentException("animeId 不能为空");
        }
        if (episodeNo == null || episodeNo < 1) episodeNo = 1;
        Integer normalizedDuration = (durationSeconds != null && durationSeconds > 0)
                ? durationSeconds
                : null;

        Path base = Paths.get(props.getVideoPath()).toAbsolutePath().normalize();
        Path dir = base.resolve(String.valueOf(animeId)).resolve("ep" + episodeNo);
        Files.createDirectories(dir);

        String orig = StringUtils.cleanPath(file.getOriginalFilename() == null ? "video.mp4" : file.getOriginalFilename());
        String ext = getExt(orig);
        if (!StringUtils.hasText(ext)) ext = "mp4";
        String stamp = DateTimeFormatter.ofPattern("yyyyMMddHHmmss").format(LocalDateTime.now());
        String safe = stamp + "_" + orig.replaceAll("[\\\\/:*?\"<>|\\s]+", "_");

        Path target = dir.resolve(safe);
        Files.copy(file.getInputStream(), target, StandardCopyOption.REPLACE_EXISTING);

        String url = normalizeUrl(props.getVideoAccessPath(), animeId, "ep" + episodeNo, safe);

        // 视频元信息与媒资写库
        Long sizeBytes = Files.size(target);
        MediaInfo sourceInfo = probeMedia(target);
        if (normalizedDuration == null && sourceInfo != null && sourceInfo.getDurationSeconds() != null) {
            normalizedDuration = sourceInfo.getDurationSeconds();
        }
        String codec = sourceInfo != null ? sourceInfo.getCodec() : null;
        Integer bitrateKbps = sourceInfo != null ? sourceInfo.getBitrateKbps() : null;
        String q = StringUtils.hasText(quality) ? quality : guessQualityByName(safe);
        if (StringUtils.hasText(q)) {
            q = q.toUpperCase(Locale.ROOT);
        }

        Long episodeId = episodeService.lambdaQuery()
                .eq(VideoEpisode::getContentId, animeId)
                .eq(VideoEpisode::getEpNo, episodeNo)
                .oneOpt().map(VideoEpisode::getId).orElse(null);

        VideoMedia m = new VideoMedia();
        m.setContentId(animeId);
        m.setEpisodeId(episodeId);
        m.setQuality(q);
        m.setCodec(codec);
        m.setBitrateKbps(bitrateKbps);
        m.setUrl(url);
        m.setSizeBytes(sizeBytes);
        m.setStatus(1);
        videoMediaService.save(m);

        videoMediaService.lambdaUpdate()
                .set(VideoMedia::getStatus, 0)
                .eq(VideoMedia::getContentId, animeId)
                .eq(VideoMedia::getEpisodeId, episodeId)
                .eq(VideoMedia::getQuality, q)
                .ne(VideoMedia::getId, m.getId())
                .update();

        if (episodeId != null && normalizedDuration != null) {
            episodeService.lambdaUpdate()
                    .set(VideoEpisode::getDurationSeconds, normalizedDuration)
                    .eq(VideoEpisode::getId, episodeId)
                    .update();
        }

        String baseName = safe;
        int dot = safe.lastIndexOf('.');
        if (dot > 0) {
            baseName = safe.substring(0, dot);
        }
        final Integer asyncDuration = normalizedDuration;
        final String asyncCodec = codec;
        final Integer asyncBitrate = bitrateKbps;
        final Integer sourceHeight = sourceInfo != null ? sourceInfo.getHeight() : null;
        scheduleTranscodeVariants(target, dir, baseName, animeId, episodeId, episodeNo,
                asyncDuration, asyncCodec, asyncBitrate, q, sourceHeight);
        return url;
    }

    /* ==================== 漫画存储 ==================== */

    @Override
    public CompletableFuture<ComicArchiveResult> storeComicArchive(MultipartFile archive,
                                                                   Long contentId,
                                                                   Integer chapterNo,
                                                                   Long chapterId,
                                                                   String comicTitle,
                                                                   String chapterTitle) throws IOException {
        return processComicArchive(archive, contentId, chapterNo, chapterId, comicTitle, chapterTitle, false);
    }

    @Override
    public CompletableFuture<ComicArchiveResult> overwriteComicArchive(MultipartFile archive,
                                                                       Long contentId,
                                                                       Integer chapterNo,
                                                                       Long chapterId,
                                                                       String comicTitle,
                                                                       String chapterTitle) throws IOException {
        return processComicArchive(archive, contentId, chapterNo, chapterId, comicTitle, chapterTitle, true);
    }

    @Override
    public ComicArchiveResult rearrangeComicPages(Long contentId,
                                                  Integer chapterNo,
                                                  Long chapterId,
                                                  List<Long> orderedPageIds,
                                                  String comicTitle,
                                                  String chapterTitle) throws IOException {
        if (contentId == null || chapterId == null) {
            throw new IllegalArgumentException("contentId 和 chapterId 不能为空");
        }
        Path chapterDir = resolveComicChapterDir(contentId, chapterNo, chapterId);
        if (!Files.exists(chapterDir) || !Files.isDirectory(chapterDir)) {
            throw new NoSuchFileException("章节目录不存在: " + chapterDir);
        }

        List<ComicPage> existingPages = comicPageService.lambdaQuery()
                .eq(ComicPage::getChapterId, chapterId)
                .list();

        if (CollectionUtils.isEmpty(existingPages)) {
            try (Stream<Path> stream = Files.list(chapterDir)) {
                boolean hasFile = stream.anyMatch(Files::isRegularFile);
                if (!hasFile) {
                    return ComicArchiveResult.builder()
                            .status(UploadStatus.REORDERED)
                            .contentId(contentId)
                            .chapterId(chapterId)
                            .chapterNo(chapterNo)
                            .directory(chapterDir.toString())
                            .progress(100)
                            .pageCount(0)
                            .totalSizeBytes(0L)
                            .pages(new ArrayList<>())
                            .build();
                }
            }
        }

        Map<Long, ComicPage> pageById = existingPages.stream()
                .collect(Collectors.toMap(ComicPage::getId, page -> page));

        List<Long> order;
        if (CollectionUtils.isEmpty(orderedPageIds)) {
            order = existingPages.stream()
                    .sorted(Comparator.comparing(ComicPage::getPageNo, Comparator.nullsLast(Integer::compareTo)))
                    .map(ComicPage::getId)
                    .collect(Collectors.toList());
        } else {
            order = new ArrayList<>(orderedPageIds);
        }

        if (order.size() != pageById.size()) {
            throw new IllegalArgumentException("新的页面顺序数量与现有页面数量不一致");
        }

        List<ComicPage> orderedPages = new ArrayList<>(order.size());
        for (Long pageId : order) {
            ComicPage page = pageById.get(pageId);
            if (page == null) {
                throw new IllegalArgumentException("页面不存在: " + pageId);
            }
            orderedPages.add(page);
        }

        Map<Long, Path> pageFileMap = new LinkedHashMap<>();
        for (ComicPage page : orderedPages) {
            String fileName = extractFileNameFromUrl(page.getImageUrl());
            Path filePath = chapterDir.resolve(fileName);
            if (!Files.exists(filePath)) {
                throw new NoSuchFileException("页面文件不存在: " + filePath);
            }
            pageFileMap.put(page.getId(), filePath);
        }

        List<PendingComicPage> pendingPages = new ArrayList<>();
        for (Long pageId : order) {
            Path original = pageFileMap.get(pageId);
            String ext = getExt(original.getFileName().toString());
            Path temp = chapterDir.resolve("." + UUID.randomUUID() + ".tmp");
            Files.move(original, temp, StandardCopyOption.REPLACE_EXISTING);
            pendingPages.add(new PendingComicPage(pageId, temp, ext));
        }

        String sanitizedTitle = sanitizeForFileName(comicTitle, "comic");
        String sanitizedChapter = sanitizeForFileName(chapterTitle,
                chapterNo != null ? String.valueOf(chapterNo) : "chapter");
        String chapterSegment = resolveChapterSegment(chapterNo, chapterId);

        List<ComicPageInfo> infos = new ArrayList<>();
        List<ComicPage> updates = new ArrayList<>();
        long totalSize = 0L;
        int index = 1;
        for (PendingComicPage page : pendingPages) {
            int pageNumber = index++;
            String newName = buildComicPageName(sanitizedTitle, sanitizedChapter, pageNumber, page.getExtension());
            Path target = chapterDir.resolve(newName);
            Files.move(page.getTempPath(), target, StandardCopyOption.REPLACE_EXISTING);
            long size = Files.size(target);
            totalSize += size;
            String url = normalizeUrl(props.getComicAccessPath(), contentId, chapterSegment, newName);
            ComicPageInfo info = buildPageInfo(target, url, pageNumber, size);
            infos.add(info);

            ComicPage update = new ComicPage();
            update.setId(page.getPageId());
            update.setPageNo(pageNumber);
            update.setImageUrl(url);
            update.setSizeBytes(size);
            update.setWidth(info.getWidth());
            update.setHeight(info.getHeight());
            updates.add(update);
        }

        if (!updates.isEmpty()) {
            comicPageService.updateBatchById(updates);
        }
        synchronizeChapterStats(contentId, chapterId, infos.size());

        return ComicArchiveResult.builder()
                .status(UploadStatus.REORDERED)
                .contentId(contentId)
                .chapterId(chapterId)
                .chapterNo(chapterNo)
                .directory(chapterDir.toString())
                .pageCount(infos.size())
                .totalSizeBytes(totalSize)
                .progress(100)
                .pages(infos)
                .build();
    }

    @Override
    public boolean deleteComicAssets(Long contentId, Integer chapterNo, Long chapterId) throws IOException {
        if (contentId == null) {
            return false;
        }
        Path chapterDir = resolveComicChapterDir(contentId, chapterNo, chapterId);
        boolean deleted = false;
        if (Files.exists(chapterDir)) {
            deleteDirectoryRecursively(chapterDir);
            deleted = true;
        }
        if (chapterId != null) {
            try {
                comicPageService.removeByChapter(chapterId);
            } catch (Exception ex) {
                log.warn("清理章节页面失败: contentId={}, chapterId={}", contentId, chapterId, ex);
            }
        }
        synchronizeChapterStats(contentId, chapterId, 0);
        return deleted;
    }

    @Override
    public String saveNovelRaw(MultipartFile file, Long novelId, String fileNameHint) throws IOException {
        if (file == null || file.isEmpty()) {
            throw new IllegalArgumentException("上传文件为空");
        }
        if (novelId == null) {
            throw new IllegalArgumentException("缺少小说ID");
        }
        Path base = Paths.get(props.getNovelRawPath()).toAbsolutePath().normalize();
        Path dir = base.resolve(String.valueOf(novelId));
        Files.createDirectories(dir);

        String ext = getExt(file.getOriginalFilename());
        if (!StringUtils.hasText(ext)) {
            ext = "txt";
        }
        String safeName = StringUtils.hasText(fileNameHint) ? fileNameHint : "novel";
        safeName = INVALID_FILENAME_CHARS.matcher(safeName).replaceAll("_");
        String stamp = DateTimeFormatter.ofPattern("yyyyMMddHHmmss").format(LocalDateTime.now());
        String filename = stamp + "_" + safeName + "." + ext;

        Path target = dir.resolve(filename);
        Files.copy(file.getInputStream(), target, StandardCopyOption.REPLACE_EXISTING);

        return Paths.get("novel", "raw", String.valueOf(novelId), filename).toString().replace("\\", "/");
    }

    private CompletableFuture<ComicArchiveResult> processComicArchive(MultipartFile archive,
                                                                      Long contentId,
                                                                      Integer chapterNo,
                                                                      Long chapterId,
                                                                      String comicTitle,
                                                                      String chapterTitle,
                                                                      boolean overwrite) throws IOException {
        if (archive == null || archive.isEmpty()) {
            throw new IllegalArgumentException("上传文件为空");
        }
        if (contentId == null || chapterId == null) {
            throw new IllegalArgumentException("contentId 和 chapterId 不能为空");
        }

        ExecutorService executor = ensureComicExecutor();
        Path chapterDir = resolveComicChapterDir(contentId, chapterNo, chapterId);
        Path parent = chapterDir.getParent();
        if (parent != null) {
            Files.createDirectories(parent);
        }

        if (!overwrite && Files.exists(chapterDir) && directoryHasFiles(chapterDir)) {
            throw new FileAlreadyExistsException("章节目录已存在: " + chapterDir);
        }

        String suffix = determineArchiveSuffix(archive);
        Path tempArchive = Files.createTempFile("comic_" + contentId + "_" + chapterId + "_", suffix);
        try (InputStream in = archive.getInputStream()) {
            Files.copy(in, tempArchive, StandardCopyOption.REPLACE_EXISTING);
        }

        CompletableFuture<ComicArchiveResult> future = new CompletableFuture<>();
        executor.submit(() -> {
            try {
                ComicArchiveResult result = extractComicArchive(tempArchive, chapterDir, contentId, chapterNo, chapterId,
                        comicTitle, chapterTitle, overwrite);
                persistComicArchiveResult(contentId, chapterId, result);
                future.complete(result);
            } catch (Exception e) {
                log.error("漫画压缩包处理失败: contentId={}, chapterId={}", contentId, chapterId, e);
                persistFailure(contentId, chapterId);
                ComicArchiveResult failed = ComicArchiveResult.builder()
                        .status(UploadStatus.FAILED)
                        .contentId(contentId)
                        .chapterId(chapterId)
                        .chapterNo(chapterNo)
                        .directory(chapterDir.toString())
                        .progress(0)
                        .pageCount(0)
                        .totalSizeBytes(0L)
                        .pages(new ArrayList<>())
                        .build();
                future.complete(failed);
            } finally {
                try {
                    Files.deleteIfExists(tempArchive);
                } catch (IOException ex) {
                    log.warn("清理漫画临时压缩包失败: {}", tempArchive, ex);
                }
            }
        });
        return future;
    }

    private ComicArchiveResult extractComicArchive(Path archiveFile,
                                                   Path chapterDir,
                                                   Long contentId,
                                                   Integer chapterNo,
                                                   Long chapterId,
                                                   String comicTitle,
                                                   String chapterTitle,
                                                   boolean overwrite) throws IOException {
        if (Files.exists(chapterDir)) {
            deleteDirectoryRecursively(chapterDir);
        }
        Files.createDirectories(chapterDir);

        String sanitizedTitle = sanitizeForFileName(comicTitle, "comic");
        String sanitizedChapter = sanitizeForFileName(chapterTitle,
                chapterNo != null ? String.valueOf(chapterNo) : "chapter");
        String chapterSegment = resolveChapterSegment(chapterNo, chapterId);

        ArchiveExtractionResult extraction = extractArchiveImages(archiveFile, chapterDir, sanitizedTitle, sanitizedChapter,
                chapterSegment, contentId);

        if (extraction.pages().isEmpty()) {
            log.warn("压缩包不包含有效的图片文件: {}", archiveFile);
            deleteDirectoryRecursively(chapterDir);
            return ComicArchiveResult.builder()
                    .status(UploadStatus.FAILED)
                    .contentId(contentId)
                    .chapterId(chapterId)
                    .chapterNo(chapterNo)
                    .directory(chapterDir.toString())
                    .progress(0)
                    .pageCount(0)
                    .totalSizeBytes(0L)
                    .overwritten(overwrite)
                    .pages(new ArrayList<>())
                    .build();
        }

        return ComicArchiveResult.builder()
                .status(UploadStatus.COMPLETED)
                .contentId(contentId)
                .chapterId(chapterId)
                .chapterNo(chapterNo)
                .pageCount(extraction.pages().size())
                .totalSizeBytes(extraction.totalBytes())
                .directory(chapterDir.toString())
                .overwritten(overwrite)
                .progress(100)
                .pages(extraction.pages())
                .build();
    }

    private void persistComicArchiveResult(Long contentId, Long chapterId, ComicArchiveResult result) {
        if (result == null) {
            return;
        }
        List<ComicPageInfo> pages = result.getPages();
        if (chapterId != null) {
            if (!CollectionUtils.isEmpty(pages)) {
                List<ComicPage> entities = pages.stream()
                        .map(info -> {
                            ComicPage page = new ComicPage();
                            page.setChapterId(chapterId);
                            page.setPageNo(info.getPageNumber());
                            page.setImageUrl(info.getUrl());
                            page.setSizeBytes(info.getSizeBytes());
                            page.setWidth(info.getWidth());
                            page.setHeight(info.getHeight());
                            return page;
                        })
                        .collect(Collectors.toList());
                comicPageService.replacePages(chapterId, entities);
            } else {
                comicPageService.removeByChapter(chapterId);
            }
        }
        synchronizeChapterStats(contentId, chapterId);
    }

    private void persistFailure(Long contentId, Long chapterId) {
        if (chapterId != null) {
            comicPageService.removeByChapter(chapterId);
        }
        synchronizeChapterStats(contentId, chapterId);
    }

    private void synchronizeChapterStats(Long contentId, Long chapterId) {
        if (chapterId != null) {
            long actualCount = comicPageService.lambdaQuery()
                    .eq(ComicPage::getChapterId, chapterId)
                    .count();
            ComicChapter update = new ComicChapter();
            update.setId(chapterId);
            update.setPageCount((int) actualCount);
            comicChapterService.updateById(update);
        }
        updateComicTotalChapters(contentId);
    }

    private void synchronizeChapterStats(Long contentId, Long chapterId, int pageCount) {
        if (chapterId != null) {
            ComicChapter update = new ComicChapter();
            update.setId(chapterId);
            update.setPageCount(pageCount);
            comicChapterService.updateById(update);
        }
        updateComicTotalChapters(contentId);
    }

    private void updateComicTotalChapters(Long contentId) {
        if (contentId == null) {
            return;
        }
        long chapterCount = comicChapterService.lambdaQuery()
                .eq(ComicChapter::getContentId, contentId)
                .count();
        Comic update = new Comic();
        update.setId(contentId);
        update.setTotalChapters((int) chapterCount);
        comicService.updateById(update);
    }

    private String determineArchiveSuffix(MultipartFile archive) {
        String ext = archive != null ? getExt(archive.getOriginalFilename()) : "";
        if (!StringUtils.hasText(ext)) {
            return ".zip";
        }
        return "." + ext;
    }

    private ExecutorService ensureComicExecutor() {
        if (comicExecutor == null) {
            synchronized (this) {
                if (comicExecutor == null) {
                    comicExecutor = Executors.newFixedThreadPool(resolveThreadPoolSize(props.getComicThreadPoolSize()));
                }
            }
        }
        return comicExecutor;
    }

    private Path resolveComicChapterDir(Long contentId, Integer chapterNo, Long chapterId) {
        Path base = resolveComicBaseDir();
        String segment = resolveChapterSegment(chapterNo, chapterId);
        return base.resolve(String.valueOf(contentId)).resolve(segment).toAbsolutePath().normalize();
    }

    private Path resolveComicBaseDir() {
        String root = props.getComicPath();
        if (!StringUtils.hasText(root)) {
            throw new IllegalStateException("未配置漫画存储路径");
        }
        return Paths.get(root).toAbsolutePath().normalize();
    }

    private String resolveChapterSegment(Integer chapterNo, Long chapterId) {
        if (chapterNo != null) {
            return String.valueOf(chapterNo);
        }
        if (chapterId != null) {
            return String.valueOf(chapterId);
        }
        return "chapter";
    }

    private boolean directoryHasFiles(Path dir) throws IOException {
        if (!Files.exists(dir)) {
            return false;
        }
        try (Stream<Path> list = Files.list(dir)) {
            return list.findFirst().isPresent();
        }
    }

    private String extractFileNameFromUrl(String url) {
        if (!StringUtils.hasText(url)) {
            return "";
        }
        int idx = url.lastIndexOf('/');
        return idx >= 0 ? url.substring(idx + 1) : url;
    }

    private String buildComicPageName(String title, String chapter, int pageNumber, String ext) {
        String suffix = String.format("%03d", pageNumber);
        StringBuilder sb = new StringBuilder(title)
                .append('_')
                .append(chapter)
                .append('_')
                .append(suffix);
        if (StringUtils.hasText(ext)) {
            sb.append('.').append(ext);
        }
        return sb.toString();
    }

    private ComicPageInfo buildPageInfo(Path file, String url, int pageNumber, long sizeBytes) {
        Integer width = null;
        Integer height = null;
        try {
            BufferedImage image = ImageIO.read(file.toFile());
            if (image != null) {
                width = image.getWidth();
                height = image.getHeight();
            }
        } catch (IOException ex) {
            log.debug("读取漫画页面尺寸失败: {}", file, ex);
        }
        return new ComicPageInfo(pageNumber, file.getFileName().toString(), url, sizeBytes, width, height);
    }

    private static boolean isSupportedImage(String name) {
        return SUPPORTED_IMAGE_EXTENSIONS.contains(getExt(name));
    }

    private static String fileNameOf(ZipEntry entry) {
        String name = entry.getName();
        if (name == null) {
            return "";
        }
        int idx = Math.max(name.lastIndexOf('/'), name.lastIndexOf('\\'));
        if (idx >= 0 && idx + 1 < name.length()) {
            return name.substring(idx + 1);
        }
        return name;
    }

    private static String fileNameOf(String path) {
        if (path == null) {
            return "";
        }
        int idx = Math.max(path.lastIndexOf('/'), path.lastIndexOf('\\'));
        if (idx >= 0 && idx + 1 < path.length()) {
            return path.substring(idx + 1);
        }
        return path;
    }

    private ZipFile openZipFile(Path archiveFile) throws IOException {
        try {
            return new ZipFile(archiveFile.toFile(), StandardCharsets.UTF_8);
        } catch (IllegalArgumentException ex) {
            Charset gbk = Charset.forName("GBK");
            return new ZipFile(archiveFile.toFile(), gbk);
        }
    }

    private ArchiveExtractionResult extractArchiveImages(Path archiveFile,
                                                         Path chapterDir,
                                                         String sanitizedTitle,
                                                         String sanitizedChapter,
                                                         String chapterSegment,
                                                         Long contentId) throws IOException {
        String ext = getExt(archiveFile.getFileName().toString());
        if ("7z".equals(ext) || "cb7".equals(ext)) {
            return extractSevenZImages(archiveFile, chapterDir, sanitizedTitle, sanitizedChapter, chapterSegment, contentId);
        }
        if ("rar".equals(ext) || "cbr".equals(ext)) {
            return extractRarImages(archiveFile, chapterDir, sanitizedTitle, sanitizedChapter, chapterSegment, contentId);
        }
        return extractZipImages(archiveFile, chapterDir, sanitizedTitle, sanitizedChapter, chapterSegment, contentId);
    }

    private ArchiveExtractionResult extractZipImages(Path archiveFile,
                                                     Path chapterDir,
                                                     String sanitizedTitle,
                                                     String sanitizedChapter,
                                                     String chapterSegment,
                                                     Long contentId) throws IOException {
        List<ComicPageInfo> pages = new ArrayList<>();
        long totalSize = 0L;
        int index = 1;

        try (ZipFile zipFile = openZipFile(archiveFile)) {
            List<ZipEntry> imageEntries = zipFile.stream()
                    .filter(entry -> !entry.isDirectory())
                    .filter(entry -> isSupportedImage(entry.getName()))
                    .sorted((a, b) -> compareNatural(fileNameOf(a), fileNameOf(b)))
                    .collect(Collectors.toList());

            for (ZipEntry entry : imageEntries) {
                try (InputStream is = zipFile.getInputStream(entry)) {
                    ArchiveCopyResult result = writeArchiveEntry(is, entry.getName(), chapterDir, sanitizedTitle, sanitizedChapter, chapterSegment, contentId, index);
                    pages.add(result.pageInfo());
                    totalSize += result.bytesWritten();
                    index++;
                }
            }
        }

        return new ArchiveExtractionResult(pages, totalSize);
    }

    private ArchiveExtractionResult extractSevenZImages(Path archiveFile,
                                                        Path chapterDir,
                                                        String sanitizedTitle,
                                                        String sanitizedChapter,
                                                        String chapterSegment,
                                                        Long contentId) throws IOException {
        List<ComicPageInfo> pages = new ArrayList<>();
        long totalSize = 0L;
        int index = 1;

        try (SevenZFile sevenZFile = new SevenZFile(archiveFile.toFile())) {
            List<SevenZArchiveEntry> entries = StreamSupport.stream(sevenZFile.getEntries().spliterator(), false)
                    .filter(entry -> !entry.isDirectory())
                    .filter(entry -> isSupportedImage(entry.getName()))
                    .sorted((a, b) -> compareNatural(fileNameOf(String.valueOf(a)), fileNameOf(String.valueOf(b))))
                    .collect(Collectors.toList());

            for (SevenZArchiveEntry entry : entries) {
                try (InputStream is = sevenZFile.getInputStream(entry)) {
                    ArchiveCopyResult result = writeArchiveEntry(is, entry.getName(), chapterDir, sanitizedTitle, sanitizedChapter, chapterSegment, contentId, index);
                    pages.add(result.pageInfo());
                    totalSize += result.bytesWritten();
                    index++;
                }
            }
        }

        return new ArchiveExtractionResult(pages, totalSize);
    }

    private ArchiveExtractionResult extractRarImages(Path archiveFile,
                                                     Path chapterDir,
                                                     String sanitizedTitle,
                                                     String sanitizedChapter,
                                                     String chapterSegment,
                                                     Long contentId) throws IOException {
        List<ComicPageInfo> pages = new ArrayList<>();
        long totalSize = 0L;
        int index = 1;

        try (Archive archive = new Archive(archiveFile.toFile())) {
            List<FileHeader> headers = archive.getFileHeaders().stream()
                    .filter(header -> !header.isDirectory())
                    .filter(header -> isSupportedImage(getRarFileName(header)))
                    .sorted((a, b) -> compareNatural(fileNameOf(getRarFileName(a)), fileNameOf(getRarFileName(b))))
                    .collect(Collectors.toList());

            for (FileHeader header : headers) {
                String name = getRarFileName(header);
                ArchiveCopyResult result = writeArchiveEntry(archive, header, name, chapterDir, sanitizedTitle, sanitizedChapter, chapterSegment, contentId, index);
                if (result != null) {
                    pages.add(result.pageInfo());
                    totalSize += result.bytesWritten();
                    index++;
                }
            }
        } catch (RarException e) {
            throw new RuntimeException(e);
        }

        return new ArchiveExtractionResult(pages, totalSize);
    }

    private String getRarFileName(FileHeader header) {
        return StringUtils.hasText(header.getFileNameW()) ? header.getFileNameW() : header.getFileNameString();
    }

    private ArchiveCopyResult writeArchiveEntry(InputStream source,
                                                String entryName,
                                                Path chapterDir,
                                                String sanitizedTitle,
                                                String sanitizedChapter,
                                                String chapterSegment,
                                                Long contentId,
                                                int index) throws IOException {
        Path pagePath = resolvePagePath(chapterDir, sanitizedTitle, sanitizedChapter, index, entryName);
        long size = copyToFile(source, pagePath);
        ComicPageInfo pageInfo = buildPageInfo(pagePath,
                normalizeUrl(props.getComicAccessPath(), contentId, chapterSegment, pagePath.getFileName().toString()),
                index,
                size);
        return new ArchiveCopyResult(pageInfo, size);
    }

    private ArchiveCopyResult writeArchiveEntry(Archive archive,
                                                FileHeader header,
                                                String entryName,
                                                Path chapterDir,
                                                String sanitizedTitle,
                                                String sanitizedChapter,
                                                String chapterSegment,
                                                Long contentId,
                                                int index) throws IOException {
        Path pagePath = resolvePagePath(chapterDir, sanitizedTitle, sanitizedChapter, index, entryName);
        try (OutputStream os = Files.newOutputStream(pagePath, StandardOpenOption.CREATE, StandardOpenOption.TRUNCATE_EXISTING)) {
            archive.extractFile(header, os);
        } catch (RarException ex) {
            log.warn("读取 RAR 文件失败: {}", entryName, ex);
            return null;
        }

        long size = Files.size(pagePath);
        ComicPageInfo pageInfo = buildPageInfo(pagePath,
                normalizeUrl(props.getComicAccessPath(), contentId, chapterSegment, pagePath.getFileName().toString()),
                index,
                size);
        return new ArchiveCopyResult(pageInfo, size);
    }

    private Path resolvePagePath(Path chapterDir,
                                 String sanitizedTitle,
                                 String sanitizedChapter,
                                 int index,
                                 String entryName) {
        String ext = getExt(entryName);
        if (!StringUtils.hasText(ext)) {
            ext = "jpg";
        }
        String pageName = buildComicPageName(sanitizedTitle, sanitizedChapter, index, ext);
        return chapterDir.resolve(pageName);
    }

    private long copyToFile(InputStream is, Path destination) throws IOException {
        try (OutputStream os = Files.newOutputStream(destination, StandardOpenOption.CREATE, StandardOpenOption.TRUNCATE_EXISTING)) {
            byte[] buffer = new byte[8192];
            long total = 0L;
            int len;
            while ((len = is.read(buffer)) != -1) {
                os.write(buffer, 0, len);
                total += len;
            }
            return total;
        }
    }

    /**
     * 替代原来的 record ArchiveCopyResult(ComicPageInfo pageInfo, long bytesWritten)
     */
    private static final class ArchiveCopyResult {
        private final ComicPageInfo pageInfo;
        private final long bytesWritten;

        private ArchiveCopyResult(ComicPageInfo pageInfo, long bytesWritten) {
            this.pageInfo = pageInfo;
            this.bytesWritten = bytesWritten;
        }

        // 保持与 record 一样的方法名，调用处不用修改
        ComicPageInfo pageInfo() {
            return pageInfo;
        }

        long bytesWritten() {
            return bytesWritten;
        }
    }

    /**
     * 替代原来的 record ArchiveExtractionResult(List<ComicPageInfo> pages, long totalBytes)
     */
    private static final class ArchiveExtractionResult {
        private final List<ComicPageInfo> pages;
        private final long totalBytes;

        private ArchiveExtractionResult(List<ComicPageInfo> pages, long totalBytes) {
            this.pages = pages;
            this.totalBytes = totalBytes;
        }

        List<ComicPageInfo> pages() {
            return pages;
        }

        long totalBytes() {
            return totalBytes;
        }
    }


    private String sanitizeForFileName(String value, String defaultValue) {
        String text = StringUtils.hasText(value) ? value : defaultValue;
        text = INVALID_FILENAME_CHARS.matcher(text).replaceAll("_");
        text = WHITESPACE_PATTERN.matcher(text).replaceAll("_");
        return text;
    }

    private int compareNatural(String left, String right) {
        if (Objects.equals(left, right)) {
            return 0;
        }
        int i = 0;
        int j = 0;
        int n = left.length();
        int m = right.length();
        while (i < n && j < m) {
            char c1 = left.charAt(i);
            char c2 = right.charAt(j);
            if (Character.isDigit(c1) && Character.isDigit(c2)) {
                int startI = i;
                int startJ = j;
                while (i < n && Character.isDigit(left.charAt(i))) {
                    i++;
                }
                while (j < m && Character.isDigit(right.charAt(j))) {
                    j++;
                }
                String num1 = left.substring(startI, i);
                String num2 = right.substring(startJ, j);
                String trimmed1 = num1.replaceFirst("^0+", "");
                String trimmed2 = num2.replaceFirst("^0+", "");
                if (trimmed1.isEmpty()) {
                    trimmed1 = "0";
                }
                if (trimmed2.isEmpty()) {
                    trimmed2 = "0";
                }
                if (trimmed1.length() != trimmed2.length()) {
                    return trimmed1.length() - trimmed2.length();
                }
                int cmp = trimmed1.compareTo(trimmed2);
                if (cmp != 0) {
                    return cmp;
                }
                cmp = num1.length() - num2.length();
                if (cmp != 0) {
                    return cmp;
                }
                continue;
            }
            int cmp = Character.compare(Character.toLowerCase(c1), Character.toLowerCase(c2));
            if (cmp != 0) {
                return cmp;
            }
            i++;
            j++;
        }
        if (i == n && j == m) {
            return 0;
        }
        if (i == n) {
            return -1;
        }
        if (j == m) {
            return 1;
        }
        return left.substring(i).compareToIgnoreCase(right.substring(j));
    }

    private void deleteDirectoryRecursively(Path dir) throws IOException {
        if (!Files.exists(dir)) {
            return;
        }
        try (Stream<Path> walk = Files.walk(dir)) {
            walk.sorted(Comparator.reverseOrder()).forEach(path -> {
                try {
                    Files.deleteIfExists(path);
                } catch (IOException e) {
                    throw new RuntimeException(e);
                }
            });
        } catch (RuntimeException ex) {
            if (ex.getCause() instanceof IOException) {
                throw (IOException) ex.getCause();
            }
            throw ex;
        }
    }

    private static final class PendingComicPage {
        private final Long pageId;
        private final Path tempPath;
        private final String extension;

        private PendingComicPage(Long pageId, Path tempPath, String extension) {
            this.pageId = pageId;
            this.tempPath = tempPath;
            this.extension = extension;
        }

        public Long getPageId() {
            return pageId;
        }

        public Path getTempPath() {
            return tempPath;
        }

        public String getExtension() {
            return extension;
        }
    }

    private int resolveThreadPoolSize(Integer configured) {
        if (configured != null && configured > 0) {
            return configured;
        }
        return Math.max(2, Runtime.getRuntime().availableProcessors());
    }

    private void shutdownExecutor(ExecutorService executor) {
        if (executor == null) {
            return;
        }
        executor.shutdown();
        try {
            if (!executor.awaitTermination(5, TimeUnit.SECONDS)) {
                executor.shutdownNow();
            }
        } catch (InterruptedException e) {
            executor.shutdownNow();
            Thread.currentThread().interrupt();
        }
    }
    /* ==================== 封面删除（新增） ==================== */
    @Override
    public boolean deleteCoverByUrl(String coverUrl) {
        if (!StringUtils.hasText(coverUrl)) return false;

        // 访问前缀形如 "/covers/**" 或 "/covers/"
        String accessPrefix = normalizedAccessPrefix(props.getCoverAccessPath());
        // 允许 coverUrl 前面是否带斜杠
        String u = coverUrl.trim();
        if (u.startsWith("//")) u = u.substring(1);        // 规避双斜杠
        if (!u.startsWith("/")) u = "/" + u;

        // 必须位于访问前缀下
        if (!u.startsWith(accessPrefix)) {
            return false;
        }

        // 去掉访问前缀，得到相对路径
        String rel = u.substring(accessPrefix.length());
        rel = rel.replaceFirst("^/+", ""); // 去掉开头多余的斜杠

        // 物理根目录
        Path base = Paths.get(props.getCoverPath()).toAbsolutePath().normalize();
        // 目标文件
        Path target = base.resolve(rel).normalize();

        // 越权校验：目标必须在 base 之下
        if (!target.startsWith(base)) {
            return false;
        }

        try {
            return Files.deleteIfExists(target);
        } catch (IOException e) {
            // 这里不抛异常，避免影响主流程。可按需记录日志。
            return false;
        }
    }

    @Override
    public boolean deleteVideosByContentId(Long contentId) {
        if (contentId == null) {
            return false;
        }

        Path base = Paths.get(props.getVideoPath()).toAbsolutePath().normalize();
        Path dir = base.resolve(String.valueOf(contentId)).normalize();

        if (!dir.startsWith(base)) {
            return false;
        }
        if (!Files.exists(dir)) {
            return false;
        }

        try (Stream<Path> walk = Files.walk(dir)) {
            walk.sorted(Comparator.reverseOrder()).forEach(path -> {
                try {
                    Files.deleteIfExists(path);
                } catch (IOException ignored) {
                }
            });
            return true;
        } catch (IOException e) {
            return false;
        }
    }

    /* ==================== 工具方法 ==================== */

    private void scheduleTranscodeVariants(Path source, Path dir, String baseName,
                                           Long contentId, Long episodeId, Integer episodeNo,
                                           Integer durationSeconds, String codec, Integer bitrateKbps,
                                           String originalQuality, Integer sourceHeight) {
        if (!StringUtils.hasText(props.getFfmpegPath())) {
            log.warn("未配置 ffmpegPath，跳过转码: {}", source);
            return;
        }
        if (transcodeExecutor == null) {
            log.warn("转码线程池未初始化，使用当前线程执行");
            transcodeExecutor = Executors.newSingleThreadExecutor();
        }
        String normalizedQuality = StringUtils.hasText(originalQuality)
                ? originalQuality.trim().toUpperCase(Locale.ROOT)
                : null;
        Integer qualityHeight = resolveQualityHeight(normalizedQuality, sourceHeight);
        List<TranscodeTarget> targets = Arrays.asList(
                new TranscodeTarget("720P", 720),
                new TranscodeTarget("480P", 480)
        );
        for (TranscodeTarget target : targets) {
            if (normalizedQuality != null && normalizedQuality.equals(target.getQuality().toUpperCase(Locale.ROOT))) {
                log.debug("原视频已是目标清晰度({})，跳过转码", target.getQuality());
                continue;
            }
            if (qualityHeight != null && qualityHeight <= target.getHeight()) {
                log.info("原视频清晰度 {} (高度 {} )，跳过不会降级的目标 {}", normalizedQuality, qualityHeight, target.getQuality());
                continue;
            }
            Path output = dir.resolve(baseName + "_" + target.getQuality() + ".mp4");
            Runnable task = () -> transcodeVariant(source, output, target, contentId, episodeId,
                    episodeNo, durationSeconds, codec, bitrateKbps);
            try {
                transcodeExecutor.submit(task);
            } catch (Exception ex) {
                log.error("提交转码任务失败: {} -> {}", source, output, ex);
                task.run();
            }
        }
    }

    private void transcodeVariant(Path source, Path output, TranscodeTarget target, Long contentId,
                                  Long episodeId, Integer episodeNo, Integer durationSeconds,
                                  String codec, Integer bitrateKbps) {
        try {
            if (!Files.exists(source)) {
                log.error("源文件不存在，无法转码: {}", source);
                return;
            }
            if (Files.exists(output)) {
                log.info("转码目标已存在，跳过: {}", output);
                return;
            }
            Files.createDirectories(output.getParent());

            String ffmpeg = props.getFfmpegPath();
            ProcessBuilder pb = new ProcessBuilder(
                    ffmpeg,
                    "-y",
                    "-i", source.toAbsolutePath().toString(),
                    "-vf", "scale=-2:" + target.getHeight(),
                    "-c:v", "libx264",
                    "-preset", "medium",
                    "-crf", "23",
                    "-c:a", "copy",
                    "-movflags", "faststart",
                    output.toAbsolutePath().toString()
            );
            pb.redirectErrorStream(true);
            Process process = pb.start();
            String ffmpegOutput;
            try {
                ffmpegOutput = readProcessOutput(process);
            } finally {
                try {
                    process.getOutputStream().close();
                } catch (IOException ignored) {
                }
            }
            int exit = process.waitFor();
            if (exit != 0) {
                log.error("FFmpeg 转码失败 (exit={}): {}\n{}", exit, output, ffmpegOutput);
                Files.deleteIfExists(output);
                return;
            }

            if (!Files.exists(output)) {
                log.error("FFmpeg 转码成功但输出不存在: {}", output);
                return;
            }

            Long sizeBytes = Files.size(output);
            MediaInfo info = probeMedia(output);
            Integer resolvedDuration = durationSeconds;
            if (info != null) {
                if (info.getCodec() != null) {
                    codec = info.getCodec();
                }
                if (info.getBitrateKbps() != null) {
                    bitrateKbps = info.getBitrateKbps();
                }
                if (info.getDurationSeconds() != null) {
                    resolvedDuration = info.getDurationSeconds();
                }
            }

            VideoMedia media = new VideoMedia();
            media.setContentId(contentId);
            media.setEpisodeId(episodeId);
            media.setQuality(target.getQuality());
            media.setCodec(codec);
            media.setBitrateKbps(bitrateKbps);
            media.setUrl(normalizeUrl(props.getVideoAccessPath(), contentId, "ep" + episodeNo,
                    output.getFileName().toString()));
            media.setSizeBytes(sizeBytes);
            media.setStatus(1);
            videoMediaService.save(media);

            videoMediaService.lambdaUpdate()
                    .set(VideoMedia::getStatus, 0)
                    .eq(VideoMedia::getContentId, contentId)
                    .eq(VideoMedia::getEpisodeId, episodeId)
                    .eq(VideoMedia::getQuality, target.getQuality())
                    .ne(VideoMedia::getId, media.getId())
                    .update();

            if (episodeId != null && resolvedDuration != null) {
                episodeService.lambdaUpdate()
                        .set(VideoEpisode::getDurationSeconds, resolvedDuration)
                        .eq(VideoEpisode::getId, episodeId)
                        .update();
            }

            log.info("FFmpeg 转码成功: {} -> {}", source.getFileName(), output.getFileName());
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            log.error("FFmpeg 转码被中断: {}", output, e);
        } catch (Exception e) {
            log.error("FFmpeg 转码异常: {}", output, e);
            try {
                Files.deleteIfExists(output);
            } catch (IOException ex) {
                log.warn("删除失败的转码文件异常: {}", output, ex);
            }
        }
    }

    private MediaInfo probeMedia(Path file) {
        if (!StringUtils.hasText(props.getFfprobePath())) {
            return null;
        }
        try {
            ProcessBuilder pb = new ProcessBuilder(
                    props.getFfprobePath(),
                    "-v", "error",
                    "-select_streams", "v:0",
                    "-show_entries", "stream=codec_name,bit_rate,width,height:format=duration,bit_rate",
                    "-of", "json",
                    file.toAbsolutePath().toString()
            );
            pb.redirectErrorStream(true);
            Process process = pb.start();
            String output;
            try {
                output = readProcessOutput(process);
            } finally {
                try {
                    process.getOutputStream().close();
                } catch (IOException ignored) {
                }
            }
            int exit = process.waitFor();
            if (exit != 0) {
                log.warn("FFprobe 获取信息失败 (exit={}): {}\n{}", exit, file, output);
                return null;
            }

            JsonNode root = OBJECT_MAPPER.readTree(output);
            MediaInfo info = new MediaInfo();
            if (root.has("streams") && root.get("streams").isArray() && root.get("streams").size() > 0) {
                JsonNode stream = root.get("streams").get(0);
                if (stream.hasNonNull("codec_name")) {
                    info.setCodec(stream.get("codec_name").asText());
                }
                if (stream.hasNonNull("bit_rate")) {
                    info.setBitrateKbps(parseBitrate(stream.get("bit_rate").asText()));
                }
                if (stream.hasNonNull("height")) {
                    info.setHeight(parseIntSafe(stream.get("height").asText()));
                }
            }
            if (root.has("format")) {
                JsonNode format = root.get("format");
                if (format.hasNonNull("duration")) {
                    String durationText = format.get("duration").asText();
                    try {
                        double seconds = Double.parseDouble(durationText);
                        info.setDurationSeconds((int) Math.round(seconds));
                    } catch (NumberFormatException ignored) {
                    }
                }
                if (format.hasNonNull("bit_rate") && info.getBitrateKbps() == null) {
                    info.setBitrateKbps(parseBitrate(format.get("bit_rate").asText()));
                }
            }
            return info;
        } catch (IOException | InterruptedException e) {
            if (e instanceof InterruptedException) {
                Thread.currentThread().interrupt();
            }
            log.warn("FFprobe 解析失败: {}", file, e);
            return null;
        }
    }

    private String readProcessOutput(Process process) throws IOException {
        StringBuilder sb = new StringBuilder();
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(process.getInputStream(), StandardCharsets.UTF_8))) {
            String line;
            while ((line = reader.readLine()) != null) {
                sb.append(line).append('\n');
            }
        }
        return sb.toString();
    }

    private Integer parseBitrate(String text) {
        if (!StringUtils.hasText(text)) {
            return null;
        }
        try {
            long bitRate = Long.parseLong(text.trim());
            if (bitRate <= 0) {
                return null;
            }
            return (int) Math.max(1, Math.round(bitRate / 1000.0));
        } catch (NumberFormatException ex) {
            return null;
        }
    }

    private Integer parseIntSafe(String text) {
        if (!StringUtils.hasText(text)) {
            return null;
        }
        try {
            return Integer.parseInt(text.trim());
        } catch (NumberFormatException ex) {
            return null;
        }
    }

    private Integer resolveQualityHeight(String quality, Integer sourceHeight) {
        if (sourceHeight != null && sourceHeight > 0) {
            return sourceHeight;
        }
        if (!StringUtils.hasText(quality)) {
            return null;
        }
        switch (quality.toUpperCase(Locale.ROOT)) {
            case "4K":
                return 2160;
            case "1440P":
                return 1440;
            case "1080P":
                return 1080;
            case "720P":
                return 720;
            case "480P":
                return 480;
            default:
                return null;
        }
    }

    private static String getExt(String name) {
        if (name == null) return "";
        int i = name.lastIndexOf('.');
        return i >= 0 ? name.substring(i + 1).toLowerCase(Locale.ROOT) : "";
    }

    private static String guessQualityByName(String name) {
        String n = name == null ? "" : name.toLowerCase(Locale.ROOT);
        if (n.contains("2160") || n.contains("4k")) return "4K";
        if (n.contains("1440")) return "1440p";
        if (n.contains("1080")) return "1080p";
        if (n.contains("720"))  return "720p";
        if (n.contains("480"))  return "480p";
        return "默认";
    }

    private static String normalizeUrl(String accessPrefix, Object... parts) {
        String p = accessPrefix == null ? "/" : accessPrefix.trim();
        if (p.endsWith("/**")) p = p.substring(0, p.length() - 3);
        if (!p.startsWith("/")) p = "/" + p;
        if (!p.endsWith("/")) p = p + "/";
        StringBuilder sb = new StringBuilder(p);
        for (Object part : parts) {
            if (part == null) continue;
            String s = String.valueOf(part);
            if (s.startsWith("/")) s = s.replaceFirst("^/+", "");
            if (s.endsWith("/")) s = s.replaceFirst("/+$", "");
            sb.append(s).append("/");
        }
        if (sb.charAt(sb.length() - 1) == '/') sb.deleteCharAt(sb.length() - 1);
        return sb.toString();
    }

    private static String normalizedAccessPrefix(String accessPrefix) {
        String p = accessPrefix == null ? "/" : accessPrefix.trim();
        if (p.endsWith("/**")) p = p.substring(0, p.length() - 3);
        if (!p.startsWith("/")) p = "/" + p;
        if (!p.endsWith("/")) p = p + "/";
        return p;
    }

    private static final class TranscodeTarget {
        private final String quality;
        private final int height;

        private TranscodeTarget(String quality, int height) {
            this.quality = quality;
            this.height = height;
        }

        public String getQuality() {
            return quality;
        }

        public int getHeight() {
            return height;
        }
    }

    private static final class MediaInfo {
        private String codec;
        private Integer bitrateKbps;
        private Integer durationSeconds;
        private Integer height;

        public String getCodec() {
            return codec;
        }

        public void setCodec(String codec) {
            this.codec = codec;
        }

        public Integer getBitrateKbps() {
            return bitrateKbps;
        }

        public void setBitrateKbps(Integer bitrateKbps) {
            this.bitrateKbps = bitrateKbps;
        }

        public Integer getDurationSeconds() {
            return durationSeconds;
        }

        public void setDurationSeconds(Integer durationSeconds) {
            this.durationSeconds = durationSeconds;
        }

        public Integer getHeight() {
            return height;
        }

        public void setHeight(Integer height) {
            this.height = height;
        }
    }
}
