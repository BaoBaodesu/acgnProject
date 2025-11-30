package com.acgn.service.storage.audio.impl;

import com.acgn.entity.MusicSource;
import com.acgn.entity.enums.AudioQualityLevel;
import com.acgn.mapper.MusicSourceMapper;
import com.acgn.service.storage.audio.AudioTranscodeService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class AudioTranscodeServiceImpl implements AudioTranscodeService {

    private final MusicSourceMapper musicSourceMapper;

    @Value("${media.audio.store-dir:${user.home}/acgn/audio}")
    private String audioStoreDir;

    @Value("${media.audio.ffmpeg-path:ffmpeg}")
    private String ffmpegPath;

    @Override
    public List<MusicSource> generateSources(Long musicId, File masterFile, AudioQualityLevel masterLevel) throws IOException {
        if (musicId == null || masterFile == null || masterLevel == null) {
            throw new IllegalArgumentException("musicId, masterFile and masterLevel must be provided");
        }

        Path storePath = ensureStoreDir(musicId);
        List<MusicSource> sources = new ArrayList<>();

        File masterStored = copyMasterIfNeeded(masterFile, storePath);
        MusicSource masterSource = buildSourceFromFile(musicId, masterStored, masterLevel, null, null, null);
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

            MusicSource generated = buildSourceFromFile(musicId, output, target, resolveBitrate(target), target == AudioQualityLevel.LOSSLESS ? null : null, null);
            musicSourceMapper.insert(generated);
            sources.add(generated);
        }

        return sources;
    }

    private Path ensureStoreDir(Long musicId) throws IOException {
        Path dir = Paths.get(audioStoreDir, String.valueOf(musicId));
        Files.createDirectories(dir);
        return dir;
    }

    private File copyMasterIfNeeded(File masterFile, Path storeDir) throws IOException {
        Path target = storeDir.resolve(masterFile.getName());
        Files.copy(masterFile.toPath(), target, StandardCopyOption.REPLACE_EXISTING);
        return target.toFile();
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

    private MusicSource buildSourceFromFile(Long musicId, File file, AudioQualityLevel level, Integer bitrate, Integer sampleRate, Integer bitDepth) throws IOException {
        MusicSource source = new MusicSource();
        source.setMusicId(musicId);
        source.setQualityLevel(level.getCode());
        source.setCodec(resolveCodec(file.getName()));
        source.setBitrateKbps(bitrate);
        source.setSampleRate(sampleRate);
        source.setBitDepth(bitDepth);
        source.setDurationSeconds(null);
        source.setChannels(null);
        source.setFileSizeBytes(Files.size(file.toPath()));
        source.setUrl(buildUrl(musicId, file.getName()));
        source.setStatus(1);
        source.setCreateTime(new Date());
        source.setUpdateTime(new Date());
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

    private String resolveCodec(String fileName) {
        if (!StringUtils.hasText(fileName) || !fileName.contains(".")) {
            return null;
        }
        String ext = fileName.substring(fileName.lastIndexOf('.') + 1).toLowerCase(Locale.ROOT);
        return ext;
    }

    private String buildUrl(Long musicId, String fileName) {
        return "/audio/" + musicId + "/" + fileName;
    }
}
