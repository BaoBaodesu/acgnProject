package com.acgn.dto.game;

import java.time.LocalDate;
import java.util.List;

import com.acgn.dto.ExternalLinkVO;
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

    private String officialUrl;

    private LocalDate releaseDate;

    private String description;

    private String developer;

    private String publisher;

    private String region;

    private List<String> supportLangList;

    private List<GamePlatformVO> platforms;

    private List<String> tags;

    private String status;

    private List<ExternalLinkVO> links;

    private GameStatsVO stats;
}
