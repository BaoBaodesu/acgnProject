package com.acgn.service.storage.video.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.acgn.config.FileUploadProperties;
import com.acgn.entity.VideoEpisode;
import com.acgn.entity.VideoMedia;
import com.acgn.service.storage.oss.OssStorageService;
import com.acgn.service.storage.support.OssKeyResolver;
import com.acgn.service.storage.support.StorageFileUtils;
import com.acgn.service.storage.support.StoragePathUtils;
import com.acgn.service.storage.support.VideoFileNamingStrategy;
import com.acgn.service.storage.video.VideoAssetType;
import com.acgn.service.storage.video.VideoStorageService;
import com.acgn.service.storage.video.VideoTranscodeService;
import com.acgn.service.video.VideoEpisodeService;
import com.acgn.service.video.VideoMediaService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.Locale;

@Slf4j
@Service
@RequiredArgsConstructor
public class VideoStorageServiceImpl implements VideoStorageService {

    private final FileUploadProperties props;
    private final VideoMediaService videoMediaService;
    private final VideoEpisodeService episodeService;
    private final VideoTranscodeService videoTranscodeService;
    private final OssStorageService ossStorageService;
    private final OssKeyResolver keyResolver;

    @Override
    public String saveVideo(MultipartFile file, Long contentId, String contentTitle,
                            Integer episodeNo, String quality, Integer durationSeconds) throws IOException {
        if (file == null || file.isEmpty()) {
            throw new IllegalArgumentException("上传文件为空");
        }
        if (contentId == null) {
            throw new IllegalArgumentException("animeId 不能为空");
        }
        if (episodeNo == null || episodeNo < 1) episodeNo = 1;
        Integer normalizedDuration = (durationSeconds != null && durationSeconds > 0)
                ? durationSeconds
                : null;

        Path base = Paths.get(props.getVideoPath()).toAbsolutePath().normalize();
        Path dir = base.resolve(String.valueOf(contentId)).resolve("ep" + episodeNo);
        Files.createDirectories(dir);

        String orig = StringUtils.cleanPath(file.getOriginalFilename() == null ? "video.mp4" : file.getOriginalFilename());
        String ext = StorageFileUtils.getExt(orig);
        if (!StringUtils.hasText(ext)) ext = "mp4";

        Path tempTarget = dir.resolve("upload_" + System.currentTimeMillis() + "." + ext);
        Files.copy(file.getInputStream(), tempTarget, StandardCopyOption.REPLACE_EXISTING);

        VideoTranscodeService.MediaInfo sourceInfo = videoTranscodeService.probeMedia(tempTarget);
        if (normalizedDuration == null && sourceInfo != null && sourceInfo.getDurationSeconds() != null) {
            normalizedDuration = sourceInfo.getDurationSeconds();
        }
        String codec = sourceInfo != null ? sourceInfo.getCodec() : null;
        Integer bitrateKbps = sourceInfo != null ? sourceInfo.getBitrateKbps() : null;

        String q = determineQuality(quality, sourceInfo, orig);

        String safe = VideoFileNamingStrategy.buildFileName(
                contentId,
                contentTitle,
                VideoAssetType.EPISODE,
                episodeNo,
                null,
                q,
                orig
        );

        // [本地存储-已停用] 保留原逻辑方便回滚
        /*
        Path target = dir.resolve(safe);
        if (!tempTarget.equals(target)) {
            Files.move(tempTarget, target, StandardCopyOption.REPLACE_EXISTING);
        }
        */
        Path target = tempTarget;

        String url = StoragePathUtils.normalizeUrl(props.getVideoAccessPath(), contentId, "ep" + episodeNo, safe);

        Long sizeBytes = Files.size(target);

        String dirFromUpload = Paths.get(props.getVideoPath(), String.valueOf(contentId), "ep" + episodeNo)
                .toString().replace("\\", "/");
        String objectKey = keyResolver.join(dirFromUpload, safe);

        // [OSS] 上传到 OSS（替代本地写盘）
        try (InputStream inputStream = Files.newInputStream(target)) {
            ossStorageService.put(inputStream, sizeBytes, file.getContentType(), objectKey);
        }

        Long episodeId = episodeService.lambdaQuery()
                .eq(VideoEpisode::getContentId, contentId)
                .eq(VideoEpisode::getEpNo, episodeNo)
                .oneOpt().map(VideoEpisode::getId).orElse(null);

        videoMediaService.remove(new LambdaQueryWrapper<VideoMedia>()
                .eq(VideoMedia::getContentId, contentId)
                .eq(VideoMedia::getEpisodeId, episodeId)
                .eq(VideoMedia::getQuality, q));

        VideoMedia m = new VideoMedia();
        m.setContentId(contentId);
        m.setEpisodeId(episodeId);
        m.setQuality(q);
        m.setCodec(codec);
        m.setBitrateKbps(bitrateKbps);
        m.setUrl(url);
        m.setSizeBytes(sizeBytes);
        m.setStatus(1);
        videoMediaService.save(m);

        videoMediaService.lambdaUpdate()
                .set(VideoMedia::getStatus, 0)
                .eq(VideoMedia::getContentId, contentId)
                .eq(VideoMedia::getEpisodeId, episodeId)
                .eq(VideoMedia::getQuality, q)
                .ne(VideoMedia::getId, m.getId())
                .update();

        if (episodeId != null && normalizedDuration != null) {
            episodeService.lambdaUpdate()
                    .set(VideoEpisode::getDurationSeconds, normalizedDuration)
                    .eq(VideoEpisode::getId, episodeId)
                    .update();
        }

        String baseName = safe;
        int dot = safe.lastIndexOf('.');
        if (dot > 0) {
            baseName = safe.substring(0, dot);
        }
        final Integer asyncDuration = normalizedDuration;
        final String asyncCodec = codec;
        final Integer asyncBitrate = bitrateKbps;
        final Integer sourceHeight = sourceInfo != null ? sourceInfo.getHeight() : null;
        videoTranscodeService.scheduleTranscodeVariants(target, dir, baseName, contentId, episodeId, episodeNo,
                asyncDuration, asyncCodec, asyncBitrate, q, sourceHeight);
        return url;
    }

