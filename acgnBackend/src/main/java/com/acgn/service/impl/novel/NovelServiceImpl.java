package com.acgn.service.impl.novel;

import com.acgn.common.ContentType;
import com.acgn.entity.Content;
import com.acgn.entity.ContentStats;
import com.acgn.entity.Novel;
import com.acgn.mapper.NovelMapper;
import com.acgn.service.content.ContentService;
import com.acgn.service.content.ContentStatsService;
import com.acgn.service.novel.NovelChapterContentService;
import com.acgn.service.novel.NovelChapterService;
import com.acgn.service.novel.NovelService;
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
    public Page<Novel> pageQuery(Page<Novel> page, String keyword, String title, String author, Integer status, String category) {
        return pageQuery(page, keyword, title, author, category, status, null);
    }

    @Override
    public Page<Novel> pageQuery(Page<Novel> page, String keyword, String title, String author, String category, Integer status, String sort) {
        String keywordValue = keyword == null ? null : keyword.trim();
        String titleValue = title == null ? null : title.trim();
        String authorValue = author == null ? null : author.trim();
        String categoryValue = category == null ? null : category.trim();
        String sortValue = sort == null ? null : sort.trim();
        LambdaQueryWrapper<Novel> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(status != null, Novel::getStatus, status)
                .eq(StringUtils.hasText(categoryValue), Novel::getCategory, categoryValue);
        if (StringUtils.hasText(keywordValue)) {
            wrapper.and(query -> query
                    .like(Novel::getTitle, keywordValue)
                    .or()
                    .like(Novel::getAuthor, keywordValue));
        } else {
            wrapper.like(StringUtils.hasText(titleValue), Novel::getTitle, titleValue)
                    .like(StringUtils.hasText(authorValue), Novel::getAuthor, authorValue);
        }
        if (StringUtils.hasText(sortValue)) {
            switch (sortValue) {
                case "new":
                    wrapper.orderByDesc(Novel::getCreateTime);
                    break;
                case "word_count":
                    wrapper.orderByDesc(Novel::getWordCount);
                    break;
                case "hot":
                    wrapper.orderByDesc(Novel::getUpdateTime);
                    break;
                case "latest":
                default:
                    wrapper.orderByDesc(Novel::getLatestUpdateTime);
                    break;
            }
        } else {
            wrapper.orderByDesc(Novel::getLatestUpdateTime);
        }
        return this.page(page, wrapper);
    }

    @Override
    @Transactional
    public boolean removeAll(Long id) {
        if (id == null) {
            throw new IllegalArgumentException("缺少小说ID");
        }
        List<Long> chapterIds = chapterService.listByNovel(id).stream()
                .map(com.acgn.entity.NovelChapter::getId)
                .collect(Collectors.toList());
        if (!chapterIds.isEmpty()) {
            contentServiceHelper.removeByChapterIds(chapterIds);
        }
        chapterService.removeByNovelId(id);

        statsService.remove(new LambdaQueryWrapper<ContentStats>()
                .eq(ContentStats::getContentId, id));
        contentService.removeByIdForce(id);
        return this.removeById(id);
    }
}
