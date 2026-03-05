package com.acgn.service.music.support;

import com.acgn.dto.music.TrackLyricLineDto;
import com.acgn.dto.music.TrackLyricsDto;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.util.StringUtils;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.Reader;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * 简单 LRC 解析工具。
 */
public final class LrcParser {

    private static final Pattern TIME_TAG_PATTERN = Pattern.compile("\\[(\\d{1,2}):(\\d{1,2})(?:\\.(\\d{1,3}))?]");
    private static final ObjectMapper OBJECT_MAPPER = new ObjectMapper();

    private LrcParser() {
    }

    public static TrackLyricsDto parse(Long trackId, String title, String artistName, Reader reader) throws IOException {
        if (reader == null) {
            return TrackLyricsDto.builder()
                    .trackId(trackId)
                    .title(title)
                    .artistName(artistName)
                    .synced(false)
                    .lines(Collections.emptyList())
                    .build();
        }
        List<TrackLyricLineDto> lines = new ArrayList<>();
        boolean hasTime = false;
        try (BufferedReader br = new BufferedReader(reader)) {
            String line;
            while ((line = br.readLine()) != null) {
                if (line.isEmpty()) {
                    continue;
                }
                // 先尝试解析 Apple Music JSON 行格式：{"t":1000,"c":[{"tx":"作词: "},{"tx":"xxx"}]}
                String trimmed = line.trim();
                if (trimmed.startsWith("{") && trimmed.contains("\"t\"") && trimmed.contains("\"c\"")) {
                    TrackLyricLineDto jsonLine = parseAppleJsonLine(trimmed);
                    if (jsonLine != null && StringUtils.hasText(jsonLine.getText())) {
                        lines.add(jsonLine);
                        if (jsonLine.getTimeSeconds() != null) {
                            hasTime = true;
                        }
                        continue;
                    }
                }
                List<Double> timestamps = new ArrayList<>();
                Matcher matcher = TIME_TAG_PATTERN.matcher(line);
                int lastEnd = 0;
                while (matcher.find()) {
                    int mm = Integer.parseInt(matcher.group(1));
                    int ss = Integer.parseInt(matcher.group(2));
                    int ms = 0;
                    if (matcher.group(3) != null) {
                        String msText = matcher.group(3);
                        if (msText.length() == 1) {
                            ms = Integer.parseInt(msText) * 100;
                        } else if (msText.length() == 2) {
                            ms = Integer.parseInt(msText) * 10;
                        } else {
                            ms = Integer.parseInt(msText.substring(0, 3));
                        }
                    }
                    double seconds = mm * 60 + ss + ms / 1000.0;
                    timestamps.add(seconds);
                    lastEnd = matcher.end();
                }
                String content = line.substring(lastEnd).trim();
                if (!StringUtils.hasText(content)) {
                    continue;
                }
                if (timestamps.isEmpty()) {
                    lines.add(TrackLyricLineDto.builder()
                            .timeSeconds(null)
                            .text(content)
                            .build());
                } else {
                    hasTime = true;
                    for (Double t : timestamps) {
                        lines.add(TrackLyricLineDto.builder()
                                .timeSeconds(t)
                                .text(content)
                                .build());
                    }
                }
            }
        }
        lines.sort(new Comparator<TrackLyricLineDto>() {
            @Override
            public int compare(TrackLyricLineDto o1, TrackLyricLineDto o2) {
                Double t1 = o1.getTimeSeconds();
                Double t2 = o2.getTimeSeconds();
                if (t1 == null && t2 == null) {
                    return 0;
                }
                if (t1 == null) {
                    return 1;
                }
                if (t2 == null) {
                    return -1;
                }
                return Double.compare(t1, t2);
            }
        });
        return TrackLyricsDto.builder()
                .trackId(trackId)
                .title(title)
                .artistName(artistName)
                .synced(hasTime)
                .lines(lines)
                .build();
    }

    /**
     * 解析 Apple Music JSON 歌词行，例如：
     * {"t":1000,"c":[{"tx":"作词: "},{"tx":"黑金雨"}, ... ]}
     */
    private static TrackLyricLineDto parseAppleJsonLine(String jsonLine) {
        try {
            JsonNode root = OBJECT_MAPPER.readTree(jsonLine);
            if (root == null || !root.has("c")) {
                return null;
            }
            Double timeSeconds = null;
            JsonNode tNode = root.get("t");
            if (tNode != null && tNode.isNumber()) {
                long millis = tNode.longValue();
                if (millis >= 0) {
                    timeSeconds = millis / 1000.0;
                }
            }
            JsonNode cNode = root.get("c");
            if (cNode == null || !cNode.isArray()) {
                return null;
            }
            StringBuilder sb = new StringBuilder();
            for (JsonNode item : cNode) {
                if (item == null) {
                    continue;
                }
                JsonNode txNode = item.get("tx");
                if (txNode != null && txNode.isTextual()) {
                    sb.append(txNode.asText());
                }
            }
            String text = sb.toString();
            if (!StringUtils.hasText(text)) {
                return null;
            }
            // 轻量归一化：去掉首尾空白并压缩中间多余空格
            text = text.trim().replaceAll("\\s{2,}", " ");
            return TrackLyricLineDto.builder()
                    .timeSeconds(timeSeconds)
                    .text(text)
                    .build();
        } catch (Exception ignored) {
            return null;
        }
    }
}

