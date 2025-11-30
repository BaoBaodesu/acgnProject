package com.acgn.service.storage.support;

import com.acgn.service.storage.video.VideoAssetType;
import org.springframework.util.StringUtils;

import java.util.Locale;
import java.util.Objects;
import java.util.regex.Pattern;

public final class VideoFileNamingStrategy {

    private static final Pattern INVALID_FILENAME_CHARS = Pattern.compile("[\\\\/:*?\"<>|]+");
    private static final Pattern WHITESPACE_PATTERN = Pattern.compile("\\s+");
    private static final int MAX_TITLE_LENGTH = 60;

    private VideoFileNamingStrategy() {
    }

    public static String buildFileName(Long contentId,
                                       String title,
                                       VideoAssetType assetType,
                                       Integer episodeNo,
                                       String assetKey,
                                       String quality,
                                       String originalFilename) {
        if (contentId == null) {
            throw new IllegalArgumentException("contentId 不能为空");
        }

        String safeTitle = buildSafeTitle(title);
        String episodeKey = buildEpisodeKey(assetType, episodeNo, assetKey);
        String normalizedQuality = normalizeQuality(quality);
        String ext = resolveExt(originalFilename);

        return contentId + "_" + safeTitle + "_" + episodeKey + "_" + normalizedQuality + "." + ext;
    }

    private static String buildSafeTitle(String title) {
        String safeTitle = StringUtils.hasText(title) ? title : "video";
        safeTitle = INVALID_FILENAME_CHARS.matcher(safeTitle).replaceAll("_");
        safeTitle = WHITESPACE_PATTERN.matcher(safeTitle).replaceAll("_");
        safeTitle = safeTitle.replaceAll("_+", "_");
        safeTitle = trimUnderscore(safeTitle);
        if (!StringUtils.hasText(safeTitle)) {
            safeTitle = "video";
        }
        if (safeTitle.length() > MAX_TITLE_LENGTH) {
            safeTitle = safeTitle.substring(0, MAX_TITLE_LENGTH);
        }
        return safeTitle;
    }

    private static String buildEpisodeKey(VideoAssetType assetType, Integer episodeNo, String assetKey) {
        if (assetType == VideoAssetType.EPISODE && episodeNo != null) {
            return String.format("EP%02d", episodeNo);
        }
        if (assetType != null && assetType != VideoAssetType.EPISODE && StringUtils.hasText(assetKey)) {
            String key = WHITESPACE_PATTERN.matcher(assetKey.trim()).replaceAll("_");
            key = key.replaceAll("_+", "_");
            key = trimUnderscore(key);
            if (StringUtils.hasText(key)) {
                return assetType.name() + key;
            }
        }
        return "NA";
    }

    private static String normalizeQuality(String quality) {
        if (!StringUtils.hasText(quality)) {
            return "DEFAULT";
        }
        String normalized = quality.trim().toUpperCase(Locale.ROOT);
        return StringUtils.hasText(normalized) ? normalized : "DEFAULT";
    }

    private static String resolveExt(String originalFilename) {
        String ext = StorageFileUtils.getExt(originalFilename);
        if (!StringUtils.hasText(ext)) {
            ext = "mp4";
        }
        return ext;
    }

    private static String trimUnderscore(String value) {
        String trimmed = Objects.toString(value, "");
        while (trimmed.startsWith("_")) {
            trimmed = trimmed.substring(1);
        }
        while (trimmed.endsWith("_")) {
            trimmed = trimmed.substring(0, trimmed.length() - 1);
        }
        return trimmed;
    }
}
