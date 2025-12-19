package com.acgn.common.enums;

public enum NotifyTargetType {
    CONTENT(1),
    COMMENT(2),
    USER(3),
    SYSTEM(4);

    private final int code;

    NotifyTargetType(int code) {
        this.code = code;
    }

    public int getCode() {
        return code;
    }
}
