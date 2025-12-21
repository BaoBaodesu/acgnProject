package com.acgn.service.storage.comic.impl;

import com.acgn.config.FileUploadProperties;
import com.acgn.service.storage.comic.ArchiveExtractionResult;
import com.acgn.service.storage.comic.ComicArchiveExtractor;
import com.acgn.service.storage.dto.ComicPageInfo;
import com.acgn.service.storage.support.StorageFileUtils;
import com.acgn.service.storage.support.StoragePathUtils;
import com.github.junrar.Archive;
import com.github.junrar.exception.RarException;
import com.github.junrar.exception.UnsupportedRarV5Exception;
import com.github.junrar.rarfile.FileHeader;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.compress.archivers.sevenz.SevenZArchiveEntry;
import org.apache.commons.compress.archivers.sevenz.SevenZFile;
import org.apache.commons.compress.archivers.rar.RarArchiveEntry;
import org.apache.commons.compress.archivers.rar.RarArchiveInputStream;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.StandardOpenOption;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Collectors;
import java.util.stream.StreamSupport;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;

@Slf4j
@Service
@RequiredArgsConstructor
public class ComicArchiveExtractorImpl implements ComicArchiveExtractor {

    private static final List<String> SUPPORTED_IMAGE_EXTENSIONS = Arrays.asList("jpg", "jpeg", "png", "webp");

    private final FileUploadProperties props;

    @Override
    public ArchiveExtractionResult extract(Path archiveFile,
                                           Path chapterDir,
                                           Long contentId,
                                           Integer chapterNo,
                                           Long chapterId,
                                           String comicTitle,
                                           String chapterTitle,
                                           boolean overwrite) throws IOException {
        String sanitizedTitle = StorageFileUtils.sanitizeForFileName(comicTitle, "comic");
        String sanitizedChapter = StorageFileUtils.sanitizeForFileName(chapterTitle,
                chapterNo != null ? String.valueOf(chapterNo) : "chapter");
        String chapterSegment = resolveChapterSegment(chapterNo, chapterId);

        ArchiveExtractionResult extraction = extractArchiveImages(archiveFile, chapterDir, sanitizedTitle, sanitizedChapter,
                chapterSegment, contentId);

        if (extraction.pages().isEmpty()) {
            log.warn("压缩包不包含有效的图片文件: {}", archiveFile);
            return new ArchiveExtractionResult(new ArrayList<>(), 0L);
        }
        return extraction;
    }

