package com.acgn.controller;

import com.acgn.config.FileUploadProperties;
import com.acgn.service.storage.oss.OssStorageService;
import com.acgn.service.storage.support.OssKeyResolver;
import org.springframework.http.ResponseEntity;
import org.springframework.util.AntPathMatcher;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.HandlerMapping;

import javax.servlet.http.HttpServletRequest;
import java.net.URI;

@RestController
public class FileAccessController {

    private final FileUploadProperties fileProps;
    private final OssStorageService oss;
    private final OssKeyResolver keyResolver;

    private final AntPathMatcher matcher = new AntPathMatcher();

    public FileAccessController(FileUploadProperties fileProps, OssStorageService oss, OssKeyResolver keyResolver) {
        this.fileProps = fileProps;
        this.oss = oss;
        this.keyResolver = keyResolver;
    }

    /**
     * 统一处理 /avatars/** /covers/** /videos/** /comics/**
     * 读取：302 -> 预签名 GET URL
     * 下载：带 ?download=1 则 302 -> 预签名 下载 URL（Content-Disposition）
     */
    @GetMapping({"/avatars/**", "/covers/**", "/videos/**", "/comics/**"})
    public ResponseEntity<Void> access(HttpServletRequest request) {
        String path = (String) request.getAttribute(HandlerMapping.PATH_WITHIN_HANDLER_MAPPING_ATTRIBUTE);
        String pattern = (String) request.getAttribute(HandlerMapping.BEST_MATCHING_PATTERN_ATTRIBUTE);
        String filename = matcher.extractPathWithinPattern(pattern, path);

        boolean download = "1".equals(request.getParameter("download"));

        String dir = resolveDirByPattern(pattern);
        String objectKey = keyResolver.join(dir, filename);

        String url = download
                ? oss.presignDownloadUrl(objectKey, filename, 600)
                : oss.presignGetUrl(objectKey, 600);

        return ResponseEntity.status(302).location(URI.create(url)).build();
    }

    private String resolveDirByPattern(String pattern) {
        if (pattern.startsWith("/avatars/")) return fileProps.getAvatarPath();
        if (pattern.startsWith("/covers/")) return fileProps.getCoverPath();
        if (pattern.startsWith("/videos/")) return fileProps.getVideoPath();
        if (pattern.startsWith("/comics/")) return fileProps.getComicPath();
        // 兜底：不应该走到这里
        return fileProps.getAvatarPath();
    }
}
