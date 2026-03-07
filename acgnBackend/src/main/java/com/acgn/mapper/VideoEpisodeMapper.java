package com.acgn.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.acgn.entity.VideoEpisode;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Select;

import java.util.List;

@Mapper
public interface VideoEpisodeMapper extends BaseMapper<VideoEpisode> {

    @Select("SELECT * FROM video_episode WHERE status = 0 AND scheduled_publish_time IS NOT NULL AND scheduled_publish_time <= NOW()")
    List<VideoEpisode> selectScheduledToPublish();
}
