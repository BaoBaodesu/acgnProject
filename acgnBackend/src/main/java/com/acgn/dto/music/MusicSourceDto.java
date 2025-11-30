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
    private Integer qualityLevel;
    private String codec;
    private Integer bitrateKbps;
    private Integer sampleRate;
    private Integer bitDepth;
    private Integer durationSeconds;
    private String url;
}
