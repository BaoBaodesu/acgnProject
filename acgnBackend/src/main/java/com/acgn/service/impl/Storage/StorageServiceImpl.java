// src/main/java/com/acgn/service/storage/impl/StorageServiceImpl.java
package com.acgn.service.impl.Storage;

import com.acgn.config.FileUploadProperties;
import com.acgn.entity.VideoEpisode;
import com.acgn.entity.VideoMedia;
import com.acgn.service.storage.StorageService;
import com.acgn.service.video.VideoEpisodeService;
import com.acgn.service.video.VideoMediaService;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;


import javax.annotation.PostConstruct;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.stream.Stream;

@Slf4j
@Service
@RequiredArgsConstructor
public class StorageServiceImpl implements StorageService {

    private final FileUploadProperties props;
    private final VideoMediaService videoMediaService;
    private final VideoEpisodeService episodeService;

    private static final ObjectMapper OBJECT_MAPPER = new ObjectMapper();

    private ExecutorService transcodeExecutor;

    @PostConstruct
    public void init() {
        int size = props.getTranscodeThreadPoolSize() != null && props.getTranscodeThreadPoolSize() > 0
                ? props.getTranscodeThreadPoolSize()
                : Math.max(2, Runtime.getRuntime().availableProcessors());
        transcodeExecutor = Executors.newFixedThreadPool(size);
    }

    /* ==================== 封面保存 ==================== */
    @Override
    public String saveCover(MultipartFile file, String category,
                            Long contentId, String fileNameHint) throws IOException {
        if (file == null || file.isEmpty()) {
            throw new IllegalArgumentException("上传文件为空");
        }
        Path base = Paths.get(props.getCoverPath()).toAbsolutePath().normalize();
        Path dir = base.resolve(StringUtils.hasText(category) ? category : "default");
        Files.createDirectories(dir);

        String hint = StringUtils.hasText(fileNameHint) ? fileNameHint : "cover";
        String ext = getExt(file.getOriginalFilename());
        if (!StringUtils.hasText(ext)) ext = "jpg";
        String stamp = DateTimeFormatter.ofPattern("yyyyMMddHHmmss").format(LocalDateTime.now());
        String safe = stamp + "_" + hint.replaceAll("[\\\\/:*?\"<>|\\s]+", "_") + "." + ext;

        Path target = dir.resolve(safe);
        Files.copy(file.getInputStream(), target, StandardCopyOption.REPLACE_EXISTING);

        return normalizeUrl(props.getCoverAccessPath(), category, safe);
    }

    /* ==================== 视频保存 ==================== */
    @Override
    public String saveVideo(MultipartFile file, Long animeId, String animeTitle,
                            Integer episodeNo, String quality, Integer durationSeconds) throws IOException {
        if (file == null || file.isEmpty()) {
            throw new IllegalArgumentException("上传文件为空");
        }
        if (animeId == null) {
            throw new IllegalArgumentException("animeId 不能为空");
        }
        if (episodeNo == null || episodeNo < 1) episodeNo = 1;
        Integer normalizedDuration = (durationSeconds != null && durationSeconds > 0)
                ? durationSeconds
                : null;

        Path base = Paths.get(props.getVideoPath()).toAbsolutePath().normalize();
        Path dir = base.resolve(String.valueOf(animeId)).resolve("ep" + episodeNo);
        Files.createDirectories(dir);

        String orig = StringUtils.cleanPath(file.getOriginalFilename() == null ? "video.mp4" : file.getOriginalFilename());
        String ext = getExt(orig);
        if (!StringUtils.hasText(ext)) ext = "mp4";
        String stamp = DateTimeFormatter.ofPattern("yyyyMMddHHmmss").format(LocalDateTime.now());
        String safe = stamp + "_" + orig.replaceAll("[\\\\/:*?\"<>|\\s]+", "_");

        Path target = dir.resolve(safe);
        Files.copy(file.getInputStream(), target, StandardCopyOption.REPLACE_EXISTING);

        String url = normalizeUrl(props.getVideoAccessPath(), animeId, "ep" + episodeNo, safe);

        // 视频元信息与媒资写库
        Long sizeBytes = Files.size(target);
        MediaInfo sourceInfo = probeMedia(target);
        if (normalizedDuration == null && sourceInfo != null && sourceInfo.getDurationSeconds() != null) {
            normalizedDuration = sourceInfo.getDurationSeconds();
        }
        String codec = sourceInfo != null ? sourceInfo.getCodec() : null;
        Integer bitrateKbps = sourceInfo != null ? sourceInfo.getBitrateKbps() : null;
        String q = StringUtils.hasText(quality) ? quality : guessQualityByName(safe);
        if (StringUtils.hasText(q)) {
            q = q.toUpperCase(Locale.ROOT);
        }

        Long episodeId = episodeService.lambdaQuery()
                .eq(VideoEpisode::getContentId, animeId)
                .eq(VideoEpisode::getEpNo, episodeNo)
                .oneOpt().map(VideoEpisode::getId).orElse(null);

        VideoMedia m = new VideoMedia();
        m.setContentId(animeId);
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
                .eq(VideoMedia::getContentId, animeId)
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
        scheduleTranscodeVariants(target, dir, baseName, animeId, episodeId, episodeNo,
                asyncDuration, asyncCodec, asyncBitrate, q);
        return url;
    }

