package com.acgn.entity.enums;

public enum AudioQualityLevel {
    STANDARD(1),
    HIGH(2),
    LOSSLESS(3),
    HIRES(4);

    private final int code;

    AudioQualityLevel(int code) {
        this.code = code;
    }

    public int getCode() {
        return code;
    }

    public static AudioQualityLevel fromCode(int code) {
        for (AudioQualityLevel level : values()) {
            if (level.code == code) {
                return level;
            }
        }
        throw new IllegalArgumentException("Unknown audio quality code: " + code);
    }

    public boolean canTranscodeTo(AudioQualityLevel target) {
        return target != null && target.code <= this.code;
    }
}
