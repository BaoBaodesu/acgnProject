package com.acgn.mapper;

import com.acgn.entity.NovelChapter;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.DeleteProvider;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

@Mapper
public interface NovelChapterMapper extends BaseMapper<NovelChapter> {

    @Select("SELECT id FROM novel_chapter WHERE novel_id = #{novelId}")
    List<Long> selectAllChapterIdsByNovelId(@Param("novelId") Long novelId);

    @Delete("DELETE FROM novel_chapter WHERE novel_id = #{novelId}")
    int deletePhysicalByNovelId(@Param("novelId") Long novelId);

    @DeleteProvider(type = NovelChapterSqlProvider.class, method = "deletePhysicalByIds")
    int deletePhysicalByIds(@Param("chapterIds") List<Long> chapterIds);
}
