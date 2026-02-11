package com.acgn.dto.music;

import lombok.Data;

import java.time.LocalDateTime;
import java.util.List;

@Data
public class AlbumDetailVO {
    private Long contentId;
    private Long albumId;
    private String title;
    private String coverUrl;
    private Integer status;
    private Integer vipOnly;
    private Integer pricePoints;
    private LocalDateTime createTime;
    private String artistName;
    private String releaseDate;
    private Integer totalTracks;
    private Integer totalDuration;
    private String region;
    private String label;
    private String description;
    private List<TrackDto> tracks;
}
