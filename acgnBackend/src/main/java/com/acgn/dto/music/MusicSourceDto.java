package com.acgn.dto.music;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class MusicSourceDto {

    private Long id;
    private String format;
    private Integer bitrateKbps;
    private String url;
    private Long sizeBytes;
    private Integer durationSeconds;
    private Integer qualityLevel;
    private Integer isPrimary;
}
