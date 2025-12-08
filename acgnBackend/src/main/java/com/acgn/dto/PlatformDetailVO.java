package com.acgn.dto;

import java.util.List;

import com.acgn.dto.game.GameBriefVO;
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
