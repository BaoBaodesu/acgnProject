package com.acgn.service.content;

import com.baomidou.mybatisplus.extension.service.IService;
import com.acgn.entity.ContentRelation;

import java.util.List;
import java.util.Map;

public interface ContentRelationService extends IService<ContentRelation> {

    /**
     * 查询某内容的全部关联（联查 content 表获取 title/coverUrl）
     */
    List<Map<String, Object>> getRelations(Long contentId);

    /**
     * 设置关联（双向写入，事务内完成）。
     * 会先清除 source->targetType 和 target->sourceType 的旧关联再写入。
     */
    void setRelation(Long sourceId, Integer sourceType, Long targetId, Integer targetType);

    /**
     * 移除关联（双向删除）
     */
    void removeRelation(Long sourceId, Integer sourceType, Integer targetType);

    /**
     * 获取专辑关联的艺人列表（查 content_person 表）
     */
    List<Map<String, Object>> getRelatedArtists(Long albumContentId);

    /**
     * 为专辑添加关联艺人
     */
    void addRelatedArtist(Long albumContentId, Long personId);

    /**
     * 移除专辑的关联艺人
     */
    void removeRelatedArtist(Long albumContentId, Long personId);
}
