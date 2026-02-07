package com.acgn.common.enums;

import com.fasterxml.jackson.annotation.JsonCreator;

public enum NovelStatusEnum {
    ONGOING(0, "连载"),
    COMPLETED(1, "完结"),
    OFF_SHELF(2, "下架");

    private final int code;
    private final String label;

    NovelStatusEnum(int code, String label) {
        this.code = code;
        this.label = label;
    }

    public int getCode() {
        return code;
    }

    public String getLabel() {
        return label;
    }

    @JsonCreator
    public static NovelStatusEnum fromValue(Object value) {
        if (value == null) {
            return null;
        }

        if (value instanceof Number) {
            int code = ((Number) value).intValue();
            for (NovelStatusEnum e : values()) {
                if (e.code == code) {
                    return e;
                }
            }
        }

        String s = String.valueOf(value).trim();
        if (s.isEmpty()) {
            return null;
        }

        try {
            int code = Integer.parseInt(s);
            for (NovelStatusEnum e : values()) {
                if (e.code == code) {
                    return e;
                }
            }
        } catch (NumberFormatException ignore) {
        }

        for (NovelStatusEnum e : values()) {
            if (e.name().equalsIgnoreCase(s)) {
                return e;
            }
        }

        for (NovelStatusEnum e : values()) {
            if (e.label.equalsIgnoreCase(s)) {
                return e;
            }
        }

        throw new IllegalArgumentException("Unknown NovelStatusEnum value: " + value);
    }
}
