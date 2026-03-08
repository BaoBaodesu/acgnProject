package com.acgn.service.impl.tag;

import com.acgn.entity.ContentTag;
import com.acgn.entity.Tag;
import com.acgn.mapper.ContentTagMapper;
import com.acgn.mapper.TagMapper;
import com.acgn.service.tag.TagService;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.util.CollectionUtils;
import org.springframework.util.StringUtils;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class TagServiceImpl extends ServiceImpl<TagMapper, Tag> implements TagService {

    private static final int DEFAULT_MAX_TAGS_PER_CONTENT = 3;

    private final ContentTagMapper contentTagMapper;

    @Override
    public List<Tag> ensureTags(List<Tag> candidates) {
        return ensureTags(candidates, DEFAULT_MAX_TAGS_PER_CONTENT);
    }

    @Override
    public List<Tag> ensureTags(List<Tag> candidates, int maxTags) {
        if (CollectionUtils.isEmpty(candidates)) {
            return Collections.emptyList();
        }

        List<Tag> normalized = new ArrayList<>();
        Set<Long> seenIds = new LinkedHashSet<>();
        Set<String> seenNameKeys = new LinkedHashSet<>();

        for (Tag candidate : candidates) {
            if (candidate == null) {
                continue;
            }
            Long id = candidate.getId();
            String name = candidate.getName();
            if (id != null) {
                if (seenIds.add(id)) {
                    Tag stub = new Tag();
                    stub.setId(id);
                    normalized.add(stub);
                }
                continue;
            }
            if (!StringUtils.hasText(name)) {
                continue;
            }
            String trimmed = name.trim();
            if (trimmed.isEmpty()) {
                continue;
            }
            String key = trimmed.toLowerCase(Locale.ROOT);
            if (seenNameKeys.add(key)) {
                Tag stub = new Tag();
                stub.setName(trimmed);
                normalized.add(stub);
            }
        }

        if (normalized.isEmpty()) {
            return Collections.emptyList();
        }
        if (normalized.size() > maxTags) {
            throw new IllegalArgumentException("最多仅允许关联 " + maxTags + " 个标签");
        }

        List<Long> idList = normalized.stream()
                .map(Tag::getId)
                .filter(Objects::nonNull)
                .collect(Collectors.toList());
        Map<Long, Tag> existById = new HashMap<>();
        if (!idList.isEmpty()) {
            this.listByIds(idList).forEach(tag -> existById.put(tag.getId(), tag));
        }

        List<String> nameList = normalized.stream()
                .map(Tag::getName)
                .filter(StringUtils::hasText)
                .collect(Collectors.toList());
        Map<String, Tag> existByName = new HashMap<>();
        if (!nameList.isEmpty()) {
            this.lambdaQuery().in(Tag::getName, nameList).list()
                    .forEach(tag -> existByName.put(tag.getName(), tag));
        }

        List<Tag> resolved = new ArrayList<>(normalized.size());
        for (Tag stub : normalized) {
            Long id = stub.getId();
            if (id != null) {
                Tag exist = existById.get(id);
                if (exist == null) {
                    throw new IllegalArgumentException("标签不存在: " + id);
                }
                resolved.add(exist);
                continue;
            }
            String name = stub.getName();
            if (!StringUtils.hasText(name)) {
                continue;
            }
            Tag exist = existByName.get(name);
            if (exist == null) {
                Tag created = createIgnoringDuplicate(name);
                existByName.put(created.getName(), created);
                resolved.add(created);
            } else {
                resolved.add(exist);
            }
        }
        return resolved;
    }

    private Tag createIgnoringDuplicate(String name) {
        Tag tag = new Tag();
        tag.setName(name);
        try {
            this.save(tag);
            return tag;
        } catch (DuplicateKeyException ex) {
            Tag exist = this.lambdaQuery().eq(Tag::getName, name).one();
            if (exist != null) {
                return exist;
            }
            throw ex;
        }
    }

    @Override
    public Tag createTag(String name) {
        String trimmed = normalizeName(name);
        if (!StringUtils.hasText(trimmed)) {
            throw new IllegalArgumentException("标签名称不能为空");
        }
        boolean exists = this.lambdaQuery().eq(Tag::getName, trimmed).count() > 0;
        if (exists) {
            throw new IllegalArgumentException("标签已存在");
        }
        Tag tag = new Tag();
        tag.setName(trimmed);
        this.save(tag);
        return this.getById(tag.getId());
    }

    @Override
    public Tag updateTagName(Long id, String name) {
        if (id == null) {
            throw new IllegalArgumentException("缺少标签ID");
        }
        String trimmed = normalizeName(name);
        if (!StringUtils.hasText(trimmed)) {
            throw new IllegalArgumentException("标签名称不能为空");
        }
        boolean exists = this.lambdaQuery()
                .eq(Tag::getName, trimmed)
                .ne(Tag::getId, id)
                .count() > 0;
        if (exists) {
            throw new IllegalArgumentException("标签已存在");
        }
        Tag tag = new Tag();
        tag.setId(id);
        tag.setName(trimmed);
        boolean updated = this.updateById(tag);
        if (!updated) {
            throw new IllegalArgumentException("标签不存在: " + id);
        }
        return this.getById(id);
    }

    @Override
    public boolean deleteTag(Long id) {
        if (id == null) {
            return false;
        }
        return this.removeById(id);
    }

    @Override
    public List<Tag> listAllOrdered() {
        return this.lambdaQuery()
                .orderByDesc(Tag::getCreateTime)
                .list();
    }

    @Override
    public List<Tag> listByContentType(Integer contentType) {
        if (contentType == null) {
            return Collections.emptyList();
        }
        List<Long> tagIds = contentTagMapper.selectList(
                new LambdaQueryWrapper<ContentTag>()
                        .select(ContentTag::getTagId)
                        .eq(ContentTag::getContentType, contentType))
                .stream()
                .map(ContentTag::getTagId)
                .filter(Objects::nonNull)
                .distinct()
                .collect(Collectors.toList());
        if (tagIds.isEmpty()) {
            return Collections.emptyList();
        }
        List<Tag> list = this.listByIds(tagIds);
        list.sort(Comparator.comparing(t -> t.getName() != null ? t.getName() : ""));
        return list;
    }

    private String normalizeName(String name) {
        if (name == null) {
            return null;
        }
        return name.trim();
    }
}
