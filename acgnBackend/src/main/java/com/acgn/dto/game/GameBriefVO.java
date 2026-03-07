package com.acgn.dto.game;

import java.time.LocalDate;
import java.util.List;

import lombok.Data;
import lombok.experimental.Accessors;

@Data
@Accessors(chain = true)
public class GameBriefVO {

    private Long id;

    private String title;

    private String coverUrl;

    private String coverBannerUrl;

    private LocalDate releaseDate;

    private String descrBrief;

    private List<GamePlatformVO> platforms;

    private List<String> tags;

    private GameStatsVO stats;

    private Boolean favorite;
}
