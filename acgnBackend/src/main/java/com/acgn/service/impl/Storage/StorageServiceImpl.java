// src/main/java/com/acgn/service/storage/impl/StorageServiceImpl.java
package com.acgn.service.impl.Storage;

import com.acgn.config.FileUploadProperties;
import com.acgn.entity.VideoEpisode;
import com.acgn.entity.VideoMedia;
import com.acgn.service.storage.StorageService;
import com.acgn.service.video.VideoEpisodeService;
import com.acgn.service.video.VideoMediaService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.*;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Comparator;
import java.util.Locale;
import java.util.stream.Stream;

@Service
@RequiredArgsConstructor
public class StorageServiceImpl implements StorageService {

    private final FileUploadProperties props;
    private final VideoMediaService videoMediaService;
    private final VideoEpisodeService episodeService;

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
        String codec = null;
        String q = StringUtils.hasText(quality) ? quality : guessQualityByName(safe);
        Long episodeId = episodeService.lambdaQuery()
                .eq(VideoEpisode::getContentId, animeId)
                .eq(VideoEpisode::getEpNo, episodeNo)
                .oneOpt().map(VideoEpisode::getId).orElse(null);

        VideoMedia m = new VideoMedia();
        m.setContentId(animeId);
        m.setEpisodeId(episodeId);
        m.setQuality(q);
        m.setCodec(codec);
        m.setBitrateKbps(null);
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
}
