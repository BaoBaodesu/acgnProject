package com.acgn.dto.music;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class MusicLibrarySummaryDto {
    private long artistCount;
    private long albumCount;
    private long trackCount;
    private long recentCount;
}
