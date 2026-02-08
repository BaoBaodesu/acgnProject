package com.acgn.service.storage.cover.impl;

import com.acgn.config.StorageProperties;
import com.acgn.service.storage.cover.CoverStorageService;
import com.acgn.service.storage.local.LocalStorageService;
import com.acgn.service.storage.support.StorageFileUtils;
import com.acgn.service.storage.support.StoragePathUtils;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class CoverStorageServiceImpl implements CoverStorageService {

    private final StorageProperties storageProperties;
    private final LocalStorageService localStorageService;

    @Override
    public String saveCover(MultipartFile file, String category, Long contentId, String fileNameHint) throws IOException {
        if (file == null || file.isEmpty()) {
            throw new IllegalArgumentException("上传文件为空");
        }
        String categoryDir = StringUtils.hasText(category) ? category.trim().toLowerCase() : "default";

        String hint = StringUtils.hasText(fileNameHint) ? fileNameHint : "cover";
        String ext = StorageFileUtils.getExt(file.getOriginalFilename());
        if (!StringUtils.hasText(ext)) ext = "jpg";
        String stamp = DateTimeFormatter.ofPattern("yyyyMMddHHmmss").format(LocalDateTime.now());
        String safe = stamp + "_" + StorageFileUtils.sanitizeForFileName(hint, "cover") + "." + ext;

        String idSegment = resolveIdSegment(contentId);
        String relativePath = localStorageService.save(file, "covers/" + categoryDir + "/" + idSegment, safe);

        return StoragePathUtils.normalizeUrl(storageProperties.getPublicPrefix(), relativePath);
    }

    @Override
    public boolean deleteCoverByUrl(String coverUrl) {
        if (!StringUtils.hasText(coverUrl)) return false;

        String relativePath = resolveRelativePath(coverUrl);
        if (relativePath == null) {
            return false;
        }
        try {
            localStorageService.delete(relativePath);
            return true;
        } catch (IOException e) {
            return false;
        }
    }

    private String resolveRelativePath(String url) {
        String prefix = StoragePathUtils.normalizedAccessPrefix(storageProperties.getPublicPrefix());
        String u = url.trim();
        if (u.startsWith("//")) u = u.substring(1);
        if (!u.startsWith("/")) u = "/" + u;
        if (u.startsWith(prefix)) {
            String rel = u.substring(prefix.length()).replaceFirst("^/+", "");
            return "/" + rel;
        }
        if (u.startsWith("/covers/") || u.startsWith("/images/covers/") || u.startsWith("/cocers/")) {
            return u;
        }
        return null;
    }

    private String resolveIdSegment(Long contentId) {
        if (contentId != null && contentId > 0) {
            return String.valueOf(contentId);
        }
        return "temp-" + UUID.randomUUID().toString().replace("-", "");
    }
}
