package com.acgn.dto.game;

import java.time.LocalDate;
import java.util.List;
import lombok.Data;

@Data
public class GameAdminFormDTO {

    private Long id;
    private String title;
    private String coverUrl;
    private String coverBannerUrl;
    private Boolean showBanner;
    private String officialUrl;
    private String description;
    private String developer;
    private String publisher;
    private LocalDate releaseDate;
    private String descrBrief;
    private Integer status;
    private List<Long> tagIds;
    private List<String> platformCodes;
}
