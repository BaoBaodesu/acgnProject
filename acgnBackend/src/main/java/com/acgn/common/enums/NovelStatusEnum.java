package com.acgn.common.enums;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;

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

    @JsonValue
    public String toJson() {
        return this.name();
    }

    @JsonCreator
    public static NovelStatusEnum fromJson(Object v) {
        if (v == null) {
            return null;
        }

        if (v instanceof Number) {
            int code = ((Number) v).intValue();
            for (NovelStatusEnum e : values()) {
                if (e.code == code) {
                    return e;
                }
            }
            return ONGOING;
        }

        String s = String.valueOf(v).trim();
        if (s.isEmpty()) {
            return null;
        }

        if (s.matches("^-?\\d+$")) {
            int code = Integer.parseInt(s);
            for (NovelStatusEnum e : values()) {
                if (e.code == code) {
                    return e;
                }
            }
            return ONGOING;
        }

        for (NovelStatusEnum e : values()) {
            if (e.name().equalsIgnoreCase(s)) {
                return e;
            }
        }

        for (NovelStatusEnum e : values()) {
            if (e.label.equals(s)) {
                return e;
            }
        }

        if ("FINISHED".equalsIgnoreCase(s)) {
            return COMPLETED;
        }
        if ("REMOVED".equalsIgnoreCase(s) || "DOWN".equalsIgnoreCase(s)) {
            return OFF_SHELF;
        }

        return ONGOING;
    }
}
