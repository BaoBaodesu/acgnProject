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
}
