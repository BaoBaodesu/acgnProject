package com.acgn.dto.music;

import com.acgn.config.jackson.StringOrObjectToStringDeserializer;
import com.fasterxml.jackson.annotation.JsonAlias;
import com.fasterxml.jackson.databind.annotation.JsonDeserialize;
import lombok.Data;

import java.util.List;

@Data
public class AlbumAdminSaveRequest {
    private Long contentId;
    @JsonAlias("name")
    private String title;
    @JsonDeserialize(using = StringOrObjectToStringDeserializer.class)
    private String coverUrl;
    private String artistName;
    private Long primaryArtistId;
    private List<Long> artistIds;
    private String description;
    private String releaseDate;
    private Integer vipOnly;
    private Integer pricePoints;
    private String region;
    private String label;
    private Integer status;
    private List<Long> trackIds;
}
