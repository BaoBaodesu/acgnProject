package com.acgn.service.impl.portal;

import com.acgn.common.ContentType;
import com.acgn.common.enums.NovelStatusEnum;
import com.acgn.dto.LatestUpdateItemDTO;
import com.acgn.dto.PageResult;
import com.acgn.entity.ComicChapter;
import com.acgn.entity.Content;
import com.acgn.entity.NovelChapter;
import com.acgn.entity.VideoEpisode;
import com.acgn.mapper.ComicChapterMapper;
import com.acgn.mapper.NovelChapterMapper;
import com.acgn.mapper.VideoEpisodeMapper;
import com.acgn.service.content.ContentService;
import com.acgn.service.portal.LatestUpdateService;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.util.CollectionUtils;

@Service
@RequiredArgsConstructor
@Slf4j
public class LatestUpdateServiceImpl implements LatestUpdateService {

    private static final int FETCH_PER_SOURCE = 150;
    private static final int FETCH_RECENT_CONTENT = 60;

    private final VideoEpisodeMapper videoEpisodeMapper;
    private final ComicChapterMapper comicChapterMapper;
    private final NovelChapterMapper novelChapterMapper;
    private final ContentService contentService;

    @Override
    public List<LatestUpdateItemDTO> listForHome(int limit) {
        PageResult<LatestUpdateItemDTO> page = page(1, limit);
        return page.getItems() != null ? page.getItems() : Collections.emptyList();
    }

    @Override
    public PageResult<LatestUpdateItemDTO> page(int page, int pageSize) {
        int resolvedPage = page <= 0 ? 1 : page;
        int resolvedSize = pageSize <= 0 ? 20 : Math.min(pageSize, 100);

        List<LatestUpdateItemDTO> all = collectAndMerge();
        int total = all.size();
        int from = (resolvedPage - 1) * resolvedSize;
        int to = Math.min(from + resolvedSize, total);

        List<LatestUpdateItemDTO> items;
        if (from >= total) {
            items = Collections.emptyList();
        } else {
            items = new ArrayList<>(all.subList(from, to));
        }

        return new PageResult<LatestUpdateItemDTO>()
                .setTotal(total)
                .setPage(resolvedPage)
                .setPageSize(resolvedSize)
                .setItems(items);
    }

    private List<LatestUpdateItemDTO> collectAndMerge() {
        Map<String, LatestUpdateItemDTO> merged = new java.util.LinkedHashMap<>();

        mergeItems(merged, collectFromVideoEpisodes());
        mergeItems(merged, collectFromComicChapters());
        mergeItems(merged, collectFromNovelChapters());
        mergeItems(merged, collectFromRecentContentsWithoutSubItems());

        List<LatestUpdateItemDTO> result = new ArrayList<>(merged.values());
        result.sort(Comparator.comparing(LatestUpdateItemDTO::getUpdateTime,
                Comparator.nullsLast(Comparator.reverseOrder())));
        return result;
    }

    private void mergeItems(Map<String, LatestUpdateItemDTO> merged, List<LatestUpdateItemDTO> items) {
        if (CollectionUtils.isEmpty(items)) {
            return;
        }
        for (LatestUpdateItemDTO item : items) {
            if (item == null || item.getContentId() == null || item.getContentType() == null) {
                continue;
            }
            String key = item.getContentType() + ":" + item.getContentId();
            LatestUpdateItemDTO current = merged.get(key);
            if (current == null) {
                merged.put(key, item);
                continue;
            }
            LocalDateTime currentTime = current.getUpdateTime();
            LocalDateTime nextTime = item.getUpdateTime();
            if (currentTime == null || (nextTime != null && nextTime.isAfter(currentTime))) {
                merged.put(key, item);
            }
        }
    }

    private List<LatestUpdateItemDTO> collectFromVideoEpisodes() {
        List<VideoEpisode> episodes = videoEpisodeMapper.selectList(
                new LambdaQueryWrapper<VideoEpisode>()
                        .eq(VideoEpisode::getStatus, 1)
                        .orderByDesc(VideoEpisode::getPublishTime)
                        .last("LIMIT " + FETCH_PER_SOURCE));

        if (CollectionUtils.isEmpty(episodes)) {
            return Collections.emptyList();
        }

        List<Long> contentIds = episodes.stream()
                .map(VideoEpisode::getContentId)
                .filter(Objects::nonNull)
                .distinct()
                .collect(Collectors.toList());

        Map<Long, Content> contentMap = contentService.listByIds(contentIds).stream()
                .filter(Objects::nonNull)
                .filter(c -> !Objects.equals(c.getStatus(), NovelStatusEnum.OFF_SHELF.getCode()))
                .filter(c -> ContentType.isAnyOf(c.getContentType(), ContentType.ANIME, ContentType.VIDEO))
                .collect(Collectors.toMap(Content::getId, c -> c, (a, b) -> a));

        List<LatestUpdateItemDTO> list = new ArrayList<>();
        for (VideoEpisode ep : episodes) {
            Content content = contentMap.get(ep.getContentId());
            if (content == null) {
                continue;
            }
            LatestUpdateItemDTO dto = new LatestUpdateItemDTO();
            dto.setContentId(ep.getContentId());
            dto.setContentType(content.getContentType());
            dto.setTitle(content.getTitle());
            dto.setCoverUrl(content.getCoverUrl());
            dto.setUpdateLabel("第 " + (ep.getEpNo() != null ? ep.getEpNo() : 0) + " 集");
            dto.setUpdateTime(resolveEffectiveUpdateTime(content.getUpdateTime(), content.getCreateTime(),
                    ep.getPublishTime(), ep.getCreateTime()));
            dto.setEpisodeId(ep.getId());
            list.add(dto);
        }
        return list;
    }

