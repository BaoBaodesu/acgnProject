package com.acgn.modules.game.admin.dto;

import com.acgn.modules.game.admin.vo.PlatformBindVO;
import lombok.Data;

import java.util.Date;
import java.util.List;

@Data
public class GameAdminSaveDTO {
    private Long id;
    private String title;
    private String originalTitle;
    private String alias;
    private String coverImageUrl;
    private String coverBannerUrl;
    private String descrBrief;
    private String description;
    private String developer;
    private String publisher;
    private Date releaseDate;
    private String region;
    private String genres;
    private String languageSupport;
    private Integer playerMin;
    private Integer playerMax;
    private Boolean coOpSupport;
    private Integer status;
    private List<PlatformBindVO> platforms;
    private List<Long> tagIds;
}
