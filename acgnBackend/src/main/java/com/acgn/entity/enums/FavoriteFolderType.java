package com.acgn.entity.enums;

public enum FavoriteFolderType {

    ANIME(1, "番剧"),
    VIDEO(2, "视频"),
    COMIC(3, "漫画"),
    NOVEL(4, "小说"),
    GAME(5, "游戏"),
    MUSIC(8, "音乐"),
    GAME_LIBRARY(6, "游戏库"),
    GAME_WISHLIST(7, "游戏愿望单");

    private final int code;
    private final String label;

    FavoriteFolderType(int code, String label) {
        this.code = code;
        this.label = label;
    }

    public int getCode() {
        return code;
    }

    public String getLabel() {
        return label;
    }
}
