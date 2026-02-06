package com.acgn.service.storage.comic.impl;

import com.acgn.config.FileUploadProperties;
import com.acgn.config.StorageProperties;
import com.acgn.entity.Comic;
import com.acgn.entity.ComicChapter;
import com.acgn.entity.ComicPage;
import com.acgn.service.comic.ComicChapterService;
import com.acgn.service.comic.ComicPageService;
import com.acgn.service.comic.ComicService;
import com.acgn.service.storage.comic.ArchiveExtractionResult;
import com.acgn.service.storage.comic.ComicArchiveExtractor;
import com.acgn.service.storage.comic.ComicStorageService;
import com.acgn.service.storage.dto.ComicArchiveResult;
import com.acgn.service.storage.dto.ComicPageInfo;
import com.acgn.service.storage.dto.UploadStatus;
import com.acgn.service.storage.local.LocalStorageService;
import com.acgn.service.storage.support.StorageFileUtils;
import com.acgn.service.storage.support.StoragePathUtils;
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
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.FileAlreadyExistsException;
import java.nio.file.Files;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;
import java.util.stream.Stream;

@Slf4j
@Service
@RequiredArgsConstructor
public class ComicStorageServiceImpl implements ComicStorageService {

    private final FileUploadProperties fileUploadProperties;
    private final StorageProperties storageProperties;
    private final ComicService comicService;
    private final ComicChapterService comicChapterService;
    private final ComicPageService comicPageService;
    private final ComicArchiveExtractor comicArchiveExtractor;
    private final LocalStorageService localStorageService;

    private ExecutorService comicExecutor;

    @PostConstruct
    public void initComicExecutor() {
        comicExecutor = Executors.newFixedThreadPool(resolveThreadPoolSize(fileUploadProperties.getComicThreadPoolSize()));
    }

    @PreDestroy
    public void shutdownComicExecutor() {
        shutdownExecutor(comicExecutor);
    }

    @Override
    public CompletableFuture<ComicArchiveResult> storeComicArchive(MultipartFile archive, Long contentId, Integer chapterNo, Long chapterId, String comicTitle, String chapterTitle) throws IOException {
        return processComicArchive(archive, contentId, chapterNo, chapterId, comicTitle, chapterTitle, false);
    }

    @Override
    public CompletableFuture<ComicArchiveResult> overwriteComicArchive(MultipartFile archive, Long contentId, Integer chapterNo, Long chapterId, String comicTitle, String chapterTitle) throws IOException {
        return processComicArchive(archive, contentId, chapterNo, chapterId, comicTitle, chapterTitle, true);
    }

    @Override
    public ComicArchiveResult rearrangeComicPages(Long contentId, Integer chapterNo, Long chapterId, List<Long> orderedPageIds, String comicTitle, String chapterTitle) throws IOException {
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
            String ext = StorageFileUtils.getExt(original.getFileName().toString());
            Path temp = chapterDir.resolve("." + UUID.randomUUID() + ".tmp");
            Files.move(original, temp, StandardCopyOption.REPLACE_EXISTING);
            pendingPages.add(new PendingComicPage(pageId, temp, ext));
        }

