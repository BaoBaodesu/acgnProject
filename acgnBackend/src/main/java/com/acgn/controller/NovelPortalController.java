package com.acgn.controller;

import com.acgn.common.ContentType;
import com.acgn.common.CustomResponse;
import com.acgn.common.enums.NovelStatusEnum;
import com.acgn.entity.Content;
import com.acgn.entity.ContentStats;
import com.acgn.entity.Novel;
import com.acgn.entity.NovelChapter;
import com.acgn.entity.NovelChapterContent;
import com.acgn.entity.Tag;
import com.acgn.service.content.ContentService;
import com.acgn.service.content.ContentStatsService;
import com.acgn.service.novel.NovelChapterContentService;
import com.acgn.service.novel.NovelChapterService;
import com.acgn.service.novel.NovelService;
import com.acgn.service.tag.ContentTagService;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import lombok.Data;
import lombok.RequiredArgsConstructor;
import org.springframework.util.CollectionUtils;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.Collections;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/portal/novels")
@RequiredArgsConstructor
public class NovelPortalController {

    private final NovelService novelService;
    private final NovelChapterService chapterService;
    private final NovelChapterContentService chapterContentService;
    private final ContentService contentService;
    private final ContentStatsService contentStatsService;
    private final ContentTagService contentTagService;

    @GetMapping("/page")
    public CustomResponse<IPage<NovelSummaryResponse>> page(@RequestParam(value = "page", required = false) Long page,
                                                            @RequestParam(value = "pageNum", required = false) Long pageNum,
                                                            @RequestParam(value = "pageSize", defaultValue = "10") long pageSize,
                                                            @RequestParam(required = false) String keyword,
                                                            @RequestParam(required = false) String title,
                                                            @RequestParam(required = false) String author,
                                                            @RequestParam(required = false) String category,
                                                            @RequestParam(required = false) String sort,
                                                            @RequestParam(required = false) Integer status) {
        long pageIndex = resolvePage(page, pageNum);
        Page<Novel> pageResult = novelService.pageQueryVisible(new Page<>(pageIndex, pageSize),
                keyword, title, author, category, status, sort);
        List<Long> contentIds = pageResult.getRecords().stream()
                .map(Novel::getId)
                .collect(Collectors.toList());
        List<Content> contents = contentIds.isEmpty() ? Collections.emptyList() : contentService.listByIds(contentIds);
        List<ContentStats> statsList = contentIds.isEmpty() ? Collections.emptyList() : contentStatsService.listByIds(contentIds);
        IPage<NovelSummaryResponse> result = pageResult.convert(novel -> toSummary(novel, contents, statsList));
        return CustomResponse.success(result);
    }

    @GetMapping
    public CustomResponse<IPage<NovelSummaryResponse>> pageByPath(@RequestParam(value = "page", required = false) Long page,
                                                                  @RequestParam(value = "pageNum", required = false) Long pageNum,
                                                                  @RequestParam(value = "pageSize", defaultValue = "10") long pageSize,
                                                                  @RequestParam(required = false) String keyword,
                                                                  @RequestParam(required = false) String title,
                                                                  @RequestParam(required = false) String author,
                                                                  @RequestParam(required = false) String category,
                                                                  @RequestParam(required = false) String sort,
                                                                  @RequestParam(required = false) Integer status) {
        return page(page, pageNum, pageSize, keyword, title, author, category, sort, status);
    }

    @GetMapping("/{id:\\d+}")
    public CustomResponse<NovelDetailResponse> detail(@PathVariable Long id) {
        if (id == null) {
            return CustomResponse.error("缺少小说ID");
        }
        Novel novel = novelService.getById(id);
        if (novel == null) {
            return CustomResponse.error("小说不存在");
        }
        if (isOffShelf(novel)) {
            return CustomResponse.error("小说已下架");
        }
        Content content = contentService.getById(id);
        ContentStats stats = contentStatsService.getById(id);
        List<Tag> tags = contentTagService.listTags(id, ContentType.NOVEL.getCode());
        return CustomResponse.success(toDetail(novel, content, stats, tags));
    }

    @GetMapping("/{id:\\d+}/chapters")
    public CustomResponse<List<NovelChapter>> chapters(@PathVariable Long id) {
        if (id == null) {
            return CustomResponse.error("缺少小说ID");
        }
        Novel novel = novelService.getById(id);
        if (novel == null) {
            return CustomResponse.error("小说不存在");
        }
        if (isOffShelf(novel)) {
            return CustomResponse.error("小说已下架");
        }
        return CustomResponse.success(chapterService.listByNovel(id));
    }

