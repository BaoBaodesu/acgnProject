package com.acgn.service.storage.video;

import java.nio.file.Path;
import java.util.List;

public interface VideoTranscodeService {

    void scheduleTranscodeVariants(Path source, Path dir, String baseName,
                                   Long contentId, Long episodeId, Integer episodeNo,
                                   Integer durationSeconds, String codec, Integer bitrateKbps,
                                   String originalQuality, Integer sourceHeight);

    MediaInfo probeMedia(Path file);

    List<TranscodeProgress> getProgress(Long contentId, Long episodeId);

    class MediaInfo {
        private String codec;
        private Integer bitrateKbps;
        private Integer durationSeconds;
        private Integer height;

        public String getCodec() {
            return codec;
        }

        public void setCodec(String codec) {
            this.codec = codec;
        }

        public Integer getBitrateKbps() {
            return bitrateKbps;
        }

        public void setBitrateKbps(Integer bitrateKbps) {
            this.bitrateKbps = bitrateKbps;
        }

        public Integer getDurationSeconds() {
            return durationSeconds;
        }

        public void setDurationSeconds(Integer durationSeconds) {
            this.durationSeconds = durationSeconds;
        }

        public Integer getHeight() {
            return height;
        }

        public void setHeight(Integer height) {
            this.height = height;
        }
    }

    class TranscodeProgress {
        private String quality;
        private Integer progress;
        private String status;
        private String message;

        public String getQuality() {
            return quality;
        }

        public void setQuality(String quality) {
            this.quality = quality;
        }

        public Integer getProgress() {
            return progress;
        }

        public void setProgress(Integer progress) {
            this.progress = progress;
        }

        public String getStatus() {
            return status;
        }

        public void setStatus(String status) {
            this.status = status;
        }

        public String getMessage() {
            return message;
        }

        public void setMessage(String message) {
            this.message = message;
        }
    }
}
