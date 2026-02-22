package com.acgn.service.impl.novel;

import com.acgn.common.ContentType;
import com.acgn.common.enums.NovelStatusEnum;
import com.acgn.entity.Content;
import com.acgn.entity.ContentStats;
import com.acgn.entity.ContentWeeklySchedule;
import com.acgn.entity.Novel;
import com.acgn.entity.NovelChapter;
import com.acgn.mapper.NovelMapper;
import com.acgn.service.content.ContentService;
import com.acgn.service.content.ContentStatsService;
import com.acgn.service.novel.NovelChapterContentService;
import com.acgn.service.novel.NovelChapterService;
import com.acgn.service.novel.NovelService;
import com.acgn.service.schedule.ContentWeeklyScheduleService;
import com.acgn.service.storage.StorageService;
import com.acgn.service.tag.ContentTagService;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class NovelServiceImpl extends ServiceImpl<NovelMapper, Novel> implements NovelService {

    private final ContentService contentService;
    private final ContentStatsService statsService;
    private final NovelChapterService chapterService;
    private final NovelChapterContentService contentServiceHelper;
    private final ContentWeeklyScheduleService scheduleService;
    private final ContentTagService contentTagService;
    private final StorageService storageService;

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
        update.setContentType(ContentType.NOVEL.getCode());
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
        return pageQuery(page, keyword, title, author, category, status, sort, false);
    }

    @Override
    public Page<Novel> pageQueryVisible(Page<Novel> page, String keyword, String title, String author, String category, Integer status, String sort) {
        return pageQuery(page, keyword, title, author, category, status, sort, true);
    }

    private Page<Novel> pageQuery(Page<Novel> page, String keyword, String title, String author, String category, Integer status, String sort, boolean excludeOffShelf) {
        String normalizedKeyword = normalize(keyword);
        String normalizedTitle = normalize(title);
        String normalizedAuthor = normalize(author);
        String normalizedCategory = normalize(category);
        String normalizedSort = normalize(sort);

        LambdaQueryWrapper<Novel> wrapper = new LambdaQueryWrapper<>();
        if (status != null) {
            wrapper.eq(Novel::getStatus, status);
        } else if (excludeOffShelf) {
            wrapper.ne(Novel::getStatus, NovelStatusEnum.OFF_SHELF.getCode());
        }
        wrapper.eq(normalizedCategory != null, Novel::getCategory, normalizedCategory);

        if (StringUtils.hasText(normalizedKeyword)) {
            wrapper.and(w -> w.like(Novel::getTitle, normalizedKeyword)
                    .or()
                    .like(Novel::getAuthor, normalizedKeyword));
        } else {
            wrapper.like(StringUtils.hasText(normalizedTitle), Novel::getTitle, normalizedTitle)
                    .like(StringUtils.hasText(normalizedAuthor), Novel::getAuthor, normalizedAuthor);
        }

        applySort(wrapper, normalizedSort);
        Page<Novel> result = this.page(page, wrapper);
        attachCoverUrls(result.getRecords());
        return result;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean removeAll(Long id) {
        if (id == null) {
            return false;
        }

        Novel novel = this.getById(id);
        if (novel == null) {
            return false;
        }

        Content content = contentService.getById(id);
        String oldCover = content != null ? content.getCoverUrl() : null;

        List<Long> chapterIds = chapterService.listAllChapterIdsByNovel(id);
        if (chapterIds != null && !chapterIds.isEmpty()) {
            boolean removedChapterContent = contentServiceHelper.removeByChapterIdsForce(chapterIds);
            if (!removedChapterContent) {
                throw new RuntimeException("删除小说章节内容失败");
            }
            boolean removedChapters = chapterService.removeByIdsForce(chapterIds);
            if (!removedChapters) {
                throw new RuntimeException("删除小说章节失败");
            }
        }

        statsService.remove(new LambdaQueryWrapper<ContentStats>()
                .eq(ContentStats::getContentId, id));
        scheduleService.remove(new LambdaQueryWrapper<ContentWeeklySchedule>()
                .eq(ContentWeeklySchedule::getContentId, id));
        contentTagService.replaceTags(id, ContentType.NOVEL.getCode(), java.util.Collections.emptyList());

        int removedNovelRows = baseMapper.deletePhysicalById(id);
        if (removedNovelRows <= 0) {
            throw new RuntimeException("删除小说失败");
        }

        boolean removedContent = contentService.removeByIdForce(id);
        if (!removedContent) {
            throw new RuntimeException("删除内容失败");
        }

        if (StringUtils.hasText(oldCover)) {
            boolean stillReferenced = contentService.lambdaQuery()
                    .eq(Content::getCoverUrl, oldCover)
                    .ne(Content::getId, id)
                    .count() > 0;
            if (!stillReferenced) {
                storageService.deleteCoverByUrl(oldCover);
            }
        }
        try {
            storageService.deleteNovelRaw(id);
            storageService.deleteNovelAll(id);
        } catch (IOException e) {
            throw new RuntimeException("删除小说文件失败", e);
        }

        return true;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public String updateCover(Long novelId, MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new IllegalArgumentException("封面文件不能为空");
        }
        if (novelId == null) {
            throw new IllegalArgumentException("缺少小说ID");
        }
        Novel novel = getById(novelId);
        if (novel == null) {
            throw new IllegalArgumentException("小说不存在");
        }
        Content content = contentService.getById(novelId);
        if (content == null) {
            throw new IllegalArgumentException("小说内容不存在");
        }
        String oldCoverUrl = content.getCoverUrl();
        String newCoverUrl;
        try {
            newCoverUrl = storageService.saveCover(file, "novel", novelId, novel.getTitle());
        } catch (IOException e) {
            throw new RuntimeException("上传封面失败: " + e.getMessage(), e);
        }

        Content update = new Content();
        update.setId(novelId);
        update.setCoverUrl(newCoverUrl);
        boolean updated = contentService.updateById(update);
        if (!updated) {
            storageService.deleteCoverByUrl(newCoverUrl);
            throw new RuntimeException("更新封面失败");
        }

        if (StringUtils.hasText(oldCoverUrl) && !oldCoverUrl.equals(newCoverUrl)) {
            storageService.deleteCoverByUrl(oldCoverUrl);
        }
        return newCoverUrl;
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

    private void attachCoverUrls(List<Novel> novels) {
        if (novels == null || novels.isEmpty()) {
            return;
        }
        List<Long> ids = novels.stream()
                .map(Novel::getId)
                .collect(Collectors.toList());
        if (ids.isEmpty()) {
            return;
        }
        Map<Long, Content> contentMap = contentService.listByIds(ids).stream()
                .collect(Collectors.toMap(Content::getId, Function.identity(), (a, b) -> a));
        novels.forEach(novel -> {
            Content content = contentMap.get(novel.getId());
            if (content != null) {
                novel.setCoverUrl(content.getCoverUrl());
            }
        });
    }

    @Override
    @Transactional
    public void refreshNovelWordCount(Long novelId) {
        if (novelId == null) {
            return;
        }
        List<NovelChapter> chapters = chapterService.listByNovel(novelId);
        long total = chapters.stream()
                .map(NovelChapter::getWordCount)
                .filter(java.util.Objects::nonNull)
                .mapToLong(Long::longValue)
                .sum();
        Novel update = new Novel();
        update.setId(novelId);
        update.setWordCount(total);
        this.updateById(update);
    }
}
