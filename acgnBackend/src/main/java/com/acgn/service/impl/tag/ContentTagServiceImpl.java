package com.acgn.service.impl.tag;

import com.acgn.entity.ContentTag;
import com.acgn.entity.Tag;
import com.acgn.mapper.ContentTagMapper;
import com.acgn.service.tag.ContentTagService;
import com.acgn.service.tag.TagService;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.util.CollectionUtils;

import java.util.*;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class ContentTagServiceImpl extends ServiceImpl<ContentTagMapper, ContentTag> implements ContentTagService {

    private final TagService tagService;

    @Override
    public void replaceTags(Long contentId, Integer contentType, List<Tag> tags) {
        List<Long> tagIds = (tags == null) ? Collections.emptyList()
                : tags.stream()
                .filter(Objects::nonNull)
                .map(Tag::getId)
                .filter(Objects::nonNull)
                .distinct()
                .collect(Collectors.toList());
        replaceTagIds(contentId, contentType, tagIds);
    }

    @Override
    public void replaceTagIds(Long contentId, Integer contentType, List<Long> tagIds) {
        LambdaQueryWrapper<ContentTag> removeWrapper = new LambdaQueryWrapper<ContentTag>()
                .eq(ContentTag::getContentId, contentId)
                .eq(ContentTag::getContentType, contentType);
        this.remove(removeWrapper);

        if (CollectionUtils.isEmpty(tagIds)) {
            return;
        }
        List<ContentTag> relations = tagIds.stream()
                .filter(Objects::nonNull)
                .distinct()
                .map(tagId -> {
                    ContentTag relation = new ContentTag();
                    relation.setContentId(contentId);
                    relation.setContentType(contentType);
                    relation.setTagId(tagId);
                    return relation;
                })
                .collect(Collectors.toList());
        if (!relations.isEmpty()) {
            this.saveBatch(relations);
        }
    }

    @Override
    public List<Tag> listTags(Long contentId, Integer contentType) {
        List<ContentTag> relations = this.lambdaQuery()
                .eq(ContentTag::getContentId, contentId)
                .eq(ContentTag::getContentType, contentType)
                .list();
        if (relations.isEmpty()) {
            return Collections.emptyList();
        }
        List<Long> tagIds = relations.stream()
                .map(ContentTag::getTagId)
                .filter(Objects::nonNull)
                .collect(Collectors.toList());
        if (tagIds.isEmpty()) {
            return Collections.emptyList();
        }
        Map<Long, Tag> tagMap = tagService.listByIds(tagIds).stream()
                .collect(Collectors.toMap(Tag::getId, tag -> tag, (a, b) -> a));
        List<Tag> result = new ArrayList<>();
        for (ContentTag relation : relations) {
            Tag tag = tagMap.get(relation.getTagId());
            if (tag != null) {
                result.add(tag);
            }
        }
        return result;
    }

    @Override
    public void removeByTagId(Long tagId) {
        if (tagId == null) {
            return;
        }
        this.remove(new LambdaQueryWrapper<ContentTag>()
                .eq(ContentTag::getTagId, tagId));
    }
}
