package com.acgn.service.impl.comic;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.acgn.entity.ComicChapter;
import com.acgn.entity.ComicPage;
import com.acgn.mapper.ComicChapterMapper;
import com.acgn.mapper.ComicPageMapper;
import com.acgn.service.comic.ComicPageService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.CollectionUtils;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class ComicPageServiceImpl extends ServiceImpl<ComicPageMapper, ComicPage> implements ComicPageService {

    private final ComicChapterMapper chapterMapper;

    @Override
    @Transactional
    public ComicPage addPage(ComicPage page) {
        if (page == null || page.getChapterId() == null) {
            throw new IllegalArgumentException("缺少章节ID");
        }
        long count = this.lambdaQuery()
                .eq(ComicPage::getChapterId, page.getChapterId())
                .count();
        page.setPageNo((int) count + 1);
        this.save(page);
        updatePageCount(page.getChapterId());
        return page;
    }

    @Override
    @Transactional
    public boolean removePage(Long pageId) {
        if (pageId == null) {
            throw new IllegalArgumentException("缺少页面ID");
        }
        ComicPage existing = this.getById(pageId);
        if (existing == null) {
            return false;
        }
        boolean removed = this.removeById(pageId);
        resequencePages(existing.getChapterId());
        return removed;
    }

    @Override
    @Transactional
    public boolean removeByChapter(Long chapterId) {
        if (chapterId == null) {
            throw new IllegalArgumentException("缺少章节ID");
        }
        boolean removed = this.remove(new LambdaQueryWrapper<ComicPage>()
                .eq(ComicPage::getChapterId, chapterId));
        updatePageCount(chapterId);
        return removed;
    }

    @Override
    @Transactional
    public boolean reorderPages(Long chapterId, List<Long> orderedPageIds) {
        if (chapterId == null) {
            throw new IllegalArgumentException("缺少章节ID");
        }
        if (CollectionUtils.isEmpty(orderedPageIds)) {
            return false;
        }
        List<ComicPage> pages = this.lambdaQuery()
                .eq(ComicPage::getChapterId, chapterId)
                .list();
        if (CollectionUtils.isEmpty(pages)) {
            return false;
        }
        Map<Long, ComicPage> pageMap = pages.stream()
                .collect(Collectors.toMap(ComicPage::getId, Function.identity()));
        List<ComicPage> updates = new ArrayList<>();
        int order = 1;
        for (Long pageId : orderedPageIds) {
            ComicPage page = pageMap.remove(pageId);
            if (page != null && (page.getPageNo() == null || !page.getPageNo().equals(order))) {
                ComicPage update = new ComicPage();
                update.setId(pageId);
                update.setPageNo(order);
                updates.add(update);
            }
            if (page != null) {
                order++;
            }
        }
        if (!pageMap.isEmpty()) {
            List<ComicPage> remain = pageMap.values().stream()
                    .sorted(Comparator.comparing(ComicPage::getPageNo, Comparator.nullsLast(Integer::compareTo)))
                    .collect(Collectors.toList());
            for (ComicPage page : remain) {
                ComicPage update = new ComicPage();
                update.setId(page.getId());
                update.setPageNo(order++);
                updates.add(update);
            }
        }
        if (!updates.isEmpty()) {
            this.updateBatchById(updates);
        }
        updatePageCount(chapterId);
        return true;
    }

    @Override
    @Transactional
    public boolean replacePages(Long chapterId, List<ComicPage> pages) {
        if (chapterId == null) {
            throw new IllegalArgumentException("缺少章节ID");
        }
        this.removeByChapter(chapterId);
        if (CollectionUtils.isEmpty(pages)) {
            updatePageCount(chapterId);
            return true;
        }
        int order = 1;
        for (ComicPage page : pages) {
            page.setChapterId(chapterId);
            page.setPageNo(order++);
        }
        this.saveBatch(pages);
        updatePageCount(chapterId);
        return true;
    }

    private void resequencePages(Long chapterId) {
        if (chapterId == null) {
            return;
        }
        List<ComicPage> pages = this.lambdaQuery()
                .eq(ComicPage::getChapterId, chapterId)
                .orderByAsc(ComicPage::getPageNo)
                .list();
        if (CollectionUtils.isEmpty(pages)) {
            updatePageCount(chapterId);
            return;
        }
        List<ComicPage> updates = new ArrayList<>();
        int order = 1;
        for (ComicPage page : pages) {
            if (page.getPageNo() == null || page.getPageNo() != order) {
                ComicPage update = new ComicPage();
                update.setId(page.getId());
                update.setPageNo(order);
                updates.add(update);
            }
            order++;
        }
        if (!updates.isEmpty()) {
            this.updateBatchById(updates);
        }
        updatePageCount(chapterId);
    }

    private void updatePageCount(Long chapterId) {
        if (chapterId == null) {
            return;
        }
        long count = this.lambdaQuery()
                .eq(ComicPage::getChapterId, chapterId)
                .count();
        ComicChapter update = new ComicChapter();
        update.setId(chapterId);
        update.setPageCount((int) count);
        chapterMapper.updateById(update);
    }
}