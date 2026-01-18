package com.acgn.service.storage.video.impl;

import com.acgn.config.FileUploadProperties;
import com.acgn.entity.VideoEpisode;
import com.acgn.entity.VideoMedia;
import com.acgn.service.storage.oss.OssStorageService;
import com.acgn.service.storage.support.OssKeyResolver;
import com.acgn.service.storage.support.StoragePathUtils;
import com.acgn.service.storage.video.VideoTranscodeService;
import com.acgn.service.video.VideoEpisodeService;
import com.acgn.service.video.VideoMediaService;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import javax.annotation.PostConstruct;
import javax.annotation.PreDestroy;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Slf4j
@Service
@RequiredArgsConstructor
public class VideoTranscodeServiceImpl implements VideoTranscodeService {

    private static final ObjectMapper OBJECT_MAPPER = new ObjectMapper();

    private final FileUploadProperties props;
    private final VideoMediaService videoMediaService;
    private final VideoEpisodeService episodeService;
    private final OssStorageService ossStorageService;
    private final OssKeyResolver keyResolver;

    private ExecutorService transcodeExecutor;
    private final ConcurrentHashMap<String, ProgressEntry> progressMap = new ConcurrentHashMap<>();
    private static final long PROGRESS_TTL_MILLIS = TimeUnit.MINUTES.toMillis(30);
    private static final Pattern TIME_PATTERN = Pattern.compile("time=([0-9]{2}):([0-9]{2}):([0-9]{2}(?:\\.[0-9]{1,6})?)");

    @PostConstruct
    public void initTranscodePool() {
        transcodeExecutor = Executors.newFixedThreadPool(resolveThreadPoolSize(props.getTranscodeThreadPoolSize()));
    }

    @PreDestroy
    public void shutdownTranscodePool() {
        shutdownExecutor(transcodeExecutor);
    }

    @Override
    public void scheduleTranscodeVariants(Path source, Path dir, String baseName,
                                          Long contentId, Long episodeId, Integer episodeNo,
                                          Integer durationSeconds, String codec, Integer bitrateKbps,
                                          String originalQuality, Integer sourceHeight) {
        if (!StringUtils.hasText(props.getFfmpegPath())) {
            log.warn("未配置 ffmpegPath，跳过转码: {}", source);
            return;
        }
        if (transcodeExecutor == null) {
            log.warn("转码线程池未初始化，使用当前线程执行");
            transcodeExecutor = Executors.newSingleThreadExecutor();
        }
        String normalizedQuality = StringUtils.hasText(originalQuality)
                ? originalQuality.trim().toUpperCase(Locale.ROOT)
                : null;
        Integer qualityHeight = resolveQualityHeight(normalizedQuality, sourceHeight);
        List<TranscodeTarget> targets = Arrays.asList(
                new TranscodeTarget("1080P", 1080),
                new TranscodeTarget("720P", 720),
                new TranscodeTarget("480P", 480)
        );
        for (TranscodeTarget target : targets) {
            if (normalizedQuality != null && normalizedQuality.equals(target.getQuality().toUpperCase(Locale.ROOT))) {
                log.debug("原视频已是目标清晰度({})，跳过转码", target.getQuality());
                markProgress(contentId, episodeId, target.getQuality(), 100,
                        "success", "已存在该清晰度");
                continue;
            }
            if (qualityHeight != null && qualityHeight <= target.getHeight()) {
                log.info("原视频清晰度 {} (高度 {} )，跳过不会降级的目标 {}", normalizedQuality, qualityHeight, target.getQuality());
                markProgress(contentId, episodeId, target.getQuality(), 100,
                        "success", "源清晰度低于/等于目标，已跳过");
                continue;
            }
            Path output = dir.resolve(baseName + "_" + target.getQuality() + ".mp4");
            markProgress(contentId, episodeId, target.getQuality(), 0, "pending", "等待转码");
            Runnable task = () -> transcodeVariant(source, output, target, contentId, episodeId,
                    episodeNo, durationSeconds, codec, bitrateKbps);
            try {
                transcodeExecutor.submit(task);
            } catch (Exception ex) {
                log.error("提交转码任务失败: {} -> {}", source, output, ex);
                task.run();
            }
        }
    }

