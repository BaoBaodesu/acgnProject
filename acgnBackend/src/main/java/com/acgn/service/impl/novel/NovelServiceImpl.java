package com.acgn.service.impl.novel;

import com.acgn.common.ContentType;
import com.acgn.entity.Content;
import com.acgn.entity.ContentStats;
import com.acgn.entity.ContentWeeklySchedule;
import com.acgn.entity.Novel;
import com.acgn.mapper.NovelMapper;
import com.acgn.service.content.ContentService;
import com.acgn.service.content.ContentStatsService;
import com.acgn.service.impl.anime.TxCallbacks;
import com.acgn.service.novel.NovelChapterContentService;
import com.acgn.service.novel.NovelChapterService;
import com.acgn.service.novel.NovelService;
import com.acgn.service.schedule.ContentWeeklyScheduleService;
import com.acgn.service.storage.StorageService;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class NovelServiceImpl extends ServiceImpl<NovelMapper, Novel> implements NovelService {

    private final ContentService contentService;
    private final ContentStatsService statsService;
    private final NovelChapterService chapterService;
    private final NovelChapterContentService contentServiceHelper;
    private final ContentWeeklyScheduleService scheduleService;
    private final StorageService storageService;
    private final TxCallbacks txCallbacks;

    @Override
    @Transactional
    public Long createWithContent(Novel novel, String title, String coverUrl, Integer status) {
        if (novel == null) {
            novel = new Novel();
        }
        Content content = new Content();
        content.setTitle(title);
        content.setCoverUrl(coverUrl);
        content.setContentType(ContentType.NOVEL.getCode());
        content.setStatus(status);
        contentService.save(content);

        ContentStats stats = new ContentStats();
        stats.setContentId(content.getId());
        stats.setContentType(ContentType.NOVEL.getCode());
        stats.setViewCount(0L);
        stats.setLikeCount(0L);
        stats.setCollectCount(0L);
        stats.setShareCount(0L);
        stats.setCommentCount(0L);
        statsService.save(stats);

        novel.setId(content.getId());
        if (StringUtils.hasText(title)) {
            novel.setTitle(title);
        }
        novel.setStatus(status);
        if (novel.getTotalChapters() == null) {
            novel.setTotalChapters(0);
        }
        if (novel.getWordCount() == null) {
            novel.setWordCount(0L);
        }
        this.save(novel);
        return content.getId();
    }

    @Override
    @Transactional
    public boolean updateWithContent(Novel novel, String title, String coverUrl, Integer status) {
        if (novel.getId() == null) {
            throw new IllegalArgumentException("缺少小说ID");
        }
        Content update = new Content();
        update.setId(novel.getId());
        if (StringUtils.hasText(title)) {
            update.setTitle(title);
        }
        if (StringUtils.hasText(coverUrl)) {
            update.setCoverUrl(coverUrl);
        }
        if (status != null) {
            update.setStatus(status);
            novel.setStatus(status);
        }
        contentService.updateById(update);
        return this.updateById(novel);
    }

    @Override
    public Page<Novel> pageQuery(Page<Novel> page, String title, String author, Integer status, String category) {
        return pageQuery(page, null, title, author, category, status, null);
    }

    @Override
    public Page<Novel> pageQuery(Page<Novel> page, String keyword, String title, String author, String category, Integer status, String sort) {
        String normalizedKeyword = normalize(keyword);
        String normalizedTitle = normalize(title);
        String normalizedAuthor = normalize(author);
        String normalizedCategory = normalize(category);
        String normalizedSort = normalize(sort);

        LambdaQueryWrapper<Novel> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(status != null, Novel::getStatus, status)
                .eq(normalizedCategory != null, Novel::getCategory, normalizedCategory);

        if (StringUtils.hasText(normalizedKeyword)) {
            wrapper.and(w -> w.like(Novel::getTitle, normalizedKeyword)
                    .or()
                    .like(Novel::getAuthor, normalizedKeyword));
        } else {
            wrapper.like(StringUtils.hasText(normalizedTitle), Novel::getTitle, normalizedTitle)
                    .like(StringUtils.hasText(normalizedAuthor), Novel::getAuthor, normalizedAuthor);
        }

        applySort(wrapper, normalizedSort);
        return this.page(page, wrapper);
    }

    @Override
    @Transactional
    public boolean removeAll(Long id) {
        if (id == null) {
            throw new IllegalArgumentException("缺少小说ID");
        }
        Content content = contentService.getById(id);
        String oldCover = content != null ? content.getCoverUrl() : null;
        boolean existed = content != null || this.getById(id) != null;

        List<Long> chapterIds = chapterService.listByNovel(id).stream()
                .map(com.acgn.entity.NovelChapter::getId)
                .collect(Collectors.toList());
        if (!chapterIds.isEmpty()) {
            contentServiceHelper.removeByChapterIds(chapterIds);
        }
        chapterService.removeByNovelId(id);

        statsService.remove(new LambdaQueryWrapper<ContentStats>()
                .eq(ContentStats::getContentId, id));
        scheduleService.remove(new LambdaQueryWrapper<ContentWeeklySchedule>()
                .eq(ContentWeeklySchedule::getContentId, id));
        contentService.removeByIdForce(id);
        boolean removed = this.removeById(id);

        if (existed) {
            if (StringUtils.hasText(oldCover)) {
                boolean stillReferenced = contentService.lambdaQuery()
                        .eq(Content::getCoverUrl, oldCover)
                        .ne(Content::getId, id)
                        .count() > 0;
                if (!stillReferenced) {
                    txCallbacks.runAfterCommit(() -> storageService.deleteCoverByUrl(oldCover));
                }
            }
            txCallbacks.runAfterCommit(() -> {
                try {
                    storageService.deleteNovelRaw(id);
                } catch (Exception ignored) {
                }
            });
        }

        return removed;
    }

    private void applySort(LambdaQueryWrapper<Novel> wrapper, String sort) {
        if (!StringUtils.hasText(sort)) {
            wrapper.orderByDesc(Novel::getUpdateTime);
            return;
        }
        switch (sort) {
            case "latest":
                wrapper.orderByDesc(Novel::getLatestUpdateTime).orderByDesc(Novel::getUpdateTime);
                break;
            case "new":
                wrapper.orderByDesc(Novel::getCreateTime);
                break;
            case "hot":
            case "popular":
                wrapper.orderByDesc(Novel::getWordCount).orderByDesc(Novel::getLatestUpdateTime);
                break;
            case "favorite":
            case "word_count":
                wrapper.orderByDesc(Novel::getWordCount);
                break;
            default:
                wrapper.orderByDesc(Novel::getUpdateTime);
                break;
        }
    }

    private String normalize(String value) {
        if (!StringUtils.hasText(value)) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }
}