    @Override
    public boolean deleteVideosByContentId(Long contentId) {
        if (contentId == null) {
            return false;
        }

        String accessPrefix = StoragePathUtils.normalizedAccessPrefix(props.getVideoAccessPath());
        videoMediaService.lambdaQuery()
                .eq(VideoMedia::getContentId, contentId)
                .list()
                .forEach(media -> {
                    String u = media.getUrl();
                    if (!StringUtils.hasText(u)) {
                        return;
                    }
                    String normalized = u.trim();
                    if (normalized.startsWith("//")) normalized = normalized.substring(1);
                    if (!normalized.startsWith("/")) normalized = "/" + normalized;
                    if (!normalized.startsWith(accessPrefix)) {
                        return;
                    }
                    String rel = normalized.substring(accessPrefix.length()).replaceFirst("^/+", "");
                    String objectKey = keyResolver.join(props.getVideoPath(), rel);
                    ossStorageService.delete(objectKey);
                });

        videoMediaService.remove(new LambdaQueryWrapper<VideoMedia>()
                .eq(VideoMedia::getContentId, contentId));

        // [本地存储-已停用] 保留原逻辑方便回滚
        /*
        Path base = Paths.get(props.getVideoPath()).toAbsolutePath().normalize();
        Path dir = base.resolve(String.valueOf(contentId)).normalize();

        if (!dir.startsWith(base)) {
            return false;
        }

        if (!Files.exists(dir)) {
            return true;
        }

        try (Stream<Path> walk = Files.walk(dir)) {
            walk.sorted(Comparator.reverseOrder()).forEach(path -> {
                try {
                    Files.deleteIfExists(path);
                } catch (IOException ignored) {
                }
            });
            return true;
        } catch (IOException e) {
            return false;
        }
        */

        return true;
    }

    private String determineQuality(String requestedQuality, VideoTranscodeService.MediaInfo sourceInfo, String fallbackName) {
        String normalized = normalizeQuality(requestedQuality);
        if ("DEFAULT".equals(normalized) && sourceInfo != null && sourceInfo.getHeight() != null) {
            Integer height = sourceInfo.getHeight();
            if (height >= 2160) {
                normalized = "4K";
            } else if (height >= 1440) {
                normalized = "1440P";
            } else if (height >= 1080) {
                normalized = "1080P";
            } else if (height >= 720) {
                normalized = "720P";
            } else if (height >= 480) {
                normalized = "480P";
            }
        }
        if ("DEFAULT".equals(normalized)) {
            normalized = normalizeQuality(StorageFileUtils.guessQualityByName(fallbackName));
        }
        return normalized;
    }

    private String normalizeQuality(String quality) {
        if (!StringUtils.hasText(quality)) {
            return "DEFAULT";
        }
        String normalized = quality.trim().toUpperCase(Locale.ROOT);
        return StringUtils.hasText(normalized) ? normalized : "DEFAULT";
    }
}
