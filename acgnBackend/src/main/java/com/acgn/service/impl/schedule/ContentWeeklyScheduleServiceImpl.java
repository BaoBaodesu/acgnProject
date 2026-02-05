package com.acgn.service.impl.schedule;

import com.acgn.dto.schedule.WeeklyScheduleItemRequest;
import com.acgn.dto.schedule.WeeklyScheduleView;
import com.acgn.entity.ContentWeeklySchedule;
import com.acgn.mapper.ContentWeeklyScheduleMapper;
import com.acgn.service.schedule.ContentWeeklyScheduleService;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import org.springframework.stereotype.Service;
import org.springframework.util.CollectionUtils;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
public class ContentWeeklyScheduleServiceImpl
        extends ServiceImpl<ContentWeeklyScheduleMapper, ContentWeeklySchedule>
        implements ContentWeeklyScheduleService {

    @Override
    public List<ContentWeeklySchedule> listByContentId(Long contentId) {
        if (contentId == null) {
            return new ArrayList<>();
        }
        return this.list(new LambdaQueryWrapper<ContentWeeklySchedule>()
                .eq(ContentWeeklySchedule::getContentId, contentId)
                .orderByAsc(ContentWeeklySchedule::getWeekday));
    }

    @Override
    public boolean replaceSchedules(Long contentId, List<WeeklyScheduleItemRequest> items) {
        if (contentId == null) {
            return false;
        }
        this.remove(new LambdaQueryWrapper<ContentWeeklySchedule>()
                .eq(ContentWeeklySchedule::getContentId, contentId));

        if (CollectionUtils.isEmpty(items)) {
            return true;
        }

        Map<Integer, WeeklyScheduleItemRequest> deduped = new HashMap<>();
        for (WeeklyScheduleItemRequest item : items) {
            if (item == null || item.getWeekday() == null) {
                continue;
            }
            deduped.put(item.getWeekday(), item);
        }

        List<ContentWeeklySchedule> entities = new ArrayList<>();
        for (WeeklyScheduleItemRequest item : deduped.values()) {
            Integer weekday = item.getWeekday();
            if (weekday < 0 || weekday > 6) {
                continue;
            }
            ContentWeeklySchedule schedule = new ContentWeeklySchedule();
            schedule.setContentId(contentId);
            schedule.setWeekday(weekday);
            schedule.setTimeOfDay(item.getTimeOfDay());
            schedule.setStatus(item.getStatus() == null ? 1 : item.getStatus());
            schedule.setRemark(item.getRemark());
            entities.add(schedule);
        }

        if (entities.isEmpty()) {
            return true;
        }
        for (ContentWeeklySchedule entity : entities) {
            this.baseMapper.insert(entity);
        }
        return true;
    }

    @Override
    public List<WeeklyScheduleView> listActiveByContentType(Integer contentType) {
        if (contentType == null) {
            return new ArrayList<>();
        }
        return this.baseMapper.listActiveByContentType(contentType);
    }
}
