package com.acgn.dto.music;

import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.fasterxml.jackson.databind.ser.std.ToStringSerializer;
import lombok.Data;

import java.util.List;

@Data
public class TrackAdminDto {
    @JsonSerialize(using = ToStringSerializer.class)
    private Long id;
    @JsonSerialize(using = ToStringSerializer.class)
    private Long contentId;
    private String title;
    private String coverUrl;
    @JsonSerialize(using = ToStringSerializer.class)
    private Long albumId;
    private String albumTitle;
    private String albumName;
    private String artistNames;
    private String artistName;
    private Integer durationSeconds;
    private Integer status;
    private String lyricFileName;
    private List<Long> tagIds;
    private List<String> tagNames;
}