    @Override
    public MediaInfo probeMedia(Path file) {
        if (!StringUtils.hasText(props.getFfprobePath())) {
            return null;
        }
        try {
            ProcessBuilder pb = new ProcessBuilder(
                    props.getFfprobePath(),
                    "-v", "error",
                    "-select_streams", "v:0",
                    "-show_entries", "stream=codec_name,bit_rate,width,height:format=duration,bit_rate",
                    "-of", "json",
                    file.toAbsolutePath().toString()
            );
            pb.redirectErrorStream(true);
            Process process = pb.start();
            String output;
            try {
                output = readProcessOutput(process);
            } finally {
                try {
                    process.getOutputStream().close();
                } catch (IOException ignored) {
                }
            }
            int exit = process.waitFor();
            if (exit != 0) {
                log.warn("FFprobe 获取信息失败 (exit={}): {}\n{}", exit, file, output);
                return null;
            }

            JsonNode root = OBJECT_MAPPER.readTree(output);
            MediaInfo info = new MediaInfo();
            if (root.has("streams") && root.get("streams").isArray() && root.get("streams").size() > 0) {
                JsonNode stream = root.get("streams").get(0);
                if (stream.hasNonNull("codec_name")) {
                    info.setCodec(stream.get("codec_name").asText());
                }
                if (stream.hasNonNull("bit_rate")) {
                    info.setBitrateKbps(parseBitrate(stream.get("bit_rate").asText()));
                }
                if (stream.hasNonNull("height")) {
                    info.setHeight(parseIntSafe(stream.get("height").asText()));
                }
            }
            if (root.has("format")) {
                JsonNode format = root.get("format");
                if (format.hasNonNull("duration")) {
                    String durationText = format.get("duration").asText();
                    try {
                        double seconds = Double.parseDouble(durationText);
                        info.setDurationSeconds((int) Math.round(seconds));
                    } catch (NumberFormatException ignored) {
                    }
                }
                if (format.hasNonNull("bit_rate") && info.getBitrateKbps() == null) {
                    info.setBitrateKbps(parseBitrate(format.get("bit_rate").asText()));
                }
            }
            return info;
        } catch (IOException | InterruptedException e) {
            if (e instanceof InterruptedException) {
                Thread.currentThread().interrupt();
            }
            log.error("FFprobe 获取媒体信息异常: {}", file, e);
            return null;
        }
    }

