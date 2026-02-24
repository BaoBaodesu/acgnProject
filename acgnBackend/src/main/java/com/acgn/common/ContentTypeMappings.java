package com.acgn.common;

import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

/**
 * 内容类型与搜索参数、前端枚举之间的集中映射工具。
 *
 * 统一维护：
 * - UI 端传入的整型类型值（如 1=动漫、2=漫画...）
 * - 文本类型 key（如 "anime"、"comic"...）
 * - 实际存储在 content.content_type 字段中的枚举值（见 {@link ContentType}）
 */
public final class ContentTypeMappings {

    /**
     * 前端筛选 type（整数） -> 实际 content.content_type 枚举 code。
     * 注意：这里的 key 是前端使用的 1..N 的顺序编号，而 value 是 {@link ContentType#getCode()}。
     */
    private static final Map<Integer, Integer> UI_TYPE_TO_CODE = new HashMap<>();

    /**
     * 文本类型 key（如 "anime"、"comic"） -> {@link ContentType}。
     */
    private static final Map<String, ContentType> KEY_TO_TYPE = new HashMap<>();

    /**
     * content_type code -> 文本类型 key。
     */
    private static final Map<Integer, String> CODE_TO_KEY = new HashMap<>();

    static {
        // 与现有 SearchServiceImpl 中的 TYPE_TO_CONTENT / TYPE_NUM_MAP 含义保持一致
        // UI:1 -> ANIME(1)
        registerUiType(1, "anime", ContentType.ANIME);
        // UI:2 -> COMIC(3)
        registerUiType(2, "comic", ContentType.COMIC);
        // UI:3 -> NOVEL(4)
        registerUiType(3, "novel", ContentType.NOVEL);
        // UI:4 -> GAME(5)
        registerUiType(4, "game", ContentType.GAME);
        // UI:5 -> MUSIC(6)
        registerUiType(5, "music", ContentType.MUSIC);
    }

    private ContentTypeMappings() {
    }

    private static void registerUiType(int uiType, String key, ContentType contentType) {
        UI_TYPE_TO_CODE.put(uiType, contentType.getCode());
        String normalizedKey = normalizeKey(key);
        KEY_TO_TYPE.put(normalizedKey, contentType);
        CODE_TO_KEY.put(contentType.getCode(), normalizedKey);
    }

    private static String normalizeKey(String key) {
        return key == null ? null : key.trim().toLowerCase(Locale.ROOT);
    }

    /**
     * 将前端传入的整数类型（例如 1=动漫、2=漫画）转换为 content.content_type 的实际 code。
     */
    public static Integer uiTypeToContentCode(Integer uiType) {
        if (uiType == null || uiType == 0) {
            return null;
        }
        return UI_TYPE_TO_CODE.get(uiType);
    }

    /**
     * 将文本类型 key（如 "anime"、"comic"）转换为 content.content_type 的实际 code。
     */
    public static Integer keyToContentCode(String key) {
        ContentType type = fromKey(key);
        return type == null ? null : type.getCode();
    }

    /**
     * 将 content.content_type 的 code 转换为统一的文本类型 key（如 "anime"）。
     * 若找不到映射，返回 null。
     */
    public static String codeToKey(Integer code) {
        if (code == null) {
            return null;
        }
        return CODE_TO_KEY.get(code);
    }

    /**
     * 根据文本类型 key 获取 {@link ContentType}。
     */
    public static ContentType fromKey(String key) {
        if (key == null) {
            return null;
        }
        return KEY_TO_TYPE.get(normalizeKey(key));
    }
}

