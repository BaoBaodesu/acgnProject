package com.acgn.service.storage.novel.impl;

import com.acgn.config.FileUploadProperties;
import com.acgn.service.storage.oss.OssStorageService;
import com.acgn.service.storage.support.OssKeyResolver;
import com.acgn.service.storage.novel.NovelStorageService;
import com.acgn.service.storage.support.StorageFileUtils;
import com.acgn.service.storage.support.StoragePathUtils;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Paths;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

@Service
@RequiredArgsConstructor
public class NovelStorageServiceImpl implements NovelStorageService {

    private final FileUploadProperties props;
    private final OssStorageService ossStorageService;
    private final OssKeyResolver keyResolver;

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

        String dirFromUpload = Paths.get(props.getNovelRawPath(), String.valueOf(novelId)).toString().replace("\\", "/");
        String objectKey = keyResolver.join(dirFromUpload, filename);

        // [OSS] 上传到 OSS（替代本地写盘）
        ossStorageService.put(file.getInputStream(), file.getSize(), file.getContentType(), objectKey);

        // [本地存储-已停用] 保留原逻辑方便回滚
        /*
        Path base = Paths.get(props.getNovelRawPath()).toAbsolutePath().normalize();
        Path dir = base.resolve(String.valueOf(novelId));
        Files.createDirectories(dir);

        Path target = dir.resolve(filename);
        Files.copy(file.getInputStream(), target, StandardCopyOption.REPLACE_EXISTING);
        */

        return StoragePathUtils.normalizeUrl("/novel/raw", novelId, filename);
    }
}