    private void transcodeVariant(Path source, Path output, TranscodeTarget target, Long contentId,
                                  Long episodeId, Integer episodeNo, Integer durationSeconds,
                                  String codec, Integer bitrateKbps) {
        try {
            if (!Files.exists(source)) {
                log.error("源文件不存在，无法转码: {}", source);
                markProgress(contentId, episodeId, target.getQuality(), 0, "failed", "源文件不存在");
                return;
            }
            if (Files.exists(output)) {
                log.info("转码目标已存在，跳过: {}", output);
                markProgress(contentId, episodeId, target.getQuality(), 100, "success", "已存在输出文件");
                return;
            }
            Files.createDirectories(output.getParent());

            String ffmpeg = props.getFfmpegPath();
            ProcessBuilder pb = new ProcessBuilder(
                    ffmpeg,
                    "-y",
                    "-i", source.toAbsolutePath().toString(),
                    "-vf", "scale=-2:" + target.getHeight(),
                    "-c:v", "libx264",
                    "-preset", "medium",
                    "-crf", "23",
                    "-c:a", "copy",
                    "-movflags", "faststart",
                    output.toAbsolutePath().toString()
            );
            pb.redirectErrorStream(true);
            markProgress(contentId, episodeId, target.getQuality(), 1, "transcoding", "开始转码");
            Process process = pb.start();
            String lastOutputLine = readAndTrackProgress(process, durationSeconds, contentId, episodeId, target.getQuality());
            int exit = process.waitFor();
            if (exit != 0) {
                log.error("FFmpeg 转码失败 (exit={}): {}\n{}", exit, output, lastOutputLine);
                markProgress(contentId, episodeId, target.getQuality(), 0, "failed", "转码失败");
                Files.deleteIfExists(output);
                return;
            }

            if (!Files.exists(output)) {
                log.error("FFmpeg 转码成功但输出不存在: {}", output);
                markProgress(contentId, episodeId, target.getQuality(), 0, "failed", "输出文件缺失");
                return;
            }

            Long sizeBytes = Files.size(output);
            MediaInfo info = probeMedia(output);
            Integer resolvedDuration = durationSeconds;
            if (info != null) {
                if (info.getCodec() != null) {
                    codec = info.getCodec();
                }
                if (info.getBitrateKbps() != null) {
                    bitrateKbps = info.getBitrateKbps();
                }
                if (info.getDurationSeconds() != null) {
                    resolvedDuration = info.getDurationSeconds();
                }
            }

            VideoMedia media = new VideoMedia();
            media.setContentId(contentId);
            media.setEpisodeId(episodeId);
            media.setQuality(target.getQuality());
            media.setCodec(codec);
            media.setBitrateKbps(bitrateKbps);
            String fileName = output.getFileName().toString();
            media.setUrl(StoragePathUtils.normalizeUrl(props.getVideoAccessPath(), contentId, "ep" + episodeNo,
                    fileName));
            media.setSizeBytes(sizeBytes);
            media.setStatus(1);
            videoMediaService.save(media);

            String dirFromUpload = java.nio.file.Paths.get(props.getVideoPath(), String.valueOf(contentId), "ep" + episodeNo)
                    .toString().replace("\\", "/");
            String objectKey = keyResolver.join(dirFromUpload, fileName);

            // [OSS] 上传到 OSS（替代本地写盘）
            try (InputStream inputStream = Files.newInputStream(output)) {
                ossStorageService.put(inputStream, sizeBytes, "video/mp4", objectKey);
            }

            videoMediaService.lambdaUpdate()
                    .set(VideoMedia::getStatus, 0)
                    .eq(VideoMedia::getContentId, contentId)
                    .eq(VideoMedia::getEpisodeId, episodeId)
                    .eq(VideoMedia::getQuality, target.getQuality())
                    .ne(VideoMedia::getId, media.getId())
                    .update();

            if (episodeId != null && resolvedDuration != null) {
                episodeService.lambdaUpdate()
                        .set(VideoEpisode::getDurationSeconds, resolvedDuration)
                        .eq(VideoEpisode::getId, episodeId)
                        .update();
            }

            markProgress(contentId, episodeId, target.getQuality(), 100, "success", "转码完成");
            log.info("FFmpeg 转码成功: {} -> {}", source.getFileName(), output.getFileName());
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            log.error("FFmpeg 转码被中断: {}", output, e);
            markProgress(contentId, episodeId, target.getQuality(), 0, "failed", "转码中断");
        } catch (Exception e) {
            log.error("FFmpeg 转码异常: {}", output, e);
            try {
                Files.deleteIfExists(output);
            } catch (IOException ex) {
                log.warn("删除失败的转码文件异常: {}", output, ex);
            }
            markProgress(contentId, episodeId, target.getQuality(), 0, "failed", "转码异常");
        }
    }

    @Override
    public List<TranscodeProgress> getProgress(Long contentId, Long episodeId) {
        clearExpired();
        return progressMap.values().stream()
                .filter(it -> Objects.equals(it.getContentId(), contentId)
                        && (episodeId == null || Objects.equals(it.getEpisodeId(), episodeId)))
                .sorted((a, b) -> a.getQuality().compareToIgnoreCase(b.getQuality()))
                .map(ProgressEntry::toView)
                .collect(Collectors.toList());
    }