    /* ==================== 封面删除（新增） ==================== */
    @Override
    public boolean deleteCoverByUrl(String coverUrl) {
        if (!StringUtils.hasText(coverUrl)) return false;

        // 访问前缀形如 "/covers/**" 或 "/covers/"
        String accessPrefix = normalizedAccessPrefix(props.getCoverAccessPath());
        // 允许 coverUrl 前面是否带斜杠
        String u = coverUrl.trim();
        if (u.startsWith("//")) u = u.substring(1);        // 规避双斜杠
        if (!u.startsWith("/")) u = "/" + u;

        // 必须位于访问前缀下
        if (!u.startsWith(accessPrefix)) {
            return false;
        }

        // 去掉访问前缀，得到相对路径
        String rel = u.substring(accessPrefix.length());
        rel = rel.replaceFirst("^/+", ""); // 去掉开头多余的斜杠

        // 物理根目录
        Path base = Paths.get(props.getCoverPath()).toAbsolutePath().normalize();
        // 目标文件
        Path target = base.resolve(rel).normalize();

        // 越权校验：目标必须在 base 之下
        if (!target.startsWith(base)) {
            return false;
        }

        try {
            return Files.deleteIfExists(target);
        } catch (IOException e) {
            // 这里不抛异常，避免影响主流程。可按需记录日志。
            return false;
        }
    }

    @Override
    public boolean deleteVideosByContentId(Long contentId) {
        if (contentId == null) {
            return false;
        }

        Path base = Paths.get(props.getVideoPath()).toAbsolutePath().normalize();
        Path dir = base.resolve(String.valueOf(contentId)).normalize();

        if (!dir.startsWith(base)) {
            return false;
        }
        if (!Files.exists(dir)) {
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

    /* ==================== 工具方法 ==================== */

    private void scheduleTranscodeVariants(Path source, Path dir, String baseName,
                                           Long contentId, Long episodeId, Integer episodeNo,
                                           Integer durationSeconds, String codec, Integer bitrateKbps,
                                           String originalQuality) {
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
        List<TranscodeTarget> targets = Arrays.asList(
                new TranscodeTarget("720P", 720),
                new TranscodeTarget("480P", 480)
        );
        for (TranscodeTarget target : targets) {
            if (normalizedQuality != null && normalizedQuality.equals(target.getQuality().toUpperCase(Locale.ROOT))) {
                log.debug("原视频已是目标清晰度({})，跳过转码", target.getQuality());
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
            media.setUrl(normalizeUrl(props.getVideoAccessPath(), contentId, "ep" + episodeNo,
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

    private MediaInfo probeMedia(Path file) {
        if (!StringUtils.hasText(props.getFfprobePath())) {
            return null;
        }
        try {
            ProcessBuilder pb = new ProcessBuilder(
                    props.getFfprobePath(),
                    "-v", "error",
                    "-select_streams", "v:0",
                    "-show_entries", "stream=codec_name,bit_rate",
                    "-show_entries", "format=duration,bit_rate",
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
            log.warn("FFprobe 解析失败: {}", file, e);
            return null;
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
        if (!StringUtils.hasText(text)) {
            return null;
        }
        try {
            long bitRate = Long.parseLong(text.trim());
            if (bitRate <= 0) {
                return null;
            }
            return (int) Math.max(1, Math.round(bitRate / 1000.0));
        } catch (NumberFormatException ex) {
            return null;
        }
    }

    private static String getExt(String name) {
        if (name == null) return "";
        int i = name.lastIndexOf('.');
        return i >= 0 ? name.substring(i + 1).toLowerCase(Locale.ROOT) : "";
    }

    private static String guessQualityByName(String name) {
        String n = name == null ? "" : name.toLowerCase(Locale.ROOT);
        if (n.contains("2160") || n.contains("4k")) return "4K";
        if (n.contains("1440")) return "1440p";
        if (n.contains("1080")) return "1080p";
        if (n.contains("720"))  return "720p";
        if (n.contains("480"))  return "480p";
        return "默认";
    }

    private static String normalizeUrl(String accessPrefix, Object... parts) {
        String p = accessPrefix == null ? "/" : accessPrefix.trim();
        if (p.endsWith("/**")) p = p.substring(0, p.length() - 3);
        if (!p.startsWith("/")) p = "/" + p;
        if (!p.endsWith("/")) p = p + "/";
        StringBuilder sb = new StringBuilder(p);
        for (Object part : parts) {
            if (part == null) continue;
            String s = String.valueOf(part);
            if (s.startsWith("/")) s = s.replaceFirst("^/+", "");
            if (s.endsWith("/")) s = s.replaceFirst("/+$", "");
            sb.append(s).append("/");
        }
        if (sb.charAt(sb.length() - 1) == '/') sb.deleteCharAt(sb.length() - 1);
        return sb.toString();
    }

    private static String normalizedAccessPrefix(String accessPrefix) {
        String p = accessPrefix == null ? "/" : accessPrefix.trim();
        if (p.endsWith("/**")) p = p.substring(0, p.length() - 3);
        if (!p.startsWith("/")) p = "/" + p;
        if (!p.endsWith("/")) p = p + "/";
        return p;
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

    private static final class MediaInfo {
        private String codec;
        private Integer bitrateKbps;
        private Integer durationSeconds;

        public String getCodec() {
            return codec;
        }

        public void setCodec(String codec) {
            this.codec = codec;
        }

        public Integer getBitrateKbps() {
            return bitrateKbps;
        }

        public void setBitrateKbps(Integer bitrateKbps) {
            this.bitrateKbps = bitrateKbps;
        }

        public Integer getDurationSeconds() {
            return durationSeconds;
        }

        public void setDurationSeconds(Integer durationSeconds) {
            this.durationSeconds = durationSeconds;
        }
    }
}
