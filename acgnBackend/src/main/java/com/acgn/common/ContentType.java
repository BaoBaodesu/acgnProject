package com.acgn.common;

import lombok.Getter;

/**
 * 内容类型枚举，与 content.content_type 保持一致。
 */
@Getter
public enum ContentType {

    ANIME(1),
    VIDEO(2),
    COMIC(3),
    NOVEL(4),
    GAME(5),
    MUSIC(6),
    ALBUM(7),
    GAME_NEWS(41);

    private final int code;

    ContentType(int code) {
        this.code = code;
    }

    public static boolean isAnyOf(Integer code, ContentType... candidates) {
        if (code == null || candidates == null || candidates.length == 0) {
            return false;
        }
        for (ContentType candidate : candidates) {
            if (candidate != null && candidate.code == code) {
                return true;
            }
        }
        return false;
    }
}
