package com.acgn.entity.enums;

public enum UserActionType {
    VIEW(1),          // 浏览 / 播放
    LIKE(2),          // 点赞
    FAVORITE(3),      // 收藏
    SUBSCRIBE(4),     // 追番 / 订阅
    DISLIKE(5),       // 不喜欢
    SHARE(6),         // 分享
    PROGRESS(7),      // 播放/阅读进度
    UNLOCK_CONTENT(8);// 点数解锁内容

    private final int code;

    UserActionType(int code) {
        this.code = code;
    }

    public int getCode() {
        return code;
    }
}
