package com.acgn.dto.game;

import java.time.LocalDate;
import java.util.List;

import com.acgn.dto.SimplePlatformVO;
import lombok.Data;
import lombok.experimental.Accessors;

@Data
@Accessors(chain = true)
public class GameBriefVO {

    private Long id;

    private String title;

    private String coverUrl;

    private LocalDate releaseDate;

    private String descrBrief;

    private List<SimplePlatformVO> platforms;

    private List<String> tags;

    private GameStatsVO stats;

    private Boolean favorite;
}
