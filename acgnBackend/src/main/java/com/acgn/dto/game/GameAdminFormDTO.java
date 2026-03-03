package com.acgn.dto.game;

import lombok.Data;

import java.time.LocalDate;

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
    private java.util.List<Long> tagIds;
}
