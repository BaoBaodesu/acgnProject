package com.acgn.dto.game;

import java.util.List;
import lombok.Data;
import lombok.experimental.Accessors;

@Data
@Accessors(chain = true)
public class PlatformDetailVO {

    private String code;

    private String name;

    private String logoUrl;

    private String description;

    private Boolean enabled;

    private List<GameBriefVO> featuredGames;
}
