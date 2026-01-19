package com.acgn.service.storage.cover.impl;

import com.acgn.config.FileUploadProperties;
import com.acgn.service.storage.cover.CoverStorageService;
import com.acgn.service.storage.oss.OssStorageService;
import com.acgn.service.storage.support.OssKeyResolver;
import com.acgn.service.storage.support.StorageFileUtils;
import com.acgn.service.storage.support.StoragePathUtils;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

@Service
@RequiredArgsConstructor
public class CoverStorageServiceImpl implements CoverStorageService {

    private final FileUploadProperties props;
    private final OssStorageService oss;
    private final OssKeyResolver keyResolver;

    @Override
    public String saveCover(MultipartFile file, String category, Long contentId, String fileNameHint) throws IOException {
        if (file == null || file.isEmpty()) {
            throw new IllegalArgumentException("上传文件为空");
        }
        String categoryDir = StringUtils.hasText(category) ? category : "default";

        String hint = StringUtils.hasText(fileNameHint) ? fileNameHint : "cover";
        String ext = StorageFileUtils.getExt(file.getOriginalFilename());
        if (!StringUtils.hasText(ext)) ext = "jpg";
        String stamp = DateTimeFormatter.ofPattern("yyyyMMddHHmmss").format(LocalDateTime.now());
        String safe = stamp + "_" + StorageFileUtils.sanitizeForFileName(hint, "cover") + "." + ext;

        String objectDir = props.getCoverPath() + "/" + categoryDir;
        String objectKey = keyResolver.join(objectDir, safe);
        oss.upload(file.getInputStream(), file.getSize(), file.getOriginalFilename(), file.getContentType(), objectKey);

        // ============================
        // 已迁移到 OSS：本地落盘逻辑禁用（保留作回滚）
        // ============================
        /*
        Path base = Paths.get(props.getCoverPath()).toAbsolutePath().normalize();
        Path dir = base.resolve(categoryDir);
        Files.createDirectories(dir);
        Path target = dir.resolve(safe);
        Files.copy(file.getInputStream(), target, StandardCopyOption.REPLACE_EXISTING);
        */

        return StoragePathUtils.normalizeUrl(props.getCoverAccessPath(), category, safe);
    }

    @Override
    public boolean deleteCoverByUrl(String coverUrl) {
        if (!StringUtils.hasText(coverUrl)) return false;

        String accessPrefix = StoragePathUtils.normalizedAccessPrefix(props.getCoverAccessPath());
        String u = coverUrl.trim();
        if (u.startsWith("//")) u = u.substring(1);
        if (!u.startsWith("/")) u = "/" + u;

        if (!u.startsWith(accessPrefix)) {
            return false;
        }

        String rel = u.substring(accessPrefix.length());
        rel = rel.replaceFirst("^/+", "");

        String objectDir = props.getCoverPath() + "/" + rel.substring(0, Math.max(rel.lastIndexOf('/'), 0));
        String filename = rel.substring(rel.lastIndexOf('/') + 1);
        String objectKey = keyResolver.join(objectDir, filename);
        oss.delete(objectKey);
        return true;

        // ============================
        // 已迁移到 OSS：本地删除逻辑禁用（保留作回滚）
        // ============================
        /*
        Path base = Paths.get(props.getCoverPath()).toAbsolutePath().normalize();
        Path target = base.resolve(rel).normalize();

        if (!target.startsWith(base)) {
            return false;
        }

        try {
            return Files.deleteIfExists(target);
        } catch (IOException e) {
            return false;
        }
        */
    }
}
