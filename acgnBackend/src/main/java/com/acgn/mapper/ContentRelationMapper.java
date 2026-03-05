package com.acgn.mapper;

import com.acgn.entity.ContentRelation;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;
import java.util.Map;

public interface ContentRelationMapper extends BaseMapper<ContentRelation> {

    @Delete("DELETE FROM content_relation WHERE source_id = #{sourceId} AND source_type = #{sourceType} AND target_type = #{targetType}")
    int deleteBySourceAndTypes(@Param("sourceId") Long sourceId,
                               @Param("sourceType") Integer sourceType,
                               @Param("targetType") Integer targetType);

    @Select("SELECT cr.target_id, cr.target_type, c.title, c.cover_url " +
            "FROM content_relation cr " +
            "JOIN `content` c ON c.id = cr.target_id AND c.is_deleted = 0 " +
            "WHERE cr.source_id = #{sourceId}")
    List<Map<String, Object>> selectRelationsWithContent(@Param("sourceId") Long sourceId);

    /**
     * 兼容历史仅保存「反向」记录的情况：
     * 当当前内容作为 target_id 出现在表中时，同样把另一端内容查出来。
     */
    @Select("SELECT cr.source_id AS target_id, cr.source_type AS target_type, c.title, c.cover_url " +
            "FROM content_relation cr " +
            "JOIN `content` c ON c.id = cr.source_id AND c.is_deleted = 0 " +
            "WHERE cr.target_id = #{targetId}")
    List<Map<String, Object>> selectRelationsWhereTarget(@Param("targetId") Long targetId);

    @Select("SELECT p.id, p.name, p.avatar " +
            "FROM content_person cp " +
            "JOIN person p ON p.id = cp.person_id AND p.is_deleted = 0 " +
            "WHERE cp.content_id = #{contentId} AND cp.content_type = #{contentType}")
    List<Map<String, Object>> selectRelatedArtists(@Param("contentId") Long contentId,
                                                   @Param("contentType") Integer contentType);

    @Insert("INSERT IGNORE INTO content_person (content_id, content_type, person_id) " +
            "VALUES (#{contentId}, #{contentType}, #{personId})")
    int insertContentPerson(@Param("contentId") Long contentId,
                            @Param("contentType") Integer contentType,
                            @Param("personId") Long personId);

    @Delete("DELETE FROM content_person WHERE content_id = #{contentId} " +
            "AND content_type = #{contentType} AND person_id = #{personId}")
    int deleteContentPerson(@Param("contentId") Long contentId,
                            @Param("contentType") Integer contentType,
                            @Param("personId") Long personId);
}