    @GetMapping("/chapters/{chapterId:\\d+}/content")
    public CustomResponse<NovelChapterContentResponse> chapterContent(@PathVariable Long chapterId) {
        if (chapterId == null) {
            return CustomResponse.error("缺少章节信息");
        }
        Optional<NovelChapterContent> content = chapterContentService.findByChapterId(chapterId);
        NovelChapterContentResponse response = new NovelChapterContentResponse();
        response.setChapterId(chapterId);
        response.setContentText(content.map(NovelChapterContent::getContentText).orElse(""));
        return CustomResponse.success(response);
    }

    private NovelSummaryResponse toSummary(Novel novel, List<Content> contents, List<ContentStats> statsList) {
        NovelSummaryResponse summary = new NovelSummaryResponse();
        summary.setId(novel.getId());
        summary.setTitle(novel.getTitle());
        summary.setAuthor(novel.getAuthor());
        summary.setStatus(novel.getStatus());
        summary.setWordCount(novel.getWordCount());
        summary.setTotalChapters(novel.getTotalChapters());
        summary.setLatestChapterTitle(novel.getLatestChapterTitle());
        summary.setLatestChapterId(novel.getLatestChapterId());
        summary.setLatestUpdateTime(novel.getLatestUpdateTime());
        summary.setCategory(novel.getCategory());
        if (!CollectionUtils.isEmpty(contents)) {
            contents.stream()
                    .filter(content -> content.getId().equals(novel.getId()))
                    .findFirst()
                    .ifPresent(content -> {
                        summary.setCoverUrl(content.getCoverUrl());
                        if (summary.getTitle() == null) {
                            summary.setTitle(content.getTitle());
                        }
                    });
        }
        if (!CollectionUtils.isEmpty(statsList)) {
            statsList.stream()
                    .filter(stats -> stats.getContentId().equals(novel.getId()))
                    .findFirst()
                    .ifPresent(stats -> {
                        summary.setViewCount(stats.getViewCount());
                        summary.setLikeCount(stats.getLikeCount());
                        summary.setFavoriteCount(stats.getCollectCount());
                    });
        }
        return summary;
    }

    private NovelDetailResponse toDetail(Novel novel, Content content, ContentStats stats, List<Tag> tags) {
        NovelDetailResponse detail = new NovelDetailResponse();
        detail.setId(novel.getId());
        detail.setTitle(novel.getTitle());
        detail.setAuthor(novel.getAuthor());
        detail.setStatus(novel.getStatus());
        detail.setWordCount(novel.getWordCount());
        detail.setTotalChapters(novel.getTotalChapters());
        detail.setLatestChapterTitle(novel.getLatestChapterTitle());
        detail.setLatestChapterId(novel.getLatestChapterId());
        detail.setLatestUpdateTime(novel.getLatestUpdateTime());
        detail.setCategory(novel.getCategory());
        detail.setCreateTime(novel.getCreateTime());
        detail.setUpdateTime(novel.getUpdateTime());
        if (content != null) {
            detail.setCoverUrl(content.getCoverUrl());
            if (detail.getTitle() == null) {
                detail.setTitle(content.getTitle());
            }
        }
        if (stats != null) {
            detail.setViewCount(stats.getViewCount());
            detail.setLikeCount(stats.getLikeCount());
            detail.setFavoriteCount(stats.getCollectCount());
        }
        if (tags == null) {
            detail.setTags(Collections.emptyList());
        } else {
            detail.setTags(tags.stream().map(Tag::getName).collect(Collectors.toList()));
        }
        return detail;
    }

    private boolean isOffShelf(Novel novel) {
        return novel != null
                && novel.getStatus() != null
                && novel.getStatus() == NovelStatusEnum.OFF_SHELF.getCode();
    }

    @Data
    public static class NovelSummaryResponse {
        private Long id;
        private String title;
        private String author;
        private String coverUrl;
        private Integer status;
        private Long wordCount;
        private Integer totalChapters;
        private String latestChapterTitle;
        private Long latestChapterId;
        private java.time.LocalDateTime latestUpdateTime;
        private String category;
        private Long viewCount;
        private Long likeCount;
        private Long favoriteCount;
    }

    @Data
    public static class NovelDetailResponse {
        private Long id;
        private String title;
        private String author;
        private String coverUrl;
        private Integer status;
        private Long wordCount;
        private Integer totalChapters;
        private String latestChapterTitle;
        private Long latestChapterId;
        private java.time.LocalDateTime latestUpdateTime;
        private String category;
        private Long viewCount;
        private Long likeCount;
        private Long favoriteCount;
        private java.time.LocalDateTime createTime;
        private java.time.LocalDateTime updateTime;
        private List<String> tags;
    }

    @Data
    public static class NovelChapterContentResponse {
        private Long chapterId;
        private String contentText;
    }

    private long resolvePage(Long page, Long pageNum) {
        if (page != null && page > 0) {
            return page;
        }
        if (pageNum != null && pageNum > 0) {
            return pageNum;
        }
        return 1L;
    }
}
