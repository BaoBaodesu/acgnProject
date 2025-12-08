package com.acgn.dto.game;

import lombok.Data;

import java.time.LocalDate;
import java.util.List;

@Data
public class GameAdminFormDTO {

    private Long id;                    // 编辑时使用
    private String title;
    private String coverUrl;
    private String coverBannerUrl;
    private String developer;
    private String publisher;
    private LocalDate releaseDate;
    private String descrBrief;
    private Integer status;            // 0草稿 1发布 2下架

    private List<String> platformCodes;
    private List<Long> tagIds;
}
