package com.acgn.dto;

import com.acgn.dto.game.GamePlatformVO;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import lombok.Data;
import lombok.experimental.Accessors;

@Data
@Accessors(chain = true)
public class MyGameItemVO {

    private Long id;

    private String title;

    private String coverUrl;

    private LocalDate releaseDate;

    private String userStatus;

    private LocalDateTime lastPlayed;

    private LocalDateTime addedDate;

    private Boolean isFavorited;

    private List<GamePlatformVO> platforms;
}
