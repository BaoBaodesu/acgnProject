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

        String safeName = StorageFileUtils.sanitizeForFileName(hint, "cover");
        String idSegment = contentId == null ? "0" : String.valueOf(contentId);

        String safeFileName;
        // game-news: 统一放在 cover/game-news/{id} 目录下，文件名保持时间戳+安全名，后续由业务层按 id_名称_图片N 规则重命名
        if ("game-news".equals(categoryDir)) {
            safeFileName = stamp + "_" + safeName + "." + ext;
        } else {
            safeFileName = stamp + "_" + safeName + "." + ext;
        }

        String relativePath = localStorageService.saveWithoutDate(file, "cover/" + categoryDir + "/" + idSegment, safeFileName);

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
        if (u.startsWith("/cover/")
                || u.startsWith("/covers/")
                || u.startsWith("/images/covers/")
                || u.startsWith("/cocers/")) {
            return u;
        }
        return null;
    }
}
