package com.acgn.common.enums;

public enum NotifyCategory {
    CONTENT_UPDATE(1),
    INTERACTION(2),
    SYSTEM(3);

    private final int code;

    NotifyCategory(int code) {
        this.code = code;
    }

    public int getCode() {
        return code;
    }
}
