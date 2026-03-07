package com.acgn.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.acgn.entity.ComicChapter;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Select;

import java.util.List;

@Mapper
public interface ComicChapterMapper extends BaseMapper<ComicChapter> {

    @Select("SELECT * FROM comic_chapter WHERE status = 0 AND scheduled_publish_time IS NOT NULL AND scheduled_publish_time <= NOW()")
    List<ComicChapter> selectScheduledToPublish();
}