    private List<LatestUpdateItemDTO> collectFromComicChapters() {
        List<ComicChapter> chapters = comicChapterMapper.selectList(
                new LambdaQueryWrapper<ComicChapter>()
                        .eq(ComicChapter::getStatus, 1)
                        .orderByDesc(ComicChapter::getPublishTime)
                        .last("LIMIT " + FETCH_PER_SOURCE));

        if (CollectionUtils.isEmpty(chapters)) {
            return Collections.emptyList();
        }

        List<Long> contentIds = chapters.stream()
                .map(ComicChapter::getContentId)
                .filter(Objects::nonNull)
                .distinct()
                .collect(Collectors.toList());

        Map<Long, Content> contentMap = contentService.listByIds(contentIds).stream()
                .filter(Objects::nonNull)
                .filter(c -> !Objects.equals(c.getStatus(), NovelStatusEnum.OFF_SHELF.getCode()))
                .filter(c -> ContentType.isAnyOf(c.getContentType(), ContentType.COMIC))
                .collect(Collectors.toMap(Content::getId, c -> c, (a, b) -> a));

        List<LatestUpdateItemDTO> list = new ArrayList<>();
        for (ComicChapter ch : chapters) {
            Content content = contentMap.get(ch.getContentId());
            if (content == null) {
                continue;
            }
            LatestUpdateItemDTO dto = new LatestUpdateItemDTO();
            dto.setContentId(ch.getContentId());
            dto.setContentType(ContentType.COMIC.getCode());
            dto.setTitle(content.getTitle());
            dto.setCoverUrl(content.getCoverUrl());
            dto.setUpdateLabel("第 " + (ch.getChapterNo() != null ? ch.getChapterNo() : 0) + " 话");
            dto.setUpdateTime(resolveEffectiveUpdateTime(content.getUpdateTime(), content.getCreateTime(),
                    ch.getPublishTime(), ch.getCreateTime()));
            dto.setChapterId(ch.getId());
            list.add(dto);
        }
        return list;
    }

    private List<LatestUpdateItemDTO> collectFromNovelChapters() {
        List<NovelChapter> chapters = novelChapterMapper.selectList(
                new LambdaQueryWrapper<NovelChapter>()
                        .eq(NovelChapter::getIsDeleted, 0)
                        .orderByDesc(NovelChapter::getPublishTime)
                        .last("LIMIT " + FETCH_PER_SOURCE));

        if (CollectionUtils.isEmpty(chapters)) {
            return Collections.emptyList();
        }

        List<Long> novelIds = chapters.stream()
                .map(NovelChapter::getNovelId)
                .filter(Objects::nonNull)
                .distinct()
                .collect(Collectors.toList());

        Map<Long, Content> contentMap = contentService.listByIds(novelIds).stream()
                .filter(Objects::nonNull)
                .filter(c -> !Objects.equals(c.getStatus(), NovelStatusEnum.OFF_SHELF.getCode()))
                .filter(c -> ContentType.isAnyOf(c.getContentType(), ContentType.NOVEL))
                .collect(Collectors.toMap(Content::getId, c -> c, (a, b) -> a));

        List<LatestUpdateItemDTO> list = new ArrayList<>();
        for (NovelChapter ch : chapters) {
            Content content = contentMap.get(ch.getNovelId());
            if (content == null) {
                continue;
            }
            LatestUpdateItemDTO dto = new LatestUpdateItemDTO();
            dto.setContentId(ch.getNovelId());
            dto.setContentType(ContentType.NOVEL.getCode());
            dto.setTitle(content.getTitle());
            dto.setCoverUrl(content.getCoverUrl());
            dto.setUpdateLabel("第 " + (ch.getChapterIndex() != null ? ch.getChapterIndex() : 0) + " 章");
            dto.setUpdateTime(resolveEffectiveUpdateTime(content.getUpdateTime(), content.getCreateTime(),
                    ch.getPublishTime(), ch.getCreateTime()));
            dto.setChapterId(ch.getId());
            list.add(dto);
        }
        return list;
    }

