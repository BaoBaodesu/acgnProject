package com.acgn.service.novel.dto;

public class NovelImportResult {

    private Long novelId;
    private Long volumeId;
    private int insertedCount;
    private int replacedCount;
    private int clearedCount;
    private int errorCount;
    private int totalChapters;
    private int totalParsed;
    private String rawPath;
    private String message;

    public NovelImportResult() {
    }

    public NovelImportResult(Long novelId,
                             Long volumeId,
                             int insertedCount,
                             int replacedCount,
                             int clearedCount,
                             int errorCount,
                             int totalChapters,
                             int totalParsed,
                             String rawPath,
                             String message) {
        this.novelId = novelId;
        this.volumeId = volumeId;
        this.insertedCount = insertedCount;
        this.replacedCount = replacedCount;
        this.clearedCount = clearedCount;
        this.errorCount = errorCount;
        this.totalChapters = totalChapters;
        this.totalParsed = totalParsed;
        this.rawPath = rawPath;
        this.message = message;
    }

    public static Builder builder() {
        return new Builder();
    }

    public static class Builder {
        private Long novelId;
        private Long volumeId;
        private int insertedCount;
        private int replacedCount;
        private int clearedCount;
        private int errorCount;
        private int totalChapters;
        private int totalParsed;
        private String rawPath;
        private String message;

        public Builder novelId(Long novelId) {
            this.novelId = novelId;
            return this;
        }

        public Builder volumeId(Long volumeId) {
            this.volumeId = volumeId;
            return this;
        }

        public Builder insertedCount(int insertedCount) {
            this.insertedCount = insertedCount;
            return this;
        }

        public Builder replacedCount(int replacedCount) {
            this.replacedCount = replacedCount;
            return this;
        }

        public Builder clearedCount(int clearedCount) {
            this.clearedCount = clearedCount;
            return this;
        }

        public Builder errorCount(int errorCount) {
            this.errorCount = errorCount;
            return this;
        }

        public Builder totalChapters(int totalChapters) {
            this.totalChapters = totalChapters;
            return this;
        }

        public Builder totalParsed(int totalParsed) {
            this.totalParsed = totalParsed;
            return this;
        }

        public Builder rawPath(String rawPath) {
            this.rawPath = rawPath;
            return this;
        }

        public Builder message(String message) {
            this.message = message;
            return this;
        }

        // 兼容历史 builder 字段名
        public Builder inserted(int inserted) {
            return insertedCount(inserted);
        }

        public Builder replaced(int replaced) {
            return replacedCount(replaced);
        }

        public Builder cleared(int cleared) {
            return clearedCount(cleared);
        }

        public NovelImportResult build() {
            return new NovelImportResult(
                    novelId,
                    volumeId,
                    insertedCount,
                    replacedCount,
                    clearedCount,
                    errorCount,
                    totalChapters,
                    totalParsed,
                    rawPath,
                    message
            );
        }
    }

    public Long getNovelId() {
        return novelId;
    }

    public void setNovelId(Long novelId) {
        this.novelId = novelId;
    }

    public Long getVolumeId() {
        return volumeId;
    }

    public void setVolumeId(Long volumeId) {
        this.volumeId = volumeId;
    }

    public int getInsertedCount() {
        return insertedCount;
    }

    public void setInsertedCount(int insertedCount) {
        this.insertedCount = insertedCount;
    }

    public int getReplacedCount() {
        return replacedCount;
    }

    public void setReplacedCount(int replacedCount) {
        this.replacedCount = replacedCount;
    }

    public int getClearedCount() {
        return clearedCount;
    }

    public void setClearedCount(int clearedCount) {
        this.clearedCount = clearedCount;
    }

    public int getErrorCount() {
        return errorCount;
    }

    public void setErrorCount(int errorCount) {
        this.errorCount = errorCount;
    }

    public int getTotalChapters() {
        return totalChapters;
    }

    public void setTotalChapters(int totalChapters) {
        this.totalChapters = totalChapters;
    }

    public int getTotalParsed() {
        return totalParsed;
    }

    public void setTotalParsed(int totalParsed) {
        this.totalParsed = totalParsed;
    }

    public String getRawPath() {
        return rawPath;
    }

    public void setRawPath(String rawPath) {
        this.rawPath = rawPath;
    }

    public String getMessage() {
        return message;
    }

    public void setMessage(String message) {
        this.message = message;
    }

    // 兼容历史 JSON 字段（如测试断言 $.data.inserted）
    public int getInserted() {
        return insertedCount;
    }

    public void setInserted(int inserted) {
        this.insertedCount = inserted;
    }

    public int getReplaced() {
        return replacedCount;
    }

    public void setReplaced(int replaced) {
        this.replacedCount = replaced;
    }

    public int getCleared() {
        return clearedCount;
    }

    public void setCleared(int cleared) {
        this.clearedCount = cleared;
    }
}
