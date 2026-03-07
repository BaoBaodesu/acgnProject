package com.acgn.mapper;

import com.acgn.entity.NovelChapter;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.DeleteProvider;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import java.util.List;

@Mapper
public interface NovelChapterMapper extends BaseMapper<NovelChapter> {

    @Select("SELECT id FROM novel_chapter WHERE novel_id = #{novelId}")
    List<Long> selectAllChapterIdsByNovelId(@Param("novelId") Long novelId);

    /** 按ID查询章节（跳过 @TableLogic，用于定时/手动上架前获取信息） */
    @Select("SELECT * FROM novel_chapter WHERE id = #{id}")
    NovelChapter selectByIdIgnoreLogic(@Param("id") Long id);

    /** 查询定时到期待上架的章节（跳过 @TableLogic，仅查 is_deleted=1 且 scheduled_publish_time<=NOW()） */
    @Select("SELECT * FROM novel_chapter WHERE is_deleted = 1 AND scheduled_publish_time IS NOT NULL AND scheduled_publish_time <= NOW()")
    List<NovelChapter> selectScheduledToPublish();

    @Delete("DELETE FROM novel_chapter WHERE novel_id = #{novelId}")
    int deletePhysicalByNovelId(@Param("novelId") Long novelId);

    @DeleteProvider(type = NovelChapterSqlProvider.class, method = "deletePhysicalByIds")
    int deletePhysicalByIds(@Param("chapterIds") List<Long> chapterIds);

    /** 定时上架：将章节设为可见并清除定时时间与通知标记（绕过 @TableLogic） */
    @Update("UPDATE novel_chapter SET is_deleted = 0, scheduled_publish_time = NULL, notified = 1, update_time = NOW() WHERE id = #{id}")
    int publishScheduledById(@Param("id") Long id);
}
