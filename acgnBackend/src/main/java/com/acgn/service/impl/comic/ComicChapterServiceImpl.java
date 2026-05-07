package com.acgn.service.impl.comic;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.acgn.entity.Comic;
import com.acgn.entity.ComicChapter;
import com.acgn.mapper.ComicChapterMapper;
import com.acgn.mapper.ComicMapper;
import com.acgn.service.cache.ContentCacheInvalidationService;
import com.acgn.service.comic.ComicChapterService;
import com.acgn.service.comic.ComicPageService;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.CollectionUtils;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class ComicChapterServiceImpl extends ServiceImpl<ComicChapterMapper, ComicChapter> implements ComicChapterService {

    private final ComicMapper comicMapper;
    private final ComicPageService pageService;
    private final ContentCacheInvalidationService contentCacheInvalidationService;

    @Override
    @Transactional
    public ComicChapter createChapter(ComicChapter chapter) {
        if (chapter == null || chapter.getContentId() == null) {
            throw new IllegalArgumentException("缺少漫画ID");
        }
        if (chapter.getPageCount() == null) {
            chapter.setPageCount(0);
        }
        this.save(chapter);
        refreshTotalChapters(chapter.getContentId());
        contentCacheInvalidationService.evictComic(chapter.getContentId());
        return chapter;
    }

    @Override
    @Transactional
    public boolean updateChapter(ComicChapter chapter) {
        if (chapter == null || chapter.getId() == null) {
            throw new IllegalArgumentException("缺少章节ID");
        }
        boolean updated = this.updateById(chapter);
        if (updated && chapter.getContentId() != null) {
            refreshTotalChapters(chapter.getContentId());
            contentCacheInvalidationService.evictComic(chapter.getContentId());
        }
        return updated;
    }

    @Override
    @Transactional
    public boolean deleteChapter(Long chapterId) {
        if (chapterId == null) {
            throw new IllegalArgumentException("缺少章节ID");
        }
        ComicChapter chapter = this.getById(chapterId);
        if (chapter == null) {
            return false;
        }
        pageService.removeByChapter(chapterId);
        boolean removed = this.removeById(chapterId);
        refreshTotalChapters(chapter.getContentId());
        if (removed) {
            contentCacheInvalidationService.evictComic(chapter.getContentId());
        }
        return removed;
    }

    @Override
    public Page<ComicChapter> pageByComic(Page<ComicChapter> page, Long comicId, Integer status) {
        if (comicId == null) {
            throw new IllegalArgumentException("缺少漫画ID");
        }
        LambdaQueryWrapper<ComicChapter> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(ComicChapter::getContentId, comicId)
                .eq(status != null, ComicChapter::getStatus, status)
                .orderByAsc(ComicChapter::getChapterNo);
        return this.page(page, wrapper);
    }

    @Override
    @Transactional
    public boolean adjustChapterNumbers(Long comicId, List<Long> chapterIdsInOrder) {
        if (comicId == null) {
            throw new IllegalArgumentException("缺少漫画ID");
        }
        if (CollectionUtils.isEmpty(chapterIdsInOrder)) {
            return false;
        }
        List<ComicChapter> chapters = this.lambdaQuery()
                .eq(ComicChapter::getContentId, comicId)
                .list();
        if (CollectionUtils.isEmpty(chapters)) {
            return false;
        }
        Map<Long, ComicChapter> chapterMap = chapters.stream()
                .collect(Collectors.toMap(ComicChapter::getId, Function.identity()));
        List<ComicChapter> updates = new ArrayList<>();
        int order = 1;
        for (Long chapterId : chapterIdsInOrder) {
            ComicChapter chapter = chapterMap.get(chapterId);
            if (chapter != null && (chapter.getChapterNo() == null || !chapter.getChapterNo().equals(order))) {
                ComicChapter update = new ComicChapter();
                update.setId(chapterId);
                update.setChapterNo(order);
                updates.add(update);
            }
            order++;
        }
        if (!updates.isEmpty()) {
            this.updateBatchById(updates);
        }
        refreshTotalChapters(comicId);
        contentCacheInvalidationService.evictComic(comicId);
        return true;
    }

    @Override
    @Transactional
    public boolean removeByComicId(Long comicId) {
        List<ComicChapter> chapters = this.lambdaQuery()
                .eq(ComicChapter::getContentId, comicId)
                .list();
        if (CollectionUtils.isEmpty(chapters)) {
            refreshTotalChapters(comicId);
            return false;
        }
        for (ComicChapter chapter : chapters) {
            pageService.removeByChapter(chapter.getId());
        }
        List<Long> ids = chapters.stream()
                .map(ComicChapter::getId)
                .collect(Collectors.toList());
        boolean removed = this.removeByIds(ids);
        refreshTotalChapters(comicId);
        contentCacheInvalidationService.evictComic(comicId);
        return removed;
    }

    private void refreshTotalChapters(Long comicId) {
        if (comicId == null) {
            return;
        }
        long count = this.lambdaQuery()
                .eq(ComicChapter::getContentId, comicId)
                .count();
        Comic update = new Comic();
        update.setId(comicId);
        update.setTotalChapters((int) count);
        comicMapper.updateById(update);
    }
}