    private List<LatestUpdateItemDTO> collectFromRecentContentsWithoutSubItems() {
        List<Content> contents = contentService.lambdaQuery()
                .eq(Content::getIsDeleted, 0)
                .in(Content::getContentType,
                        ContentType.ANIME.getCode(),
                        ContentType.VIDEO.getCode(),
                        ContentType.COMIC.getCode(),
                        ContentType.NOVEL.getCode())
                .ne(Content::getStatus, NovelStatusEnum.OFF_SHELF.getCode())
                .orderByDesc(Content::getUpdateTime)
                .orderByDesc(Content::getCreateTime)
                .last("LIMIT " + FETCH_RECENT_CONTENT)
                .list();
        if (CollectionUtils.isEmpty(contents)) {
            return Collections.emptyList();
        }

        List<Long> contentIds = contents.stream()
                .map(Content::getId)
                .filter(Objects::nonNull)
                .collect(Collectors.toList());
        if (contentIds.isEmpty()) {
            return Collections.emptyList();
        }

        Map<Long, VideoEpisode> latestEpisodeMap = videoEpisodeMapper.selectList(
                        new LambdaQueryWrapper<VideoEpisode>()
                                .eq(VideoEpisode::getStatus, 1)
                                .in(VideoEpisode::getContentId, contentIds)
                                .orderByDesc(VideoEpisode::getPublishTime)
                                .orderByDesc(VideoEpisode::getCreateTime))
                .stream()
                .filter(ep -> ep.getContentId() != null)
                .collect(Collectors.toMap(
                        VideoEpisode::getContentId,
                        ep -> ep,
                        (a, b) -> a
                ));

        Map<Long, ComicChapter> latestComicChapterMap = comicChapterMapper.selectList(
                        new LambdaQueryWrapper<ComicChapter>()
                                .eq(ComicChapter::getStatus, 1)
                                .in(ComicChapter::getContentId, contentIds)
                                .orderByDesc(ComicChapter::getPublishTime)
                                .orderByDesc(ComicChapter::getCreateTime))
                .stream()
                .filter(chapter -> chapter.getContentId() != null)
                .collect(Collectors.toMap(
                        ComicChapter::getContentId,
                        chapter -> chapter,
                        (a, b) -> a
                ));

        Map<Long, NovelChapter> latestNovelChapterMap = novelChapterMapper.selectList(
                        new LambdaQueryWrapper<NovelChapter>()
                                .eq(NovelChapter::getIsDeleted, 0)
                                .in(NovelChapter::getNovelId, contentIds)
                                .orderByDesc(NovelChapter::getPublishTime)
                                .orderByDesc(NovelChapter::getCreateTime))
                .stream()
                .filter(chapter -> chapter.getNovelId() != null)
                .collect(Collectors.toMap(
                        NovelChapter::getNovelId,
                        chapter -> chapter,
                        (a, b) -> a
                ));

        List<LatestUpdateItemDTO> list = new ArrayList<>();
        for (Content content : contents) {
            if (hasPublishedSubItem(content, latestEpisodeMap, latestComicChapterMap, latestNovelChapterMap)) {
                continue;
            }

            LatestUpdateItemDTO dto = new LatestUpdateItemDTO();
            dto.setContentId(content.getId());
            dto.setContentType(content.getContentType());
            dto.setTitle(content.getTitle());
            dto.setCoverUrl(content.getCoverUrl());
            dto.setUpdateLabel("新内容");
            dto.setUpdateTime(content.getUpdateTime() != null ? content.getUpdateTime() : content.getCreateTime());
            list.add(dto);
        }
        return list;
    }

    private LocalDateTime resolveEffectiveUpdateTime(LocalDateTime contentUpdateTime,
                                                     LocalDateTime contentCreateTime,
                                                     LocalDateTime subItemPublishTime,
                                                     LocalDateTime subItemCreateTime) {
        LocalDateTime contentTime = contentUpdateTime != null ? contentUpdateTime : contentCreateTime;
        LocalDateTime subItemTime = subItemPublishTime != null ? subItemPublishTime : subItemCreateTime;
        if (contentTime == null) {
            return subItemTime;
        }
        if (subItemTime == null) {
            return contentTime;
        }
        return contentTime.isAfter(subItemTime) ? contentTime : subItemTime;
    }

    private boolean hasPublishedSubItem(Content content,
                                        Map<Long, VideoEpisode> latestEpisodeMap,
                                        Map<Long, ComicChapter> latestComicChapterMap,
                                        Map<Long, NovelChapter> latestNovelChapterMap) {
        if (content == null || content.getId() == null) {
            return false;
        }
        if (ContentType.isAnyOf(content.getContentType(), ContentType.ANIME, ContentType.VIDEO)) {
            return latestEpisodeMap.containsKey(content.getId());
        }
        if (ContentType.isAnyOf(content.getContentType(), ContentType.COMIC)) {
            return latestComicChapterMap.containsKey(content.getId());
        }
        if (ContentType.isAnyOf(content.getContentType(), ContentType.NOVEL)) {
            return latestNovelChapterMap.containsKey(content.getId());
        }
        return false;
    }
}
