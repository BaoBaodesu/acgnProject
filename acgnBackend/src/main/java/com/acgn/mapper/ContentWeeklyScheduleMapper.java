package com.acgn.mapper;

import com.acgn.dto.schedule.WeeklyScheduleView;
import com.acgn.entity.ContentWeeklySchedule;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

@Mapper
public interface ContentWeeklyScheduleMapper extends BaseMapper<ContentWeeklySchedule> {

    @Select("SELECT cws.content_id AS contentId, cws.weekday AS weekday, cws.time_of_day AS timeOfDay, " +
            "cws.status AS status, cws.remark AS remark, c.title AS title, c.cover_url AS coverUrl, " +
            "c.content_type AS contentType " +
            "FROM content_weekly_schedule cws " +
            "JOIN content c ON c.id = cws.content_id " +
            "WHERE c.content_type = #{contentType} " +
            "AND c.is_deleted = 0 " +
            "AND cws.status = 1 " +
            "ORDER BY cws.weekday ASC, cws.time_of_day ASC, cws.content_id ASC")
    List<WeeklyScheduleView> listActiveByContentType(@Param("contentType") Integer contentType);
}
