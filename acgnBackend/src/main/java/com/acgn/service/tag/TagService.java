package com.acgn.service.tag;

import com.baomidou.mybatisplus.extension.service.IService;
import com.acgn.entity.Tag;

import java.util.List;

public interface TagService extends IService<Tag> {

    List<Tag> ensureTags(List<Tag> candidates);

    List<Tag> ensureTags(List<Tag> candidates, int maxTags);

    Tag createTag(String name);

    Tag updateTagName(Long id, String name);

    boolean deleteTag(Long id);

    List<Tag> listAllOrdered();

    /**
     * 按内容类型列出已关联的标签（去重、按名称排序），用于用户端筛选等。
     * @param contentType 内容类型，如 {@link com.acgn.common.ContentType#GAME}
     */
    List<Tag> listByContentType(Integer contentType);
}
