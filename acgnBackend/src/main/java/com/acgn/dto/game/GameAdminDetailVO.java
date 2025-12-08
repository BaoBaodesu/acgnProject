package com.acgn.dto.game;

import lombok.Data;

import java.time.LocalDate;
import java.util.List;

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

    private List<String> platformCodes;
    private List<Long> tagIds;
}
