package com.acgn.service.storage.video.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.acgn.config.StorageProperties;
import com.acgn.entity.VideoEpisode;
import com.acgn.entity.VideoMedia;
import com.acgn.service.storage.local.LocalStorageService;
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
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Comparator;
import java.util.Locale;
import java.util.stream.Stream;

@Slf4j
@Service
@RequiredArgsConstructor
public class VideoStorageServiceImpl implements VideoStorageService {

    private static final DateTimeFormatter DATE_FORMATTER = DateTimeFormatter.BASIC_ISO_DATE;

    private final StorageProperties storageProperties;
    private final VideoMediaService videoMediaService;
    private final VideoEpisodeService episodeService;
    private final VideoTranscodeService videoTranscodeService;
    private final LocalStorageService localStorageService;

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

        Path base = Paths.get(storageProperties.getLocalRoot()).toAbsolutePath().normalize();
        Path dir = base.resolve("video")
                .resolve(String.valueOf(contentId))
                .resolve("ep" + episodeNo)
                .resolve(LocalDate.now().format(DATE_FORMATTER));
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

        Path target = dir.resolve(safe);
        if (!tempTarget.equals(target)) {
            Files.move(tempTarget, target, StandardCopyOption.REPLACE_EXISTING);
        }

        String relativePath = buildRelativePath(target);
        String url = StoragePathUtils.normalizeUrl(storageProperties.getPublicPrefix(), relativePath);

        Long sizeBytes = Files.size(target);

        Long episodeId = episodeService.lambdaQuery()
                .eq(VideoEpisode::getContentId, contentId)
                .eq(VideoEpisode::getEpNo, episodeNo)
                .oneOpt().map(VideoEpisode::getId).orElse(null);

        videoMediaService.lambdaQuery()
                .eq(VideoMedia::getContentId, contentId)
                .eq(VideoMedia::getEpisodeId, episodeId)
                .eq(VideoMedia::getQuality, q)
                .list()
                .stream()
                .map(VideoMedia::getUrl)
                .filter(StringUtils::hasText)
                .forEach(this::deleteByUrl);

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

        videoMediaService.lambdaQuery()
                .eq(VideoMedia::getContentId, contentId)
                .list()
                .stream()
                .map(VideoMedia::getUrl)
                .filter(StringUtils::hasText)
                .forEach(this::deleteByUrl);

        videoMediaService.remove(new LambdaQueryWrapper<VideoMedia>()
                .eq(VideoMedia::getContentId, contentId));

        Path base = Paths.get(storageProperties.getLocalRoot()).toAbsolutePath().normalize();
        Path dir = base.resolve("video").resolve(String.valueOf(contentId)).normalize();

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
            Path legacy = base.resolve("video").resolve(String.valueOf(contentId)).normalize();
            if (legacy.startsWith(base) && Files.exists(legacy)) {
                try (Stream<Path> walk2 = Files.walk(legacy)) {
                    walk2.sorted(Comparator.reverseOrder()).forEach(p -> {
                        try {
                            Files.deleteIfExists(p);
                        } catch (IOException ignored) {
                        }
                    });
                } catch (IOException ignored) {
                }
            }
            return true;
        } catch (IOException e) {
            return false;
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean deleteVideosByEpisodeId(Long episodeId) {
        if (episodeId == null) {
            return false;
        }
        VideoEpisode episode = episodeService.getById(episodeId);
        if (episode == null) {
            return false;
        }

        Long contentId = episode.getContentId();
        Integer epNo = episode.getEpNo();
        boolean deleted = false;

        videoMediaService.lambdaQuery()
                .eq(VideoMedia::getEpisodeId, episodeId)
                .list()
                .stream()
                .map(VideoMedia::getUrl)
                .filter(StringUtils::hasText)
                .forEach(this::deleteByUrl);

        deleted = videoMediaService.remove(new LambdaQueryWrapper<VideoMedia>()
                .eq(VideoMedia::getEpisodeId, episodeId)) || deleted;

        if (contentId != null && epNo != null) {
            Path base = Paths.get(storageProperties.getLocalRoot()).toAbsolutePath().normalize();
            Path dir = base.resolve("video").resolve(String.valueOf(contentId)).resolve("ep" + epNo).normalize();
            deleted = deleteDirIfExists(base, dir) || deleted;

            Path legacyDir = base.resolve("videos").resolve(String.valueOf(contentId)).resolve("ep" + epNo).normalize();
            deleted = deleteDirIfExists(base, legacyDir) || deleted;
        }

        return deleted;
    }

    private boolean deleteDirIfExists(Path base, Path dir) {
        if (dir == null || !dir.startsWith(base) || !Files.exists(dir)) {
            return false;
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

    private void deleteByUrl(String url) {
        String relativePath = resolveRelativePath(url);
        if (relativePath == null) {
            return;
        }
        try {
            localStorageService.delete(relativePath);
        } catch (IOException ignored) {
        }
    }

    private String buildRelativePath(Path file) {
        Path base = Paths.get(storageProperties.getLocalRoot()).toAbsolutePath().normalize();
        Path rel = base.relativize(file.toAbsolutePath().normalize());
        return "/" + rel.toString().replace("\\", "/");
    }

    private String resolveRelativePath(String url) {
        if (!StringUtils.hasText(url)) {
            return null;
        }
        String prefix = StoragePathUtils.normalizedAccessPrefix(storageProperties.getPublicPrefix());
        String value = url.trim();
        if (value.startsWith("//")) value = value.substring(1);
        if (!value.startsWith("/")) value = "/" + value;
        if (value.startsWith(prefix)) {
            String rel = value.substring(prefix.length()).replaceFirst("^/+", "");
            return "/" + rel;
        }
        if (value.startsWith("/video/") || value.startsWith("/videos/")) {
            return value;
        }
        return null;
    }
}
