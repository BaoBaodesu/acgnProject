package com.acgn.service.schedule;

import com.acgn.dto.schedule.WeeklyScheduleItemRequest;
import com.acgn.dto.schedule.WeeklyScheduleView;
import com.acgn.entity.ContentWeeklySchedule;
import com.baomidou.mybatisplus.extension.service.IService;

import java.util.List;

public interface ContentWeeklyScheduleService extends IService<ContentWeeklySchedule> {
    List<ContentWeeklySchedule> listByContentId(Long contentId);

    boolean replaceSchedules(Long contentId, List<WeeklyScheduleItemRequest> items);

    List<WeeklyScheduleView> listActiveByContentType(Integer contentType);
}
