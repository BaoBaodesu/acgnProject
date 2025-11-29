package com.acgn.service.storage.video.impl;

import com.acgn.config.FileUploadProperties;
import com.acgn.entity.VideoEpisode;
import com.acgn.entity.VideoMedia;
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
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

@Slf4j
@Service
@RequiredArgsConstructor
public class VideoTranscodeServiceImpl implements VideoTranscodeService {

    private static final ObjectMapper OBJECT_MAPPER = new ObjectMapper();

    private final FileUploadProperties props;
    private final VideoMediaService videoMediaService;
    private final VideoEpisodeService episodeService;

    private ExecutorService transcodeExecutor;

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
                new TranscodeTarget("720P", 720),
                new TranscodeTarget("480P", 480)
        );
        for (TranscodeTarget target : targets) {
            if (normalizedQuality != null && normalizedQuality.equals(target.getQuality().toUpperCase(Locale.ROOT))) {
                log.debug("原视频已是目标清晰度({})，跳过转码", target.getQuality());
                continue;
            }
            if (qualityHeight != null && qualityHeight <= target.getHeight()) {
                log.info("原视频清晰度 {} (高度 {} )，跳过不会降级的目标 {}", normalizedQuality, qualityHeight, target.getQuality());
                continue;
            }
            Path output = dir.resolve(baseName + "_" + target.getQuality() + ".mp4");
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
                return;
            }
            if (Files.exists(output)) {
                log.info("转码目标已存在，跳过: {}", output);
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
            Process process = pb.start();
            String ffmpegOutput;
            try {
                ffmpegOutput = readProcessOutput(process);
            } finally {
                try {
                    process.getOutputStream().close();
                } catch (IOException ignored) {
                }
            }
            int exit = process.waitFor();
            if (exit != 0) {
                log.error("FFmpeg 转码失败 (exit={}): {}\n{}", exit, output, ffmpegOutput);
                Files.deleteIfExists(output);
                return;
            }

            if (!Files.exists(output)) {
                log.error("FFmpeg 转码成功但输出不存在: {}", output);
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
            media.setUrl(StoragePathUtils.normalizeUrl(props.getVideoAccessPath(), contentId, "ep" + episodeNo,
                    output.getFileName().toString()));
            media.setSizeBytes(sizeBytes);
            media.setStatus(1);
            videoMediaService.save(media);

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

            log.info("FFmpeg 转码成功: {} -> {}", source.getFileName(), output.getFileName());
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            log.error("FFmpeg 转码被中断: {}", output, e);
        } catch (Exception e) {
            log.error("FFmpeg 转码异常: {}", output, e);
            try {
                Files.deleteIfExists(output);
            } catch (IOException ex) {
                log.warn("删除失败的转码文件异常: {}", output, ex);
            }
        }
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
