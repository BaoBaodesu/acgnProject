package com.acgn.service.impl.game;

import com.acgn.dto.game.GamePlatformVO;
import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

public final class GamePlatformCatalog {

    private static final Map<String, String> PLATFORM_MAP;

    static {
        Map<String, String> map = new LinkedHashMap<>();
        map.put("pc", "PC");
        map.put("steam", "Steam");
        map.put("ps", "PlayStation");
        map.put("xbox", "Xbox");
        map.put("switch", "Nintendo Switch");
        map.put("android", "安卓");
        map.put("ios", "iOS");
        PLATFORM_MAP = Collections.unmodifiableMap(map);
    }

    private GamePlatformCatalog() {
    }

    public static List<GamePlatformVO> all() {
        return PLATFORM_MAP.entrySet().stream()
                .map(entry -> new GamePlatformVO().setCode(entry.getKey()).setName(entry.getValue()))
                .collect(Collectors.toList());
    }

    public static List<GamePlatformVO> resolve(List<String> codes) {
        if (codes == null || codes.isEmpty()) {
            return Collections.emptyList();
        }
        return codes.stream()
                .map(GamePlatformCatalog::normalizeCode)
                .filter(Objects::nonNull)
                .distinct()
                .map(code -> new GamePlatformVO().setCode(code).setName(PLATFORM_MAP.getOrDefault(code, code)))
                .collect(Collectors.toList());
    }

    public static List<String> normalizeCodes(List<String> codes) {
        if (codes == null || codes.isEmpty()) {
            return Collections.emptyList();
        }
        return codes.stream()
                .map(GamePlatformCatalog::normalizeCode)
                .filter(Objects::nonNull)
                .distinct()
                .collect(Collectors.toList());
    }

    public static List<String> splitCodes(String raw) {
        if (raw == null || raw.trim().isEmpty()) {
            return Collections.emptyList();
        }
        return normalizeCodes(Arrays.asList(raw.split(",")));
    }

    public static String joinCodes(List<String> codes) {
        List<String> normalized = normalizeCodes(codes);
        if (normalized.isEmpty()) {
            return null;
        }
        return String.join(",", normalized);
    }

    private static String normalizeCode(String code) {
        if (code == null) {
            return null;
        }
        String normalized = code.trim().toLowerCase();
        if (normalized.isEmpty()) {
            return null;
        }
        return normalized;
    }
}
