package com.acgn.service.storage.comic.impl;

import com.acgn.config.FileUploadProperties;
import com.acgn.service.storage.oss.OssStorageService;
import com.acgn.service.storage.support.OssKeyResolver;
import com.acgn.service.storage.comic.ArchiveExtractionResult;
import com.acgn.service.storage.comic.ComicArchiveExtractor;
import com.acgn.service.storage.dto.ComicPageInfo;
import com.acgn.service.storage.support.StorageFileUtils;
import com.acgn.service.storage.support.StoragePathUtils;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import net.sf.sevenzipjbinding.ExtractOperationResult;
import net.sf.sevenzipjbinding.IInArchive;
import net.sf.sevenzipjbinding.ISequentialOutStream;
import net.sf.sevenzipjbinding.SevenZip;
import net.sf.sevenzipjbinding.SevenZipException;
import net.sf.sevenzipjbinding.impl.RandomAccessFileInStream;
import net.sf.sevenzipjbinding.simple.ISimpleInArchive;
import net.sf.sevenzipjbinding.simple.ISimpleInArchiveItem;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.io.RandomAccessFile;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardOpenOption;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;

@Slf4j
@Service
@RequiredArgsConstructor
public class ComicArchiveExtractorImpl implements ComicArchiveExtractor {

    private static final List<String> SUPPORTED_IMAGE_EXTENSIONS = Arrays.asList("jpg", "jpeg", "png", "webp");

    private final FileUploadProperties props;
    private final OssStorageService ossStorageService;
    private final OssKeyResolver keyResolver;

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
        if ("rar".equals(ext) || "cbr".equals(ext) || "7z".equals(ext) || "cb7".equals(ext)) {
            return extractBySevenZip(archiveFile.toFile(), chapterDir, sanitizedTitle, sanitizedChapter, chapterSegment, contentId);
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

    private ArchiveExtractionResult extractBySevenZip(File archiveFile,
                                                      Path chapterDir,
                                                      String sanitizedTitle,
                                                      String sanitizedChapter,
                                                      String chapterSegment,
                                                      Long contentId) throws IOException {
        List<ComicPageInfo> pages = new ArrayList<>();
        long totalSize = 0L;
        int index = 1;

        RandomAccessFile raf = null;
        IInArchive inArchive = null;

        try {
            raf = new RandomAccessFile(archiveFile, "r");
            inArchive = SevenZip.openInArchive(null, new RandomAccessFileInStream(raf));
            ISimpleInArchive simple = inArchive.getSimpleInterface();

            List<SevenZipItem> items = new ArrayList<>();
            for (ISimpleInArchiveItem item : simple.getArchiveItems()) {
                try {
                    if (item == null) {
                        continue;
                    }
                    if (item.isFolder()) {
                        continue;
                    }
                    String path = item.getPath();
                    if (!isSupportedImage(path)) {
                        continue;
                    }
                    items.add(new SevenZipItem(item, path));
                } catch (SevenZipException ex) {
                    log.warn("读取压缩条目失败，已跳过", ex);
                }
            }
            items.sort((a, b) -> StorageFileUtils.compareNatural(fileNameOf(a.path), fileNameOf(b.path)));

            for (SevenZipItem it : items) {
                ArchiveCopyResult result = writeArchiveEntry(it.item, it.path, chapterDir,
                        sanitizedTitle, sanitizedChapter, chapterSegment, contentId, index);
                if (result != null) {
                    pages.add(result.pageInfo());
                    totalSize += result.bytesWritten();
                    index++;
                }
            }
            return new ArchiveExtractionResult(pages, totalSize);
        } catch (SevenZipException ex) {
            throw new IOException("解压文件失败: " + archiveFile.getName(), ex);
        } finally {
            try {
                if (inArchive != null) {
                    inArchive.close();
                }
            } catch (Exception ignored) {
            }
            try {
                if (raf != null) {
                    raf.close();
                }
            } catch (Exception ignored) {
            }
        }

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
        uploadPageToOss(pagePath, contentId, chapterSegment, size);
        ComicPageInfo pageInfo = buildPageInfo(pagePath,
                StoragePathUtils.normalizeUrl(props.getComicAccessPath(), contentId, chapterSegment, pagePath.getFileName().toString()),
                index,
                size);
        return new ArchiveCopyResult(pageInfo, size);
    }

    private ArchiveCopyResult writeArchiveEntry(ISimpleInArchiveItem item,
                                                String entryName,
                                                Path chapterDir,
                                                String sanitizedTitle,
                                                String sanitizedChapter,
                                                String chapterSegment,
                                                Long contentId,
                                                int index) throws IOException {
        if (!StringUtils.hasText(entryName)) {
            return null;
        }
        Path pagePath = resolvePagePath(chapterDir, sanitizedTitle, sanitizedChapter, index, entryName);
        long[] written = new long[]{0L};

        try (OutputStream os = Files.newOutputStream(pagePath, StandardOpenOption.CREATE, StandardOpenOption.TRUNCATE_EXISTING)) {
            ExtractOperationResult result = item.extractSlow(new ISequentialOutStream() {
                @Override
                public int write(byte[] data) throws SevenZipException {
                    try {
                        os.write(data);
                        written[0] += data.length;
                        return data.length;
                    } catch (IOException e) {
                        throw new SevenZipException(e);
                    }
                }
            });

            if (result != ExtractOperationResult.OK) {
                log.warn("解压条目失败: {}，状态: {}", entryName, result);
                return null;
            }
        } catch (SevenZipException ex) {
            log.warn("读取压缩条目失败: {}", entryName, ex);
            return null;
        }

        ComicPageInfo pageInfo = buildPageInfo(pagePath,
                StoragePathUtils.normalizeUrl(props.getComicAccessPath(), contentId, chapterSegment, pagePath.getFileName().toString()),
                index,
                written[0]);
        uploadPageToOss(pagePath, contentId, chapterSegment, written[0]);
        return new ArchiveCopyResult(pageInfo, written[0]);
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

    private void uploadPageToOss(Path pagePath, Long contentId, String chapterSegment, long size) throws IOException {
        String dirFromUpload = Paths.get(props.getComicPath(), String.valueOf(contentId), chapterSegment)
                .toString().replace("\\", "/");
        String objectKey = keyResolver.join(dirFromUpload, pagePath.getFileName().toString());
        String contentType = Files.probeContentType(pagePath);

        // [OSS] 上传到 OSS（替代本地写盘）
        try (InputStream inputStream = Files.newInputStream(pagePath)) {
            ossStorageService.put(inputStream, size, contentType, objectKey);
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

    private static final class SevenZipItem {
        private final ISimpleInArchiveItem item;
        private final String path;

        private SevenZipItem(ISimpleInArchiveItem item, String path) {
            this.item = item;
            this.path = path;
        }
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
