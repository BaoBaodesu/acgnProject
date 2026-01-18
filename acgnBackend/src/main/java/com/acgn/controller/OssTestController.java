package com.acgn.controller;

import com.acgn.config.FileUploadProperties;
import com.acgn.service.storage.oss.OssStorageService;
import com.acgn.service.storage.support.OssKeyResolver;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.UUID;

@RestController
@RequestMapping("/test/oss")
public class OssTestController {

    private final OssStorageService ossStorageService;
    private final OssKeyResolver keyResolver;
    private final FileUploadProperties fileUploadProperties;

    public OssTestController(OssStorageService ossStorageService,
                             OssKeyResolver keyResolver,
                             FileUploadProperties fileUploadProperties) {
        this.ossStorageService = ossStorageService;
        this.keyResolver = keyResolver;
        this.fileUploadProperties = fileUploadProperties;
    }

    @PostMapping("/upload")
    public String upload(@RequestParam("file") MultipartFile file) throws IOException {
        String originalFilename = file.getOriginalFilename();
        String filename = (originalFilename == null || originalFilename.isBlank())
                ? UUID.randomUUID().toString()
                : originalFilename;
        String objectKey = keyResolver.join(fileUploadProperties.getAvatarPath(), filename);
        ossStorageService.put(file.getInputStream(), file.getSize(), file.getContentType(), objectKey);
        // 私有桶建议返回临时访问 URL 方便你直接浏览器打开验证
        return ossStorageService.presignGetUrl(objectKey, 600);
    }
}
