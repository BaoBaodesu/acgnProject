package com.acgn.dto.game;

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

    private List<SimplePlatformVO> platforms;

    private String userStatus;

    private LocalDateTime lastPlayed;

    private LocalDateTime addedDate;

    private Boolean isFavorited;
}