    private String readProcessOutput(Process process) throws IOException {
        StringBuilder sb = new StringBuilder();
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(process.getInputStream(), StandardCharsets.UTF_8))) {
            String line;
            while ((line = reader.readLine()) != null) {
                sb.append(line).append('\n');
            }
        }
        return sb.toString();
    }

    private String readAndTrackProgress(Process process, Integer durationSeconds, Long contentId, Long episodeId, String quality) throws IOException {
        double total = durationSeconds != null && durationSeconds > 0 ? durationSeconds : -1;
        String lastLine = "";
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(process.getInputStream(), StandardCharsets.UTF_8))) {
            String line;
            while ((line = reader.readLine()) != null) {
                lastLine = line;
                double current = parseTimeSeconds(line);
                if (total > 0 && current >= 0) {
                    int percent = (int) Math.min(99, Math.round((current / total) * 100));
                    markProgress(contentId, episodeId, quality, percent, "transcoding", "转码中");
                }
            }
        }
        return lastLine;
    }

    private Integer parseBitrate(String text) {
        try {
            if (text == null) {
                return null;
            }
            String trimmed = text.trim();
            if (trimmed.endsWith("k")) {
                trimmed = trimmed.substring(0, trimmed.length() - 1);
            }
            return parseIntSafe(trimmed);
        } catch (Exception e) {
            return null;
        }
    }

    private Integer parseIntSafe(String text) {
        try {
            return Integer.parseInt(text);
        } catch (Exception ignored) {
            return null;
        }
    }

    private Integer resolveQualityHeight(String quality, Integer sourceHeight) {
        if (sourceHeight != null && sourceHeight > 0) {
            return sourceHeight;
        }
        if (!StringUtils.hasText(quality)) {
            return null;
        }
        switch (quality.toUpperCase(Locale.ROOT)) {
            case "4K":
                return 2160;
            case "1440P":
                return 1440;
            case "1080P":
                return 1080;
            case "720P":
                return 720;
            case "480P":
                return 480;
            default:
                return null;
        }
    }

    private void markProgress(Long contentId, Long episodeId, String quality, Integer progress, String status, String message) {
        if (contentId == null || quality == null) {
            return;
        }
        ProgressEntry entry = progressMap.computeIfAbsent(buildKey(contentId, episodeId, quality), k -> new ProgressEntry());
        entry.setContentId(contentId);
        entry.setEpisodeId(episodeId);
        entry.setQuality(quality);
        entry.setProgress(progress);
        entry.setStatus(status);
        entry.setMessage(message);
        entry.setUpdatedAt(Instant.now().toEpochMilli());
    }

    private double parseTimeSeconds(String line) {
        if (line == null) {
            return -1;
        }
        Matcher matcher = TIME_PATTERN.matcher(line);
        if (!matcher.find()) {
            return -1;
        }
        try {
            int hours = Integer.parseInt(matcher.group(1));
            int minutes = Integer.parseInt(matcher.group(2));
            double seconds = Double.parseDouble(matcher.group(3));
            return hours * 3600.0 + minutes * 60.0 + seconds;
        } catch (NumberFormatException e) {
            return -1;
        }
    }

    private void clearExpired() {
        long now = Instant.now().toEpochMilli();
        progressMap.entrySet().removeIf(e -> now - e.getValue().getUpdatedAt() > PROGRESS_TTL_MILLIS);
    }

    private String buildKey(Long contentId, Long episodeId, String quality) {
        return contentId + ":" + (episodeId == null ? "_" : episodeId) + ":" + quality;
    }

    private static final class ProgressEntry extends TranscodeProgress {
        private Long contentId;
        private Long episodeId;
        private long updatedAt;

        public Long getContentId() {
            return contentId;
        }

        public void setContentId(Long contentId) {
            this.contentId = contentId;
        }

        public Long getEpisodeId() {
            return episodeId;
        }

        public void setEpisodeId(Long episodeId) {
            this.episodeId = episodeId;
        }

        public long getUpdatedAt() {
            return updatedAt;
        }

        public void setUpdatedAt(long updatedAt) {
            this.updatedAt = updatedAt;
        }

        public TranscodeProgress toView() {
            TranscodeProgress v = new TranscodeProgress();
            v.setQuality(getQuality());
            v.setProgress(getProgress());
            v.setStatus(getStatus());
            v.setMessage(getMessage());
            return v;
        }
    }

    private int resolveThreadPoolSize(Integer configured) {
        if (configured != null && configured > 0) {
            return configured;
        }
        return Math.max(2, Runtime.getRuntime().availableProcessors());
    }

    private void shutdownExecutor(ExecutorService executor) {
        if (executor == null) {
            return;
        }
        executor.shutdown();
        try {
            if (!executor.awaitTermination(5, TimeUnit.SECONDS)) {
                executor.shutdownNow();
            }
        } catch (InterruptedException e) {
            executor.shutdownNow();
            Thread.currentThread().interrupt();
        }
    }

    private static final class TranscodeTarget {
        private final String quality;
        private final int height;

        private TranscodeTarget(String quality, int height) {
            this.quality = quality;
            this.height = height;
        }

        public String getQuality() {
            return quality;
        }

        public int getHeight() {
            return height;
        }
    }
}