        String sanitizedTitle = StorageFileUtils.sanitizeForFileName(comicTitle, "comic");
        String sanitizedChapter = StorageFileUtils.sanitizeForFileName(chapterTitle,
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
            String url = StoragePathUtils.normalizeUrl(storageProperties.getPublicPrefix(), buildRelativePath(target));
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
        boolean deleted = false;
        if (chapterId != null) {
            comicPageService.lambdaQuery()
                    .eq(ComicPage::getChapterId, chapterId)
                    .list()
                    .stream()
                    .map(ComicPage::getImageUrl)
                    .filter(StringUtils::hasText)
                    .forEach(this::deleteByUrl);
            deleted = true;
        }

        Path comicBase = resolveComicBaseDir();
        Path legacyBase = resolveComicBaseDirLegacy();

        if (chapterNo != null) {
            String noSeg = String.valueOf(chapterNo);
            Path chapterDirByNo = comicBase.resolve(String.valueOf(contentId)).resolve(noSeg).toAbsolutePath().normalize();
            if (Files.exists(chapterDirByNo)) {
                deleteDirectoryRecursively(chapterDirByNo);
                deleted = true;
            }
            Path legacyDirByNo = legacyBase.resolve(String.valueOf(contentId)).resolve(noSeg).toAbsolutePath().normalize();
            if (!legacyDirByNo.equals(chapterDirByNo) && Files.exists(legacyDirByNo)) {
                deleteDirectoryRecursively(legacyDirByNo);
                deleted = true;
            }
        }

        if (chapterId != null) {
            String idSeg = String.valueOf(chapterId);
            Path chapterDirById = comicBase.resolve(String.valueOf(contentId)).resolve(idSeg).toAbsolutePath().normalize();
            if (Files.exists(chapterDirById)) {
                deleteDirectoryRecursively(chapterDirById);
                deleted = true;
            }
            Path legacyDirById = legacyBase.resolve(String.valueOf(contentId)).resolve(idSeg).toAbsolutePath().normalize();
            if (!legacyDirById.equals(chapterDirById) && Files.exists(legacyDirById)) {
                deleteDirectoryRecursively(legacyDirById);
                deleted = true;
            }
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
    public boolean deleteComicPage(Long pageId) {
        if (pageId == null) {
            return false;
        }
        ComicPage page = comicPageService.getById(pageId);
        if (page == null) {
            return false;
        }
        if (StringUtils.hasText(page.getImageUrl())) {
            deleteByUrl(page.getImageUrl());
        }
        return comicPageService.removePage(pageId);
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
                ComicArchiveResult result = handleArchiveExtraction(tempArchive, chapterDir, contentId, chapterNo, chapterId,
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

    private ComicArchiveResult handleArchiveExtraction(Path archiveFile,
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

        Path legacyBase = resolveComicBaseDirLegacy();
        String segment = resolveChapterSegment(chapterNo, chapterId);
        Path legacyDir = legacyBase.resolve(String.valueOf(contentId)).resolve(segment).toAbsolutePath().normalize();
        if (!legacyDir.equals(chapterDir) && Files.exists(legacyDir)) {
            deleteDirectoryRecursively(legacyDir);
        }

        ArchiveExtractionResult extraction = comicArchiveExtractor.extract(archiveFile, chapterDir, contentId, chapterNo, chapterId,
                comicTitle, chapterTitle, overwrite);

        if (extraction.pages().isEmpty()) {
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
        String ext = archive != null ? StorageFileUtils.getExt(archive.getOriginalFilename()) : "";
        if (!StringUtils.hasText(ext)) {
            return ".zip";
        }
        return "." + ext;
    }

    private void deleteByUrl(String url) {
        String relativePath = resolveRelativePath(url);
        if (relativePath == null) {
            return;
        }
        try {
            localStorageService.delete(relativePath);
        } catch (IOException ignored) {
        }
    }

    private ExecutorService ensureComicExecutor() {
        if (comicExecutor == null) {
            synchronized (this) {
                if (comicExecutor == null) {
                    comicExecutor = Executors.newFixedThreadPool(resolveThreadPoolSize(fileUploadProperties.getComicThreadPoolSize()));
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
        String root = storageProperties.getLocalRoot();
        if (!StringUtils.hasText(root)) {
            throw new IllegalStateException("未配置本地存储路径");
        }
        return Paths.get(root).resolve("comic").toAbsolutePath().normalize();
    }


    private Path resolveComicBaseDirLegacy() {
        String root = storageProperties.getLocalRoot();
        if (!StringUtils.hasText(root)) {
            throw new IllegalStateException("未配置本地存储路径");
        }
        return Paths.get(root).resolve("comic").toAbsolutePath().normalize();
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

    private String buildRelativePath(Path file) {
        Path base = Paths.get(storageProperties.getLocalRoot()).toAbsolutePath().normalize();
        Path rel = base.relativize(file.toAbsolutePath().normalize());
        return "/" + rel.toString().replace("\\", "/");
    }

    private String resolveRelativePath(String url) {
        if (!StringUtils.hasText(url)) {
            return null;
        }
        String prefix = StoragePathUtils.normalizedAccessPrefix(storageProperties.getPublicPrefix());
        String value = url.trim();
        if (value.startsWith("//")) value = value.substring(1);
        if (!value.startsWith("/")) value = "/" + value;
        if (value.startsWith(prefix)) {
            String rel = value.substring(prefix.length()).replaceFirst("^/+", "");
            return "/" + rel;
        }
        if (value.startsWith("/comic/") || value.startsWith("/comics/")) {
            return value;
        }
        return null;
    }

}
