package com.acgn.entity.enums;

public enum FavoriteFolderType {

    ANIME(1),
    VIDEO(2),
    COMIC(3),
    NOVEL(4),
    GAME(5),
    MUSIC(6);

    private final int code;

    FavoriteFolderType(int code) {
        this.code = code;
    }

    public int getCode() {
        return code;
    }
}
