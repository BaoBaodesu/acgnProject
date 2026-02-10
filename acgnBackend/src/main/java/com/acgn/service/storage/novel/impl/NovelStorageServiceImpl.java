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
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Comparator;
import java.util.stream.Stream;

@Service
@RequiredArgsConstructor
public class NovelStorageServiceImpl implements NovelStorageService {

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
    public String saveNovelVolumeRaw(MultipartFile file, Long novelId, Long volumeId, String fileNameHint) throws IOException {
        if (file == null || file.isEmpty()) {
            throw new IllegalArgumentException("上传文件为空");
        }
        if (novelId == null || volumeId == null) {
            throw new IllegalArgumentException("缺少小说或卷ID");
        }
        String safeName = StringUtils.hasText(fileNameHint) ? fileNameHint : "book";
        safeName = StorageFileUtils.sanitizeForFileName(safeName, "book");
        String filename = safeName + ".epub";
        String relativePath = localStorageService.saveWithoutDate(file,
                "novel/raw/" + novelId + "/volumes/" + volumeId,
                filename);
        return StoragePathUtils.normalizeUrl(storageProperties.getPublicPrefix(), relativePath);
    }

    @Override
    public Path ensureNovelVolumeExtractDir(Long novelId, Long volumeId) throws IOException {
        Path extractRoot = resolveNovelVolumeExtractRoot(novelId, volumeId);
        if (Files.exists(extractRoot)) {
            deleteDirectoryRecursively(extractRoot);
        }
        Files.createDirectories(extractRoot);
        return extractRoot;
    }

    @Override
    public Path resolveNovelVolumeExtractRoot(Long novelId, Long volumeId) {
        Path base = Paths.get(storageProperties.getLocalRoot()).toAbsolutePath().normalize();
        Path target = base.resolve(Paths.get("novel", "epub", String.valueOf(novelId), "volumes", String.valueOf(volumeId))).normalize();
        if (!target.startsWith(base)) {
            throw new IllegalArgumentException("非法路径");
        }
        return target;
    }

    @Override
    public boolean deleteNovelVolumeAssets(Long novelId, Long volumeId) throws IOException {
        if (novelId == null || volumeId == null) {
            return false;
        }
        Path raw = resolveSafePath(Paths.get("novel", "raw", String.valueOf(novelId), "volumes", String.valueOf(volumeId)));
        Path extract = resolveNovelVolumeExtractRoot(novelId, volumeId);
        if (Files.exists(raw)) {
            deleteDirectoryRecursively(raw);
        }
        if (Files.exists(extract)) {
            deleteDirectoryRecursively(extract);
        }
        return true;
    }

    @Override
    public boolean deleteNovelRaw(Long novelId) throws IOException {
        if (novelId == null) {
            return false;
        }
        Path target = resolveSafePath(Paths.get("novel", "raw", String.valueOf(novelId)));
        if (!Files.exists(target)) {
            return false;
        }
        deleteDirectoryRecursively(target);
        return true;
    }

    private Path resolveSafePath(Path relative) {
        Path base = Paths.get(storageProperties.getLocalRoot()).toAbsolutePath().normalize();
        Path target = base.resolve(relative).normalize();
        if (!target.startsWith(base)) {
            throw new IllegalArgumentException("非法路径");
        }
        return target;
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
