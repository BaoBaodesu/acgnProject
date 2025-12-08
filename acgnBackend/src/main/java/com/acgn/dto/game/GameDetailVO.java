package com.acgn.dto.game;

import java.time.LocalDate;
import java.util.List;

import com.acgn.dto.ExternalLinkVO;
import com.acgn.dto.SimplePlatformVO;
import lombok.Data;
import lombok.experimental.Accessors;

@Data
@Accessors(chain = true)
public class GameDetailVO {

    private Long id;

    private String title;

    private String subTitle;

    private String descrBrief;

    private String coverUrl;

    private String heroImage;

    private LocalDate releaseDate;

    private String description;

    private String developer;

    private String publisher;

    private String region;

    private List<String> supportLangList;

    private List<String> tags;

    private String status;

    private List<SimplePlatformVO> platforms;

    private List<ExternalLinkVO> links;

    private GameStatsVO stats;
}
