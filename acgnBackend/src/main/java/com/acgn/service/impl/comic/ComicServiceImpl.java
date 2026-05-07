package com.acgn.service.impl.comic;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.acgn.common.ContentType;
import com.acgn.entity.Comic;
import com.acgn.entity.Content;
import com.acgn.entity.ContentStats;
import com.acgn.entity.ContentWeeklySchedule;
import com.acgn.entity.Tag;
import com.acgn.mapper.ComicMapper;
import com.acgn.service.comic.ComicChapterService;
import com.acgn.service.comic.ComicService;
import com.acgn.service.cache.ContentCacheInvalidationService;
import com.acgn.service.content.ContentService;
import com.acgn.service.content.ContentStatsService;
import com.acgn.service.schedule.ContentWeeklyScheduleService;
import com.acgn.service.tag.ContentTagService;
import com.acgn.service.tag.TagService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.CollectionUtils;
import org.springframework.util.StringUtils;

import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class ComicServiceImpl extends ServiceImpl<ComicMapper, Comic> implements ComicService {

    private static final Set<String> PAGE_DISPLAY_MODE_SET =
            new HashSet<>(Arrays.asList("SINGLE", "DOUBLE"));

    private final ContentService contentService;
    private final ContentStatsService statsService;
    private final ComicChapterService chapterService;
    private final TagService tagService;
    private final ContentTagService contentTagService;
    private final ContentWeeklyScheduleService scheduleService;
    private final ContentCacheInvalidationService contentCacheInvalidationService;

    @Override
    @Transactional
    public Long createWithContent(Comic comic, Long contentId, String title, String coverUrl, Integer status, List<Tag> tags) {
        List<Tag> resolvedTags = tagService.ensureTags(tags);
        if (contentId != null) {
            Content existing = contentService.getById(contentId);
            if (existing == null) {
                throw new IllegalArgumentException("关联的内容不存在");
            }
            if (!Objects.equals(existing.getContentType(), ContentType.COMIC.getCode())) {
                throw new IllegalArgumentException("仅允许关联漫画类型的内容");
            }
            if (this.getById(contentId) != null) {
                throw new IllegalArgumentException("该内容已存在漫画信息");
            }

            Content update = new Content();
            update.setId(contentId);
            if (StringUtils.hasText(title)) {
                update.setTitle(title);
            }
            if (StringUtils.hasText(coverUrl)) {
                update.setCoverUrl(coverUrl);
            }
            if (status != null) {
                update.setStatus(status);
                comic.setStatus(status);
            }
            contentService.updateById(update);

            comic.setId(contentId);
            if (comic.getTotalChapters() == null) {
                comic.setTotalChapters(0);
            }
            applyPageDisplayMode(comic);
            this.save(comic);
            contentTagService.replaceTags(contentId, ContentType.COMIC.getCode(), resolvedTags);
            contentCacheInvalidationService.evictComic(contentId);
            return contentId;
        }

        Content content = new Content();
        content.setTitle(title);
        content.setCoverUrl(coverUrl);
        content.setContentType(ContentType.COMIC.getCode());
        content.setStatus(status);
        contentService.save(content);

        ContentStats stats = new ContentStats();
        stats.setContentId(content.getId());
        stats.setContentType(ContentType.COMIC.getCode());
        stats.setViewCount(0L);
        stats.setLikeCount(0L);
        stats.setCollectCount(0L);
        stats.setShareCount(0L);
        stats.setCommentCount(0L);
        statsService.save(stats);

        comic.setId(content.getId());
        comic.setStatus(status);
        if (comic.getTotalChapters() == null) {
            comic.setTotalChapters(0);
        }
        applyPageDisplayMode(comic);
        this.save(comic);
        contentTagService.replaceTags(content.getId(), ContentType.COMIC.getCode(), resolvedTags);
        contentCacheInvalidationService.evictComic(content.getId());
        return content.getId();
    }

    @Override
    @Transactional
    public boolean updateWithContent(Comic comic, Long contentId, String title, String coverUrl, Integer status, List<Tag> tags) {
        List<Tag> resolvedTags = tagService.ensureTags(tags);
        Long targetId = contentId != null ? contentId : comic.getId();
        if (targetId == null) {
            throw new IllegalArgumentException("缺少漫画ID");
        }
        comic.setId(targetId);

        Content update = new Content();
        update.setId(targetId);
        update.setContentType(ContentType.COMIC.getCode());
        if (StringUtils.hasText(title)) {
            update.setTitle(title);
        }
        if (StringUtils.hasText(coverUrl)) {
            update.setCoverUrl(coverUrl);
        }
        if (status != null) {
            update.setStatus(status);
            comic.setStatus(status);
        }
        contentService.updateById(update);

        applyPageDisplayMode(comic);
        boolean updated = this.updateById(comic);
        if (updated) {
            contentTagService.replaceTags(targetId, ContentType.COMIC.getCode(), resolvedTags);
            contentCacheInvalidationService.evictComic(targetId);
        }
        return updated;
    }

    @Override
    public Page<Comic> pageQuery(Page<Comic> page, String keyword, Integer status, Integer sourceType, Integer seriesType) {
        LambdaQueryWrapper<Comic> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(status != null, Comic::getStatus, status)
                .eq(sourceType != null, Comic::getSourceType, sourceType)
                .eq(seriesType != null, Comic::getSeriesType, seriesType);

        if (StringUtils.hasText(keyword)) {
            List<Long> contentIds = contentService.lambdaQuery()
                    .select(Content::getId)
                    .eq(Content::getContentType, ContentType.COMIC.getCode())
                    .like(Content::getTitle, keyword)
                    .list()
                    .stream()
                    .map(Content::getId)
                    .collect(Collectors.toList());
            if (CollectionUtils.isEmpty(contentIds)) {
                page.setTotal(0);
                page.setRecords(Collections.emptyList());
                return page;
            }
            wrapper.in(Comic::getId, contentIds);
        }

        // 按最新更新时间倒序排序，最新更新的漫画排在前面
        wrapper.orderByDesc(Comic::getUpdateTime)
                .orderByDesc(Comic::getUploadTime)
                .orderByDesc(Comic::getId);

        return this.page(page, wrapper);
    }

    @Override
    @Transactional
    public boolean removeAll(Long id) {
        if (id == null) {
            throw new IllegalArgumentException("缺少漫画ID");
        }

        chapterService.removeByComicId(id);

        statsService.remove(new LambdaQueryWrapper<ContentStats>()
                .eq(ContentStats::getContentId, id));

        contentTagService.replaceTags(id, ContentType.COMIC.getCode(), Collections.emptyList());

        scheduleService.remove(new LambdaQueryWrapper<ContentWeeklySchedule>()
                .eq(ContentWeeklySchedule::getContentId, id));

        contentService.removeByIdForce(id);

        boolean removed = this.removeById(id);
        if (removed) {
            contentCacheInvalidationService.evictComic(id);
        }
        return removed;
    }

    private void applyPageDisplayMode(Comic comic) {
        if (comic == null) {
            return;
        }
        if (comic.getPageDisplayMode() == null && comic.getReadingMode() == null) {
            return;
        }
        String normalized = normalizePageDisplayMode(comic.getPageDisplayMode());
        if (!"HORIZONTAL_FLIP".equals(comic.getReadingMode())) {
            comic.setPageDisplayMode("SINGLE");
        } else {
            comic.setPageDisplayMode(normalized);
        }
    }

    private String normalizePageDisplayMode(String value) {
        if (!StringUtils.hasText(value)) {
            return "SINGLE";
        }
        String normalized = value.trim().toUpperCase();
        return PAGE_DISPLAY_MODE_SET.contains(normalized) ? normalized : "SINGLE";
    }
}
