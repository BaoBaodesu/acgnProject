package com.acgn.entity.enums;

import lombok.Getter;

@Getter
public enum CommentTargetType {

    EPISODE(1),
    ANIME(2),
    COMIC(3),
    COMIC_CHAPTER(4),
    NOVEL(5),
    NOVEL_CHAPTER(6),
    GAME(7),
    GAME_NEWS(8);

    private final int code;

    CommentTargetType(int code) {
        this.code = code;
    }

    public static boolean isValid(Integer code) {
        if (code == null) {
            return false;
        }
        for (CommentTargetType type : values()) {
            if (type.code == code) {
                return true;
            }
        }
        return false;
    }
}
