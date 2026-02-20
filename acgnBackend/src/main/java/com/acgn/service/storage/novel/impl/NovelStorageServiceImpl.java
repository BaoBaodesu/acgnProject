package com.acgn.service.storage.novel.impl;

import com.acgn.config.StorageProperties;
import com.acgn.service.storage.local.LocalStorageService;
import com.acgn.service.storage.novel.NovelStorageService;
import com.acgn.service.storage.support.StorageFileUtils;
import com.acgn.service.storage.support.StoragePathUtils;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Comparator;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;
import java.util.stream.Stream;

@Service
@RequiredArgsConstructor
public class NovelStorageServiceImpl implements NovelStorageService {
    private static final String NOVEL_DIR = "novel";
    private static final String LEGACY_NOVELS_DIR = "novels";

    private final StorageProperties storageProperties;
    private final LocalStorageService localStorageService;

    @Override
    public String saveNovelRaw(MultipartFile file, Long novelId, String fileNameHint) throws IOException {
        if (file == null || file.isEmpty()) {
            throw new IllegalArgumentException("上传文件为空");
        }
        if (novelId == null) {
            throw new IllegalArgumentException("缺少小说ID");
        }
        String ext = StorageFileUtils.getExt(file.getOriginalFilename());
        if (!StringUtils.hasText(ext)) {
            ext = "txt";
        }
        String safeName = StringUtils.hasText(fileNameHint) ? fileNameHint : "novel";
        safeName = StorageFileUtils.sanitizeForFileName(safeName, "novel");
        String stamp = DateTimeFormatter.ofPattern("yyyyMMddHHmmss").format(LocalDateTime.now());
        String filename = stamp + "_" + safeName + "." + ext;

        String relativePath = localStorageService.save(file, "novel/raw/" + novelId, filename);
        return StoragePathUtils.normalizeUrl(storageProperties.getPublicPrefix(), relativePath);
    }

    @Override
    public boolean deleteNovelRaw(Long novelId) throws IOException {
        if (novelId == null) {
            return false;
        }
        Path base = Paths.get(storageProperties.getLocalRoot()).toAbsolutePath().normalize();
        Path target = base.resolve(Paths.get(NOVEL_DIR, "raw", String.valueOf(novelId))).normalize();
        if (!target.startsWith(base)) {
            throw new IllegalArgumentException("非法路径");
        }
        if (!Files.exists(target)) {
            return false;
        }
        deleteDirectoryRecursively(target);
        return true;
    }

    @Override
    public Path saveVolumeRawEpub(MultipartFile file, Long novelId, Long volumeId) throws IOException {
        Path root = resolveNovelRoot(novelId, volumeId).resolve("raw");
        Files.createDirectories(root);
        Path target = root.resolve("book.epub").normalize();
        try (InputStream is = file.getInputStream()) {
            Files.copy(is, target, StandardCopyOption.REPLACE_EXISTING);
        }
        return target;
    }

    @Override
    public Path extractEpub(Long novelId, Long volumeId, Path epubFile) throws IOException {
        Path extractRoot = resolveNovelRoot(novelId, volumeId).resolve("extract").normalize();
        if (Files.exists(extractRoot)) {
            deleteDirectoryRecursively(extractRoot);
        }
        Files.createDirectories(extractRoot);
        try {
            extractEpubWithCharset(epubFile, extractRoot, StandardCharsets.UTF_8);
        } catch (IOException | IllegalArgumentException firstEx) {
            deleteDirectoryRecursively(extractRoot);
            Files.createDirectories(extractRoot);
            try {
                extractEpubWithCharset(epubFile, extractRoot, Charset.forName("GBK"));
            } catch (IOException | IllegalArgumentException secondEx) {
                secondEx.addSuppressed(firstEx);
                throw secondEx;
            }
        }
        return extractRoot;
    }

    private void extractEpubWithCharset(Path epubFile, Path extractRoot, Charset charset) throws IOException {
        try (ZipInputStream zis = new ZipInputStream(Files.newInputStream(epubFile), charset)) {
            ZipEntry entry;
            while ((entry = zis.getNextEntry()) != null) {
                if (entry.isDirectory()) {
                    continue;
                }
                Path output = extractRoot.resolve(entry.getName()).normalize();
                if (!output.startsWith(extractRoot)) {
                    throw new IllegalArgumentException("非法压缩包路径: " + entry.getName());
                }
                Files.createDirectories(output.getParent());
                Files.copy(zis, output, StandardCopyOption.REPLACE_EXISTING);
            }
        }
    }

    @Override
    public Path resolveExtractRoot(Long novelId, Long volumeId) {
        Path primary = resolveNovelRootUnder(NOVEL_DIR, novelId, volumeId).resolve("extract").normalize();
        if (Files.exists(primary)) {
            return primary;
        }
        Path legacy = resolveNovelRootUnder(LEGACY_NOVELS_DIR, novelId, volumeId).resolve("extract").normalize();
        return Files.exists(legacy) ? legacy : primary;
    }

    @Override
    public Path resolveExtractFile(Long novelId, Long volumeId, String relPath) {
        Path root = resolveExtractRoot(novelId, volumeId);
        return root.resolve(relPath).normalize();
    }

    @Override
    public boolean deleteNovelVolume(Long novelId, Long volumeId) throws IOException {
        if (novelId == null || volumeId == null) {
            return false;
        }
        boolean deleted = false;
        Path primary = resolveNovelRootUnder(NOVEL_DIR, novelId, volumeId);
        if (Files.exists(primary)) {
            deleteDirectoryRecursively(primary);
            deleted = true;
        }
        Path legacy = resolveNovelRootUnder(LEGACY_NOVELS_DIR, novelId, volumeId);
        if (Files.exists(legacy)) {
            deleteDirectoryRecursively(legacy);
            deleted = true;
        }
        return deleted;
    }

    @Override
    public void deleteNovelAll(Long novelId) throws IOException {
        Path primary = Paths.get(storageProperties.getLocalRoot()).toAbsolutePath().normalize()
                .resolve(Paths.get(NOVEL_DIR, String.valueOf(novelId))).normalize();
        if (Files.exists(primary)) {
            deleteDirectoryRecursively(primary);
        }
        Path legacy = Paths.get(storageProperties.getLocalRoot()).toAbsolutePath().normalize()
                .resolve(Paths.get(LEGACY_NOVELS_DIR, String.valueOf(novelId))).normalize();
        if (Files.exists(legacy)) {
            deleteDirectoryRecursively(legacy);
        }
    }

    private Path resolveNovelRoot(Long novelId, Long volumeId) {
        return resolveNovelRootUnder(NOVEL_DIR, novelId, volumeId);
    }

    private Path resolveNovelRootUnder(String dirName, Long novelId, Long volumeId) {
        return Paths.get(storageProperties.getLocalRoot()).toAbsolutePath().normalize()
                .resolve(Paths.get(dirName, String.valueOf(novelId), "volumes", String.valueOf(volumeId))).normalize();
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
}
