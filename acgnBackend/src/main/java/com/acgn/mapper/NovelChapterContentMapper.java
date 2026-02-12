package com.acgn.mapper;

import com.acgn.entity.NovelChapterContent;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface NovelChapterContentMapper extends BaseMapper<NovelChapterContent> {

    @Delete({
            "<script>",
            "DELETE FROM novel_chapter_content WHERE chapter_id IN",
            "<foreach collection='chapterIds' item='id' open='(' separator=',' close=')'>",
            "#{id}",
            "</foreach>",
            "</script>"
    })
    int deletePhysicalByChapterIds(@Param("chapterIds") List<Long> chapterIds);

    @Delete("DELETE FROM novel_chapter_content WHERE chapter_id = #{chapterId}")
    int deletePhysicalByChapterId(@Param("chapterId") Long chapterId);
}
