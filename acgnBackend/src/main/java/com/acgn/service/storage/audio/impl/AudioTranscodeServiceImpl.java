package com.acgn.service.storage.audio.impl;

import com.acgn.entity.MusicSource;
import com.acgn.entity.enums.AudioQualityLevel;
import com.acgn.mapper.MusicSourceMapper;
import com.acgn.service.storage.audio.AudioTranscodeService;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.io.BufferedReader;
import java.io.File;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.Arrays;
import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class AudioTranscodeServiceImpl implements AudioTranscodeService {
    private static final Set<String> AUDIO_EXTENSIONS = new HashSet<>(Arrays.asList(
            "mp3", "aac", "m4a", "flac", "wav", "ogg", "opus", "wma", "aiff", "ape", "alac"
    ));

    private final MusicSourceMapper musicSourceMapper;

    @Value("${file.upload.audio-path:./FileData/music}")
    private String audioStoreDir;

    @Value("${file.upload.audio-access-path:/music/**}")
    private String audioAccessPath;

    @Value("${media.audio.ffmpeg-path:ffmpeg}")
    private String ffmpegPath;

    @Override
    @Transactional
    public List<MusicSource> generateSources(Long contentId, File masterFile, AudioQualityLevel masterLevel, String fileNameHint) throws IOException {
        if (contentId == null || masterFile == null || masterLevel == null) {
            throw new IllegalArgumentException("contentId, masterFile and masterLevel must be provided");
        }

        // 删除旧音源文件
        deleteOldAudioFiles(contentId);

        musicSourceMapper.delete(new QueryWrapper<MusicSource>().eq("content_id", contentId));
        Path storePath = ensureStoreDir(contentId);
        List<MusicSource> sources = new ArrayList<>();
        Set<String> seen = new HashSet<>();

        File masterStored = copyMasterIfNeeded(masterFile, storePath, fileNameHint);
        MusicSource masterSource = buildSourceFromFile(contentId, masterStored, masterLevel, null);
        musicSourceMapper.insert(masterSource);
        sources.add(masterSource);
        seen.add((masterSource.getFormat() == null ? "" : masterSource.getFormat()) + "-" + masterSource.getBitrateKbps());

        List<AudioQualityLevel> targets = determineTargets(masterLevel);
        for (AudioQualityLevel target : targets) {
            if (!masterLevel.canTranscodeTo(target)) {
                continue;
            }
            File output = buildOutputFile(masterStored, storePath, target);
            List<String> command = buildCommand(masterStored, output, target);
            ProcessBuilder pb = new ProcessBuilder(command);
            pb.redirectErrorStream(true);
            Process process = pb.start();
            try {
                String outputLog = consumeProcessOutput(process);
                int exit = process.waitFor();
                if (exit != 0) {
                    log.warn("FFmpeg transcode failed, contentId={}, target={}, exit={}, output={}",
                            contentId, target, exit, outputLog);
                    continue;
                }
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                throw new IOException("FFmpeg interrupted", e);
            } catch (IOException e) {
                log.warn("FFmpeg transcode failed by exception, contentId={}, target={}, msg={}",
                        contentId, target, e.getMessage());
                continue;
            }

            MusicSource generated = buildSourceFromFile(contentId, output, target, resolveBitrate(target));
            String key = generated.getFormat() + "-" + generated.getBitrateKbps();
            if (!seen.add(key)) {
                continue;
            }
            musicSourceMapper.insert(generated);
            sources.add(generated);
        }

        return sources;
    }

    private void deleteOldAudioFiles(Long contentId) {
        Path oldDir = buildTrackAudioDir(contentId);
        if (Files.exists(oldDir)) {
            try {
                Files.walk(oldDir)
                        .filter(path -> {
                            if (Files.isDirectory(path)) {
                                return false;
                            }
                            String fileName = path.getFileName() == null ? "" : path.getFileName().toString();
                            int dot = fileName.lastIndexOf('.');
                            if (dot < 0 || dot >= fileName.length() - 1) {
                                return false;
                            }
                            String ext = fileName.substring(dot + 1).toLowerCase(Locale.ROOT);
                            return AUDIO_EXTENSIONS.contains(ext);
                        })
                        .forEach(path -> {
                            try {
                                Files.delete(path);
                            } catch (IOException e) {
                                log.warn("删除旧音频文件失败: {}", path);
                            }
                        });
            } catch (IOException e) {
                log.warn("清理旧音频目录失败: {}", oldDir);
            }
        }
    }

    private Path ensureStoreDir(Long contentId) throws IOException {
        Path dir = buildTrackAudioDir(contentId);
        Files.createDirectories(dir);
        return dir;
    }

    private Path buildTrackAudioDir(Long contentId) {
        String normalizedDir = normalizeAudioStoreDir(audioStoreDir);
        return Paths.get(normalizedDir, String.valueOf(contentId));
    }

    private String normalizeAudioStoreDir(String rawDir) {
        String dir = StringUtils.hasText(rawDir) ? rawDir.trim() : "./FileData/musics";
        String unixStyle = dir.replace("\\", "/");
        if (unixStyle.endsWith("/music") || unixStyle.contains("/music/")) {
            unixStyle = unixStyle.replace("/music/", "/musics/");
            if (unixStyle.endsWith("/music")) {
                unixStyle = unixStyle.substring(0, unixStyle.length() - "/music".length()) + "/musics";
            }
        }
        if (unixStyle.endsWith("/")) {
            unixStyle = unixStyle.substring(0, unixStyle.length() - 1);
        }
        return unixStyle;
    }

    private File copyMasterIfNeeded(File masterFile, Path storeDir, String fileNameHint) throws IOException {
        String targetName = buildTargetFileName(masterFile.getName(), fileNameHint);
        Path target = storeDir.resolve(targetName);
        Files.copy(masterFile.toPath(), target, StandardCopyOption.REPLACE_EXISTING);
        return target.toFile();
    }

    private String buildTargetFileName(String originalName, String fileNameHint) {
        String ext = "";
        if (StringUtils.hasText(originalName) && originalName.lastIndexOf('.') >= 0) {
            ext = originalName.substring(originalName.lastIndexOf('.'));
        }
        String baseName = sanitizeBaseName(fileNameHint);
        if (!StringUtils.hasText(baseName)) {
            return StringUtils.hasText(originalName) ? originalName : ("audio" + ext);
        }
        return baseName + ext;
    }

    private String sanitizeBaseName(String value) {
        if (!StringUtils.hasText(value)) {
            return "";
        }
        String trimmed = value.trim();
        if (!StringUtils.hasText(trimmed)) {
            return "";
        }
        return trimmed.replaceAll("[\\\\/:*?\"<>|]+", "_");
    }

    private List<AudioQualityLevel> determineTargets(AudioQualityLevel masterLevel) {
        switch (masterLevel) {
            case HIRES:
                return Arrays.asList(AudioQualityLevel.LOSSLESS, AudioQualityLevel.HIGH, AudioQualityLevel.STANDARD);
            case LOSSLESS:
                return Arrays.asList(AudioQualityLevel.HIGH, AudioQualityLevel.STANDARD);
            case HIGH:
                return Arrays.asList(AudioQualityLevel.STANDARD);
            default:
                return new ArrayList<>();
        }
    }

    private File buildOutputFile(File masterFile, Path storeDir, AudioQualityLevel target) {
        String baseName = masterFile.getName();
        int dotIndex = baseName.lastIndexOf('.')
                ;
        String namePart = dotIndex > 0 ? baseName.substring(0, dotIndex) : baseName;
        String extension;
        switch (target) {
            case LOSSLESS:
                extension = ".flac";
                break;
            case HIGH:
                extension = "_256.aac";
                break;
            case STANDARD:
                extension = "_128.aac";
                break;
            default:
                extension = baseName.substring(Math.max(dotIndex, 0));
        }
        return storeDir.resolve(namePart + extension).toFile();
    }

    private List<String> buildCommand(File input, File output, AudioQualityLevel target) {
        List<String> cmd = new ArrayList<>();
        cmd.add(ffmpegPath);
        cmd.add("-y");
        cmd.add("-i");
        cmd.add(input.getAbsolutePath());
        switch (target) {
            case LOSSLESS:
                cmd.addAll(Arrays.asList("-c:a", "flac"));
                break;
            case HIGH:
                cmd.addAll(Arrays.asList("-c:a", "aac", "-b:a", "256k"));
                break;
            case STANDARD:
                cmd.addAll(Arrays.asList("-c:a", "aac", "-b:a", "128k"));
                break;
            default:
                break;
        }
        cmd.add(output.getAbsolutePath());
        return cmd;
    }

    private MusicSource buildSourceFromFile(Long contentId, File file, AudioQualityLevel level, Integer bitrate) throws IOException {
        MusicSource source = new MusicSource();
        source.setContentId(contentId);
        source.setFormat(resolveFormat(file.getName()));
        source.setBitrateKbps(bitrate);
        source.setUrl(buildUrl(contentId, file.getName()));
        source.setSizeBytes(Files.size(file.toPath()));
        source.setDurationSeconds(extractDurationSeconds(file));
        source.setQualityLevel(level.getCode());
        source.setStatus(1);
        source.setCreateTime(LocalDateTime.now());
        return source;
    }

    private Integer extractDurationSeconds(File file) {
        try {
            ProcessBuilder pb = new ProcessBuilder(
                    ffmpegPath, "-i", file.getAbsolutePath(),
                    "-f", "null", "-"
            );
            pb.redirectErrorStream(true);
            Process process = pb.start();
            BufferedReader reader = new BufferedReader(new InputStreamReader(process.getInputStream()));
            String line;
            Pattern pattern = Pattern.compile("Duration: (\\d+):(\\d+):(\\d+\\.\\d+)");
            while ((line = reader.readLine()) != null) {
                Matcher m = pattern.matcher(line);
                if (m.find()) {
                    int hours = Integer.parseInt(m.group(1));
                    int minutes = Integer.parseInt(m.group(2));
                    double seconds = Double.parseDouble(m.group(3));
                    return hours * 3600 + minutes * 60 + (int) seconds;
                }
            }
            process.waitFor();
        } catch (Exception e) {
            log.warn("提取音频时长失败: {}", file.getName(), e);
        }
        return null;
    }

    private Integer resolveBitrate(AudioQualityLevel level) {
        switch (level) {
            case HIGH:
                return 256;
            case STANDARD:
                return 128;
            default:
                return null;
        }
    }

    private String consumeProcessOutput(Process process) throws IOException {
        StringBuilder builder = new StringBuilder();
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(process.getInputStream()))) {
            String line;
            while ((line = reader.readLine()) != null) {
                if (builder.length() < 4000) {
                    builder.append(line).append('\n');
                }
            }
        }
        return builder.toString();
    }

    private String resolveFormat(String fileName) {
        if (!StringUtils.hasText(fileName) || !fileName.contains(".")) {
            return null;
        }
        String ext = fileName.substring(fileName.lastIndexOf('.') + 1).toLowerCase(Locale.ROOT);
        return ext.toUpperCase(Locale.ROOT);
    }

    private String buildUrl(Long contentId, String fileName) {
        String accessPrefix = audioAccessPath;
        if (!StringUtils.hasText(accessPrefix)) {
            accessPrefix = "/music/**";
        }
        accessPrefix = accessPrefix.replace("/music/", "/musics/");
        if (accessPrefix.endsWith("/music/**")) {
            accessPrefix = accessPrefix.substring(0, accessPrefix.length() - "/music/**".length()) + "/musics/**";
        }
        if (accessPrefix.endsWith("/**")) {
            accessPrefix = accessPrefix.substring(0, accessPrefix.length() - 3);
        }
        if (!accessPrefix.startsWith("/")) {
            accessPrefix = "/" + accessPrefix;
        }
        if (accessPrefix.endsWith("/")) {
            accessPrefix = accessPrefix.substring(0, accessPrefix.length() - 1);
        }
        return accessPrefix + "/" + contentId + "/" + fileName;
    }
}
