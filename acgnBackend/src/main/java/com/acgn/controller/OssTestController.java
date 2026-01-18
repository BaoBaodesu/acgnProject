package com.acgn.controller;

import com.acgn.service.storage.oss.OssStorageService;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;

@RestController
@RequestMapping("/test/oss")
public class OssTestController {

    private final OssStorageService ossStorageService;

    public OssTestController(OssStorageService ossStorageService) {
        this.ossStorageService = ossStorageService;
    }

    @PostMapping("/upload")
    public String upload(@RequestParam("file") MultipartFile file) throws IOException {
        String objectKey = ossStorageService.upload(
                file.getInputStream(),
                file.getSize(),
                file.getOriginalFilename(),
                file.getContentType()
        );
        // 私有桶建议返回临时访问 URL 方便你直接浏览器打开验证
        return ossStorageService.presignGetUrl(objectKey, 600);
    }
}