    private ArchiveExtractionResult extractArchiveImages(Path archiveFile,
                                                         Path chapterDir,
                                                         String sanitizedTitle,
                                                         String sanitizedChapter,
                                                         String chapterSegment,
                                                         Long contentId) throws IOException {
        String ext = StorageFileUtils.getExt(archiveFile.getFileName().toString());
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
                    .sorted((a, b) -> StorageFileUtils.compareNatural(fileNameOf(a), fileNameOf(b)))
                    .collect(Collectors.toList());

            for (ZipEntry entry : imageEntries) {
                try (InputStream is = zipFile.getInputStream(entry)) {
                    ArchiveCopyResult result = writeArchiveEntry(is, entry.getName(), chapterDir, sanitizedTitle, sanitizedChapter,
                            chapterSegment, contentId, index);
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
                    .sorted((a, b) -> StorageFileUtils.compareNatural(fileNameOf(String.valueOf(a)), fileNameOf(String.valueOf(b))))
                    .collect(Collectors.toList());

            for (SevenZArchiveEntry entry : entries) {
                try (InputStream is = sevenZFile.getInputStream(entry)) {
                    ArchiveCopyResult result = writeArchiveEntry(is, entry.getName(), chapterDir, sanitizedTitle, sanitizedChapter,
                            chapterSegment, contentId, index);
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
        try {
            return extractRarWithJunrar(archiveFile, chapterDir, sanitizedTitle, sanitizedChapter, chapterSegment, contentId);
        } catch (UnsupportedRarV5Exception ex) {
            log.info("检测到 RAR5 压缩包，切换 commons-compress 处理: {}", archiveFile);
            return extractRarWithCommons(archiveFile, chapterDir, sanitizedTitle, sanitizedChapter, chapterSegment, contentId);
        } catch (RarException ex) {
            log.warn("使用 junrar 解析 RAR 失败，尝试 commons-compress: {}", archiveFile, ex);
            return extractRarWithCommons(archiveFile, chapterDir, sanitizedTitle, sanitizedChapter, chapterSegment, contentId);
        }
    }

    private ArchiveExtractionResult extractRarWithJunrar(Path archiveFile,
                                                         Path chapterDir,
                                                         String sanitizedTitle,
                                                         String sanitizedChapter,
                                                         String chapterSegment,
                                                         Long contentId) throws IOException, RarException {
        List<ComicPageInfo> pages = new ArrayList<>();
        long totalSize = 0L;
        int index = 1;

        try (Archive archive = new Archive(archiveFile.toFile())) {
            List<FileHeader> headers = archive.getFileHeaders().stream()
                    .filter(header -> !header.isDirectory())
                    .filter(header -> isSupportedImage(getRarFileName(header)))
                    .sorted((a, b) -> StorageFileUtils.compareNatural(fileNameOf(getRarFileName(a)), fileNameOf(getRarFileName(b))))
                    .collect(Collectors.toList());

            for (FileHeader header : headers) {
                String name = getRarFileName(header);
                ArchiveCopyResult result = writeArchiveEntry(archive, header, name, chapterDir, sanitizedTitle, sanitizedChapter,
                        chapterSegment, contentId, index);
                if (result != null) {
                    pages.add(result.pageInfo());
                    totalSize += result.bytesWritten();
                    index++;
                }
            }
        }

        return new ArchiveExtractionResult(pages, totalSize);
    }

    private ArchiveExtractionResult extractRarWithCommons(Path archiveFile,
                                                          Path chapterDir,
                                                          String sanitizedTitle,
                                                          String sanitizedChapter,
                                                          String chapterSegment,
                                                          Long contentId) throws IOException {
        Path tempDir = Files.createTempDirectory(chapterDir, "rar-v5-");
        List<RarTempEntry> tempEntries = new ArrayList<>();

        try (InputStream fis = Files.newInputStream(archiveFile);
             RarArchiveInputStream rarInputStream = new RarArchiveInputStream(fis)) {
            RarArchiveEntry entry;
            int tempIndex = 0;
            while ((entry = rarInputStream.getNextEntry()) != null) {
                if (entry.isDirectory()) {
                    drainEntry(rarInputStream);
                    continue;
                }
                String name = entry.getName();
                if (!isSupportedImage(name)) {
                    drainEntry(rarInputStream);
                    continue;
                }

                String ext = StorageFileUtils.getExt(name);
                Path tempFile = tempDir.resolve("entry-" + tempIndex + (StringUtils.hasText(ext) ? "." + ext : ""));
                long size = copyArchiveStream(rarInputStream, tempFile);
                tempEntries.add(new RarTempEntry(name, tempFile, size));
                tempIndex++;
            }
        } catch (IOException ex) {
            cleanupTempDir(tempDir);
            throw ex;
        }

        tempEntries.sort((a, b) -> StorageFileUtils.compareNatural(fileNameOf(a.entryName), fileNameOf(b.entryName)));

        List<ComicPageInfo> pages = new ArrayList<>();
        long totalSize = 0L;
        int index = 1;
        try {
            for (RarTempEntry entry : tempEntries) {
                Path pagePath = resolvePagePath(chapterDir, sanitizedTitle, sanitizedChapter, index, entry.entryName);
                Files.move(entry.tempFile, pagePath, StandardCopyOption.REPLACE_EXISTING);
                ComicPageInfo pageInfo = buildPageInfo(pagePath,
                        StoragePathUtils.normalizeUrl(props.getComicAccessPath(), contentId, chapterSegment, pagePath.getFileName().toString()),
                        index,
                        Files.size(pagePath));
                pages.add(pageInfo);
                totalSize += entry.size;
                index++;
            }
        } finally {
            cleanupTempDir(tempDir);
        }

        return new ArchiveExtractionResult(pages, totalSize);
    }

    private void drainEntry(InputStream inputStream) throws IOException {
        byte[] buffer = new byte[8192];
        while (inputStream.read(buffer) != -1) {
            // discard
        }
    }

    private long copyArchiveStream(InputStream inputStream, Path destination) throws IOException {
        try (OutputStream os = Files.newOutputStream(destination, StandardOpenOption.CREATE, StandardOpenOption.TRUNCATE_EXISTING)) {
            byte[] buffer = new byte[8192];
            long total = 0L;
            int len;
            while ((len = inputStream.read(buffer)) != -1) {
                os.write(buffer, 0, len);
                total += len;
            }
            return total;
        }
    }

    private void cleanupTempDir(Path tempDir) {
        if (tempDir == null) {
            return;
        }
        try {
            Files.walk(tempDir)
                    .sorted(Comparator.comparingInt(Path::getNameCount).reversed())
                    .forEach(path -> {
                        try {
                            Files.deleteIfExists(path);
                        } catch (IOException ignored) {
                            // best-effort cleanup
                        }
                    });
        } catch (IOException ignored) {
            // ignore cleanup issues
        }
    }

    private static final class RarTempEntry {
        private final String entryName;
        private final Path tempFile;
        private final long size;

        private RarTempEntry(String entryName, Path tempFile, long size) {
            this.entryName = entryName;
            this.tempFile = tempFile;
            this.size = size;
        }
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
                StoragePathUtils.normalizeUrl(props.getComicAccessPath(), contentId, chapterSegment, pagePath.getFileName().toString()),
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
                StoragePathUtils.normalizeUrl(props.getComicAccessPath(), contentId, chapterSegment, pagePath.getFileName().toString()),
                index,
                size);
        return new ArchiveCopyResult(pageInfo, size);
    }

    private Path resolvePagePath(Path chapterDir,
                                 String sanitizedTitle,
                                 String sanitizedChapter,
                                 int index,
                                 String entryName) {
        String ext = StorageFileUtils.getExt(entryName);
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

    private ZipFile openZipFile(Path archiveFile) throws IOException {
        try {
            return new ZipFile(archiveFile.toFile(), StandardCharsets.UTF_8);
        } catch (IllegalArgumentException ex) {
            Charset gbk = Charset.forName("GBK");
            return new ZipFile(archiveFile.toFile(), gbk);
        }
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

    private boolean isSupportedImage(String name) {
        return SUPPORTED_IMAGE_EXTENSIONS.contains(StorageFileUtils.getExt(name));
    }

    private String fileNameOf(ZipEntry entry) {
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

    private String fileNameOf(String path) {
        if (path == null) {
            return "";
        }
        int idx = Math.max(path.lastIndexOf('/'), path.lastIndexOf('\\'));
        if (idx >= 0 && idx + 1 < path.length()) {
            return path.substring(idx + 1);
        }
        return path;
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

    private static final class ArchiveCopyResult {
        private final ComicPageInfo pageInfo;
        private final long bytesWritten;

        private ArchiveCopyResult(ComicPageInfo pageInfo, long bytesWritten) {
            this.pageInfo = pageInfo;
            this.bytesWritten = bytesWritten;
        }

        ComicPageInfo pageInfo() {
            return pageInfo;
        }

        long bytesWritten() {
            return bytesWritten;
        }
    }
}
