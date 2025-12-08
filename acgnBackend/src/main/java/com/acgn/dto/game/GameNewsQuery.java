package com.acgn.dto.game;

import java.time.LocalDate;
import lombok.Data;
import lombok.experimental.Accessors;

@Data
@Accessors(chain = true)
public class GameNewsQuery {

    private String category;

    private String keyword;

    private LocalDate dateStart;

    private LocalDate dateEnd;

    private Integer page = 1;

    private Integer pageSize = 10;
}
