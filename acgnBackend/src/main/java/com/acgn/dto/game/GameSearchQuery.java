package com.acgn.dto.game;

import java.time.LocalDate;
import lombok.Data;
import lombok.experimental.Accessors;

@Data
@Accessors(chain = true)
public class GameSearchQuery {

    private String keyword;

    private String platform;

    private String tag;

    private String status;

    private LocalDate dateStart;

    private LocalDate dateEnd;

    private String sort;

    private Integer page = 1;

    private Integer pageSize = 10;
}
