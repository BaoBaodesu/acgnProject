package com.acgn.dto.history;

import lombok.Data;

import java.time.LocalDate;
import java.util.List;

@Data
public class HistoryGroupDTO {
    private LocalDate date;
    private String displayLabel;
    private List<HistoryRecordDTO> items;
}
