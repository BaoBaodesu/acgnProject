package com.acgn.dto.game;

import java.time.LocalDate;
import java.util.List;

import com.acgn.dto.IdNameVO;
import lombok.Data;
import lombok.experimental.Accessors;

@Data
@Accessors(chain = true)
public class GameNewsItemVO {

    private Long id;

    private String title;

    private String summary;

    private String coverUrl;

    private String category;

    private String source;

    private LocalDate publishDate;

    private Long viewCount;

    private List<IdNameVO> associatedGames;
}
