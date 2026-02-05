package com.acgn.dto.schedule;

import lombok.Data;

import java.time.LocalTime;

@Data
public class WeeklyScheduleView {
    private Long contentId;
    private Integer weekday;
    private LocalTime timeOfDay;
    private Integer status;
    private String remark;
    private String title;
    private String coverUrl;
    private Integer contentType;
}
