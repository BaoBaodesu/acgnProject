package com.acgn.modules.game.admin.vo;

import java.util.Date;
import java.util.List;
import lombok.Data;

@Data
public class GameAdminListVO {

    private Long id;

    private String title;

    private String originalTitle;

    private String coverImageUrl;

    private String developer;

    private String publisher;

    private Date releaseDate;

    private Integer status;

    private List<String> platformNames;

    private List<String> tagNames;

    private Date updateTime;
}
