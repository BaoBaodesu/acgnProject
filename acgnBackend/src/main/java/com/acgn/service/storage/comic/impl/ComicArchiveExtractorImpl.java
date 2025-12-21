package com.acgn.service.storage.comic.impl;

import com.acgn.config.FileUploadProperties;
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
import java.nio.file.StandardOpenOption;
import java.util.ArrayList;
import java.util.List;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;

@Slf4j
@Service
@RequiredArgsConstructor
public class ComicArchiveExtractorImpl implements ComicArchiveExtractor {

    private static final List<String> SUPPORTED_IMAGE_EXTENSIONS = Arrays.asList("jpg", "jpeg", "png", "webp", "gif");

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
        ExtractionContext context = new ExtractionContext(sanitizedTitle, sanitizedChapter, chapterSegment, contentId);
        String ext = StorageFileUtils.getExt(archiveFile.getFileName().toString());
        if ("7z".equals(ext) || "cb7".equals(ext) || "rar".equals(ext) || "cbr".equals(ext)) {
            return extractBySevenZip(archiveFile.toFile(), chapterDir, context);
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

    private ArchiveExtractionResult extractBySevenZip(File archiveFile, Path outDir, ExtractionContext context) throws IOException {
        List<ComicPageInfo> pages = new ArrayList<>();
        long totalSize = 0L;
        int index = 1;

        try (RandomAccessFile raf = new RandomAccessFile(archiveFile, "r");
             IInArchive inArchive = SevenZip.openInArchive(null, new RandomAccessFileInStream(raf))) {
            ISimpleInArchive simple = inArchive.getSimpleInterface();
            List<ISimpleInArchiveItem> entries = new ArrayList<>();
            for (ISimpleInArchiveItem item : simple.getArchiveItems()) {
                try {
                    if (Boolean.TRUE.equals(item.isFolder())) {
                        continue;
                    }
                    String path = item.getPath();
                    if (!isSupportedImage(path)) {
                        continue;
                    }
                    entries.add(item);
                } catch (SevenZipException ex) {
                    log.warn("读取条目信息失败，已跳过", ex);
                }
            }
            entries.sort((a, b) -> StorageFileUtils.compareNatural(fileNameOf(safePath(a)), fileNameOf(safePath(b))));

            for (ISimpleInArchiveItem item : entries) {
                ArchiveCopyResult result = writeArchiveEntry(item, outDir, context, index);
                if (result != null) {
                    pages.add(result.pageInfo());
                    totalSize += result.bytesWritten();
                    index++;
                }
            }
        } catch (SevenZipException ex) {
            throw new IOException("解压文件失败: " + archiveFile.getName(), ex);
        }

        return new ArchiveExtractionResult(pages, totalSize);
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

    private ArchiveCopyResult writeArchiveEntry(ISimpleInArchiveItem item,
                                                Path chapterDir,
                                                ExtractionContext context,
                                                int index) throws IOException {
        String path;
        try {
            path = item.getPath();
        } catch (SevenZipException ex) {
            log.warn("获取条目路径失败，已跳过", ex);
            return null;
        }
        if (!StringUtils.hasText(path)) {
            log.warn("条目名称缺失，已跳过");
            return null;
        }
        Path normalizedPath = chapterDir.resolve(path).normalize();
        if (!normalizedPath.startsWith(chapterDir)) {
            log.warn("检测到异常路径，已跳过: {}", path);
            return null;
        }

        Path pagePath = resolvePagePath(chapterDir, context.sanitizedTitle(), context.sanitizedChapter(), index, path);
        long[] written = new long[]{0L};

        try (OutputStream os = Files.newOutputStream(pagePath, StandardOpenOption.CREATE, StandardOpenOption.TRUNCATE_EXISTING)) {
            ExtractOperationResult result = item.extractSlow(new ISequentialOutStream() {
                @Override
                public int write(byte[] data) throws SevenZipException {
                    try {
                        os.write(data);
                        written[0] += data.length;
                        return data.length;
                    } catch (IOException ex) {
                        throw new SevenZipException(ex);
                    }
                }
            });
            if (result != ExtractOperationResult.OK) {
                log.warn("解压条目失败: {}，状态: {}", path, result);
                return null;
            }
        } catch (SevenZipException ex) {
            log.warn("读取压缩条目失败: {}", path, ex);
            return null;
        }

        ComicPageInfo pageInfo = buildPageInfo(pagePath,
                StoragePathUtils.normalizeUrl(props.getComicAccessPath(), context.contentId(), context.chapterSegment(), pagePath.getFileName().toString()),
                index,
                written[0]);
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

    private String safePath(ISimpleInArchiveItem item) {
        try {
            String path = item.getPath();
            return path != null ? path : "";
        } catch (SevenZipException ex) {
            log.warn("排序时读取路径失败", ex);
            return "";
        }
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

    private static final class ExtractionContext {
        private final String sanitizedTitle;
        private final String sanitizedChapter;
        private final String chapterSegment;
        private final Long contentId;

        private ExtractionContext(String sanitizedTitle, String sanitizedChapter, String chapterSegment, Long contentId) {
            this.sanitizedTitle = sanitizedTitle;
            this.sanitizedChapter = sanitizedChapter;
            this.chapterSegment = chapterSegment;
            this.contentId = contentId;
        }

        private String sanitizedTitle() {
            return sanitizedTitle;
        }

        private String sanitizedChapter() {
            return sanitizedChapter;
        }

        private String chapterSegment() {
            return chapterSegment;
        }

        private Long contentId() {
            return contentId;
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
