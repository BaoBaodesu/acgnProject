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
    public boolean deleteNovelRaw(Long novelId) throws IOException {
        if (novelId == null) {
            return false;
        }
        Path base = Paths.get(storageProperties.getLocalRoot()).toAbsolutePath().normalize();
        Path target = base.resolve(Paths.get("novel", "raw", String.valueOf(novelId))).normalize();
        if (!target.startsWith(base)) {
            throw new IllegalArgumentException("非法路径");
        }
        if (!Files.exists(target)) {
            return false;
        }
        deleteDirectoryRecursively(target);
        return true;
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
