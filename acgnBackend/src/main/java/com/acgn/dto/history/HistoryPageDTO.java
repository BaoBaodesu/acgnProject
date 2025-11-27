package com.acgn.dto.history;

import lombok.Data;

import java.util.List;

@Data
public class HistoryPageDTO {
    private List<HistoryGroupDTO> groups;
    private int page;
    private int size;
    private boolean hasMore;
    private long total;
}
