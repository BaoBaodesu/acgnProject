package com.acgn.service.tag;

import com.baomidou.mybatisplus.extension.service.IService;
import com.acgn.entity.ContentTag;
import com.acgn.entity.Tag;

import java.util.List;

public interface ContentTagService extends IService<ContentTag> {

    void replaceTags(Long contentId, Integer contentType, List<Tag> tags);

    void replaceTagIds(Long contentId, Integer contentType, List<Long> tagIds);

    List<Tag> listTags(Long contentId, Integer contentType);

    void removeByTagId(Long tagId);
}
