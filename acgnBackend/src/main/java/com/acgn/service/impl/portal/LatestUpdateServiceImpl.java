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
        List<LatestUpdateItemDTO> result = new ArrayList<>();

        result.addAll(collectFromVideoEpisodes());
        result.addAll(collectFromComicChapters());
        result.addAll(collectFromNovelChapters());

        result.sort(Comparator.comparing(LatestUpdateItemDTO::getUpdateTime,
                Comparator.nullsLast(Comparator.reverseOrder())));

        return result;
    }

    private List<LatestUpdateItemDTO> collectFromVideoEpisodes() {
        List<VideoEpisode> episodes = videoEpisodeMapper.selectList(
                new LambdaQueryWrapper<VideoEpisode>()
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
            dto.setUpdateTime(ep.getPublishTime() != null ? ep.getPublishTime() : ep.getCreateTime());
            dto.setEpisodeId(ep.getId());
            list.add(dto);
        }
        return list;
    }

    private List<LatestUpdateItemDTO> collectFromComicChapters() {
        List<ComicChapter> chapters = comicChapterMapper.selectList(
                new LambdaQueryWrapper<ComicChapter>()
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
            dto.setUpdateTime(ch.getPublishTime() != null ? ch.getPublishTime() : ch.getCreateTime());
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
            dto.setUpdateTime(ch.getPublishTime() != null ? ch.getPublishTime() : ch.getCreateTime());
            dto.setChapterId(ch.getId());
            list.add(dto);
        }
        return list;
    }
}
