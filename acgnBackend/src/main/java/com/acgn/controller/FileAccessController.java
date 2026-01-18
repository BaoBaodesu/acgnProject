package com.acgn.controller;

import com.acgn.config.FileUploadProperties;
import com.acgn.service.storage.oss.OssStorageService;
import com.acgn.service.storage.support.OssKeyResolver;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

import javax.servlet.http.HttpServletRequest;
import java.net.URI;

@RestController
public class FileAccessController {

    private final FileUploadProperties fileProps;
    private final OssStorageService oss;
    private final OssKeyResolver keyResolver;

    public FileAccessController(FileUploadProperties fileProps, OssStorageService oss, OssKeyResolver keyResolver) {
        this.fileProps = fileProps;
        this.oss = oss;
        this.keyResolver = keyResolver;
    }

    @GetMapping("/avatars/{filename:.+}")
    public ResponseEntity<Void> avatar(@PathVariable String filename) {
        String objectKey = keyResolver.join(fileProps.getAvatarPath(), filename);
        String url = oss.presignGetUrl(objectKey, 600);
        return ResponseEntity.status(302).location(URI.create(url)).build();
    }

    @GetMapping("/covers/**")
    public ResponseEntity<Void> cover(HttpServletRequest request) {
        String filename = resolveSubPath(request, "/covers/");
        String objectKey = keyResolver.join(fileProps.getCoverPath(), filename);
        String url = oss.presignGetUrl(objectKey, 600);
        return ResponseEntity.status(302).location(URI.create(url)).build();
    }

    @GetMapping("/videos/**")
    public ResponseEntity<Void> video(HttpServletRequest request) {
        String filename = resolveSubPath(request, "/videos/");
        String objectKey = keyResolver.join(fileProps.getVideoPath(), filename);
        String url = oss.presignGetUrl(objectKey, 600);
        return ResponseEntity.status(302).location(URI.create(url)).build();
    }

    @GetMapping("/comics/**")
    public ResponseEntity<Void> comic(HttpServletRequest request) {
        String filename = resolveSubPath(request, "/comics/");
        String objectKey = keyResolver.join(fileProps.getComicPath(), filename);
        String url = oss.presignGetUrl(objectKey, 600);
        return ResponseEntity.status(302).location(URI.create(url)).build();
    }

    @GetMapping("/download/{type}/**")
    public ResponseEntity<Void> downloadNested(@PathVariable String type, HttpServletRequest request) {
        String dir;
        switch (type) {
            case "avatar":
                dir = fileProps.getAvatarPath();
                break;
            case "cover":
                dir = fileProps.getCoverPath();
                break;
            case "video":
                dir = fileProps.getVideoPath();
                break;
            case "comic":
                dir = fileProps.getComicPath();
                break;
            default:
                return ResponseEntity.notFound().build();
        }
        String filename = resolveSubPath(request, "/download/" + type + "/");
        String objectKey = keyResolver.join(dir, filename);
        String url = oss.presignDownloadUrl(objectKey, filename, 600);
        return ResponseEntity.status(302).location(URI.create(url)).build();
    }

    private String resolveSubPath(HttpServletRequest request, String prefix) {
        String uri = request.getRequestURI();
        if (uri == null) {
            return "";
        }
        int idx = uri.indexOf(prefix);
        if (idx < 0) {
            return "";
        }
        String sub = uri.substring(idx + prefix.length());
        if (sub.startsWith("/")) {
            sub = sub.substring(1);
        }
        return sub;
    }
}
