package com.acgn.dto.game;

import lombok.Data;

import java.time.LocalDate;

@Data
public class GameAdminDetailVO {

    private Long id;
    private String title;
    private String coverUrl;
    private String coverBannerUrl;
    private String developer;
    private String publisher;
    private LocalDate releaseDate;
    private String descrBrief;
    private Integer status;

    private java.util.List<Long> tagIds;

    private java.util.List<String> platformCodes;
}
