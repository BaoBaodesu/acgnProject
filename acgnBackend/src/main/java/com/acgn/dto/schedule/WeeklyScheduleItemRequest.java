package com.acgn.dto.schedule;

import lombok.Data;

import java.time.LocalTime;

@Data
public class WeeklyScheduleItemRequest {
    private Integer weekday;
    private LocalTime timeOfDay;
    private Integer status;
    private String remark;
}
