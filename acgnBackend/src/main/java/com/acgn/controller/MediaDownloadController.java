package com.acgn.controller;

import com.acgn.config.StorageProperties;
import com.acgn.service.storage.local.LocalStorageService;
import com.acgn.service.storage.support.StoragePathUtils;
import org.springframework.core.io.InputStreamResource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.io.IOException;
import java.io.InputStream;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;

@RestController
public class MediaDownloadController {

    private final LocalStorageService localStorageService;
    private final StorageProperties storageProperties;

    public MediaDownloadController(LocalStorageService localStorageService, StorageProperties storageProperties) {
        this.localStorageService = localStorageService;
        this.storageProperties = storageProperties;
    }

    @GetMapping("/media/download")
    public ResponseEntity<InputStreamResource> download(@RequestParam("path") String path) throws IOException {
        String relativePath = normalizePath(path);
        if (!StringUtils.hasText(relativePath) || relativePath.contains("..")) {
            return ResponseEntity.badRequest().build();
        }
        InputStream stream = localStorageService.open(relativePath);
        String filename = resolveFilename(relativePath);
        String encoded = URLEncoder.encode(filename, StandardCharsets.UTF_8.name()).replace("+", "%20");
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        "attachment; filename=\"" + encoded + "\"; filename*=UTF-8''" + encoded)
                .contentType(MediaType.APPLICATION_OCTET_STREAM)
                .body(new InputStreamResource(stream));
    }

    private String normalizePath(String path) {
        if (!StringUtils.hasText(path)) {
            return null;
        }
        String prefix = StoragePathUtils.normalizedAccessPrefix(storageProperties.getPublicPrefix());
        String value = path.trim();
        if (value.startsWith("//")) value = value.substring(1);
        if (!value.startsWith("/")) value = "/" + value;
        if (value.startsWith(prefix)) {
            value = value.substring(prefix.length());
        }
        value = value.replaceFirst("^/+", "");
        return "/" + value;
    }

    private String resolveFilename(String relativePath) {
        String value = relativePath;
        if (value == null) {
            return "download";
        }
        int idx = value.lastIndexOf('/');
        if (idx >= 0 && idx + 1 < value.length()) {
            return value.substring(idx + 1);
        }
        return value;
    }
}
