package com.acgn.controller;

import com.acgn.config.FileUploadProperties;
import com.acgn.entity.Content;
import com.acgn.entity.VideoEpisode;
import com.acgn.entity.VideoMedia;
import com.acgn.mapper.ContentMapper;
import com.acgn.mapper.VideoEpisodeMapper;
import com.acgn.service.storage.oss.OssStorageService;
import com.acgn.service.storage.support.OssKeyResolver;
import com.acgn.service.storage.support.StorageFileUtils;
import com.acgn.service.video.VideoMediaService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.util.AntPathMatcher;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.HandlerMapping;

import javax.servlet.http.HttpServletRequest;
import java.net.URI;
import java.util.List;
import java.util.Locale;

@RestController
public class FileAccessController {
    private static final Logger log = LoggerFactory.getLogger(FileAccessController.class);

    private final FileUploadProperties fileProps;
    private final OssStorageService oss;
    private final OssKeyResolver keyResolver;
    private final ContentMapper contentMapper;
    private final VideoMediaService videoMediaService;
    private final VideoEpisodeMapper videoEpisodeMapper;

    private final AntPathMatcher matcher = new AntPathMatcher();

    public FileAccessController(FileUploadProperties fileProps,
                                OssStorageService oss,
                                OssKeyResolver keyResolver,
                                ContentMapper contentMapper,
                                VideoMediaService videoMediaService,
                                VideoEpisodeMapper videoEpisodeMapper) {
        this.fileProps = fileProps;
        this.oss = oss;
        this.keyResolver = keyResolver;
        this.contentMapper = contentMapper;
        this.videoMediaService = videoMediaService;
        this.videoEpisodeMapper = videoEpisodeMapper;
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

        String downloadFilename = filename;
        if (download && pattern.startsWith("/videos/")) {
            downloadFilename = resolveVideoDownloadFilename(path, filename);
        }

        String url = download
                ? oss.presignDownloadUrl(objectKey, downloadFilename, 600)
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

    private String resolveVideoDownloadFilename(String requestPath, String filename) {
        List<VideoMedia> mediaList = videoMediaService.lambdaQuery()
                .eq(VideoMedia::getUrl, requestPath)
                .orderByDesc(VideoMedia::getId)
                .list();
        VideoMedia media = mediaList.isEmpty() ? null : mediaList.get(0);

        log.warn("resolveVideoDownloadFilename hit={}, requestPath={}, filename={}, contentId={}, episodeId={}, quality={}",
                mediaList.size(),
                requestPath,
                filename,
                media != null ? media.getContentId() : null,
                media != null ? media.getEpisodeId() : null,
                media != null ? media.getQuality() : null);

        Long contentId = media != null ? media.getContentId() : parseContentId(filename);
        String title = null;
        if (contentId != null) {
            Content content = contentMapper.selectById(contentId);
            if (content != null) {
                title = content.getTitle();
            }
        }
        Integer epNo = null;
        if (media != null && media.getEpisodeId() != null) {
            VideoEpisode episode = videoEpisodeMapper.selectById(media.getEpisodeId());
            if (episode != null) {
                epNo = episode.getEpNo();
            }
        }
        if (epNo == null) {
            epNo = parseEpisodeNo(filename);
        }

        String quality = media != null ? media.getQuality() : null;
        if (!StringUtils.hasText(quality)) {
            quality = StorageFileUtils.guessQualityByName(filename);
        }
        if (!StringUtils.hasText(quality) || "DEFAULT".equalsIgnoreCase(quality)) {
            quality = "默认";
        } else {
            quality = quality.toUpperCase(Locale.ROOT);
        }

        StringBuilder base = new StringBuilder();
        if (StringUtils.hasText(title)) {
            base.append(title);
        } else {
            base.append("番剧");
        }
        if (epNo != null) {
            base.append("第").append(epNo).append("集");
        }
        base.append(quality);

        String sanitized = StorageFileUtils.sanitizeForFileName(base.toString(), "video");
        String ext = StorageFileUtils.getExt(filename);
        if (!StringUtils.hasText(ext)) {
            ext = "mp4";
        }
        return sanitized + "." + ext;
    }

    private Long parseContentId(String filename) {
        if (!StringUtils.hasText(filename)) {
            return null;
        }
        String[] parts = filename.split("/");
        if (parts.length == 0) {
            return null;
        }
        try {
            return Long.valueOf(parts[0]);
        } catch (NumberFormatException ex) {
            return null;
        }
    }

    private Integer parseEpisodeNo(String filename) {
        if (!StringUtils.hasText(filename)) {
            return null;
        }
        String[] parts = filename.split("/");
        for (String part : parts) {
            if (!StringUtils.hasText(part)) {
                continue;
            }
            String lower = part.toLowerCase(Locale.ROOT);
            if (lower.startsWith("ep")) {
                String digits = lower.substring(2).replaceAll("[^0-9]", "");
                if (StringUtils.hasText(digits)) {
                    try {
                        return Integer.parseInt(digits);
                    } catch (NumberFormatException ignored) {
                        return null;
                    }
                }
            }
        }
        return null;
    }
}
