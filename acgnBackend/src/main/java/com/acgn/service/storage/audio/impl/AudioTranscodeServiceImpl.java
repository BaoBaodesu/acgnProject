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

import java.io.File;
import java.io.IOException;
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
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class AudioTranscodeServiceImpl implements AudioTranscodeService {

    private final MusicSourceMapper musicSourceMapper;

    @Value("${media.audio.store-dir:./FileData/music}")
    private String audioStoreDir;

    @Value("${media.audio.ffmpeg-path:ffmpeg}")
    private String ffmpegPath;

    @Override
    @Transactional
    public List<MusicSource> generateSources(Long contentId, File masterFile, AudioQualityLevel masterLevel, String displayName) throws IOException {
        if (contentId == null || masterFile == null || masterLevel == null) {
            throw new IllegalArgumentException("contentId, masterFile and masterLevel must be provided");
        }

        // 删除旧音源文件
        deleteOldAudioFiles(contentId);

        musicSourceMapper.delete(new QueryWrapper<MusicSource>().eq("content_id", contentId));
        Path storePath = ensureStoreDir(contentId);
        List<MusicSource> sources = new ArrayList<>();
        Set<String> seen = new HashSet<>();

        File masterStored = copyMasterIfNeeded(masterFile, storePath, displayName);
        MusicSource masterSource = buildSourceFromFile(contentId, masterStored, masterLevel, null);
        musicSourceMapper.insert(masterSource);
        sources.add(masterSource);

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
                int exit = process.waitFor();
                if (exit != 0) {
                    throw new IOException("FFmpeg exited with code " + exit);
                }
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                throw new IOException("FFmpeg interrupted", e);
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
        Path oldDir = Paths.get(audioStoreDir, String.valueOf(contentId));
        if (Files.exists(oldDir)) {
            try {
                Files.walk(oldDir)
                        .sorted((a, b) -> b.compareTo(a))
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
        Path dir = Paths.get(audioStoreDir, String.valueOf(contentId));
        Files.createDirectories(dir);
        return dir;
    }

    private File copyMasterIfNeeded(File masterFile, Path storeDir, String displayName) throws IOException {
        String baseName = resolveBaseName(masterFile.getName(), displayName);
        String extension = resolveExtension(masterFile.getName());
        Path target = storeDir.resolve(baseName + extension);
        Files.copy(masterFile.toPath(), target, StandardCopyOption.REPLACE_EXISTING);
        return target.toFile();
    }

    private String resolveBaseName(String originalName, String displayName) {
        String base = StringUtils.hasText(displayName) ? displayName.trim() : "";
        if (!StringUtils.hasText(base)) {
            base = stripExtension(originalName);
        }
        base = sanitizeFileName(base);
        if (!StringUtils.hasText(base)) {
            base = "audio";
        }
        return base;
    }

    private String stripExtension(String name) {
        if (!StringUtils.hasText(name)) {
            return "";
        }
        int dotIndex = name.lastIndexOf('.');
        if (dotIndex > 0) {
            return name.substring(0, dotIndex);
        }
        return name;
    }

    private String resolveExtension(String name) {
        if (!StringUtils.hasText(name)) {
            return "";
        }
        int dotIndex = name.lastIndexOf('.');
        if (dotIndex >= 0 && dotIndex < name.length() - 1) {
            return name.substring(dotIndex);
        }
        return "";
    }

    private String sanitizeFileName(String name) {
        if (!StringUtils.hasText(name)) {
            return "";
        }
        String cleaned = name.replaceAll("[\\\\/:*?\"<>|]+", "_").trim();
        cleaned = cleaned.replaceAll("\\s+", " ");
        return cleaned;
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
        source.setStatus(1);
        source.setCreateTime(LocalDateTime.now());
        return source;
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

    private String resolveFormat(String fileName) {
        if (!StringUtils.hasText(fileName) || !fileName.contains(".")) {
            return null;
        }
        String ext = fileName.substring(fileName.lastIndexOf('.') + 1).toLowerCase(Locale.ROOT);
        return ext.toUpperCase(Locale.ROOT);
    }

    private String buildUrl(Long contentId, String fileName) {
        return "/audio/" + contentId + "/" + fileName;
    }
}
