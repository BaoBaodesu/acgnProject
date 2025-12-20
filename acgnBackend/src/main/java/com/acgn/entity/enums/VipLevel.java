package com.acgn.entity.enums;

/**
 * 会员等级枚举。
 */
public enum VipLevel {
    NORMAL(0),
    VIP(1);

    private final int code;

    VipLevel(int code) {
        this.code = code;
    }

    public int getCode() {
        return code;
    }
}
