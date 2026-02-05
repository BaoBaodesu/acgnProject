package com.acgn.dto.schedule;

import lombok.Data;

import java.util.List;

@Data
public class WeeklyScheduleRequest {
    private List<WeeklyScheduleItemRequest> items;
}
