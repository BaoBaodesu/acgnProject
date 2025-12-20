package com.acgn.entity.enums;

/**
 * 点数变更类型。
 */
public enum PointsChangeType {
    RECHARGE,
    SPEND,
    BONUS;

    public String getCode() {
        return name();
    }
}
