package com.acgn.controller;

import com.acgn.common.CustomResponse;
import com.acgn.entity.Content;
import com.acgn.entity.ContentStats;
import com.acgn.entity.Novel;
import com.acgn.entity.NovelChapter;
import com.acgn.entity.NovelChapterContent;
import com.acgn.service.content.ContentService;
import com.acgn.service.content.ContentStatsService;
import com.acgn.service.novel.NovelChapterContentService;
import com.acgn.service.novel.NovelChapterService;
import com.acgn.service.novel.NovelImportService;
import com.acgn.service.novel.NovelService;
import com.acgn.service.novel.dto.NovelImportOptions;
import com.acgn.service.novel.dto.NovelImportResult;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import lombok.Data;
import lombok.RequiredArgsConstructor;
import org.springframework.util.CollectionUtils;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/novels")
@RequiredArgsConstructor
public class NovelPortalController {

    private final NovelService novelService;
    private final NovelChapterService chapterService;
    private final NovelChapterContentService chapterContentService;
    private final ContentService contentService;
    private final ContentStatsService statsService;
    private final NovelImportService importService;

    @GetMapping
    public CustomResponse<Page<NovelSummaryResponse>> page(
            @RequestParam(defaultValue = "1") long pageNum,
            @RequestParam(defaultValue = "10") long pageSize,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) Integer status,
            @RequestParam(required = false) String category,
            @RequestParam(required = false) Long minWords,
            @RequestParam(required = false) Long maxWords,
            @RequestParam(required = false) String sortBy) {
        LambdaQueryWrapper<Novel> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(status != null, Novel::getStatus, status)
                .ge(minWords != null, Novel::getWordCount, minWords)
                .le(maxWords != null, Novel::getWordCount, maxWords)
                .like(StringUtils.hasText(category), Novel::getCategory, category);
        if (StringUtils.hasText(keyword)) {
            wrapper.and(w -> w.like(Novel::getTitle, keyword).or().like(Novel::getAuthor, keyword));
        }

        boolean sortByStats = "popular".equalsIgnoreCase(sortBy) || "favorite".equalsIgnoreCase(sortBy);
        if (!sortByStats) {
            if ("word_count".equalsIgnoreCase(sortBy)) {
                wrapper.orderByDesc(Novel::getWordCount);
            } else {
                wrapper.orderByDesc(Novel::getLatestUpdateTime).orderByDesc(Novel::getUpdateTime);
            }
        }

        Page<Novel> page;
        List<Novel> records;
        if (sortByStats) {
            records = novelService.list(wrapper);
            applyStatsSort(records, sortBy);
            page = new Page<>(pageNum, pageSize, records.size());
            int fromIndex = (int) Math.min((pageNum - 1) * pageSize, records.size());
            int toIndex = (int) Math.min(fromIndex + pageSize, records.size());
            records = records.subList(fromIndex, toIndex);
            page.setRecords(records);
        } else {
            page = novelService.page(new Page<>(pageNum, pageSize), wrapper);
            records = page.getRecords();
        }

        Set<Long> ids = records.stream().map(Novel::getId).collect(Collectors.toSet());
        Map<Long, Content> contentMap = fetchContentMap(ids);
        Map<Long, ContentStats> statsMap = fetchStatsMap(ids);
        Page<NovelSummaryResponse> result = page.convert(novel -> toSummary(novel, contentMap.get(novel.getId()), statsMap.get(novel.getId())));
        return CustomResponse.success(result);
    }

    @GetMapping("/{novelId}")
    public CustomResponse<NovelSummaryResponse> detail(@PathVariable Long novelId) {
        Novel novel = requireNovel(novelId);
        Content content = contentService.getById(novelId);
        ContentStats stats = statsService.getById(novelId);
        return CustomResponse.success(toSummary(novel, content, stats));
    }

    @PostMapping
    public CustomResponse<Long> create(@RequestBody NovelSaveRequest request) {
        Novel novel = new Novel();
        applySavePayload(novel, request, true);
        Long id = novelService.createWithContent(novel, request.getTitle(), request.getCoverUrl(), request.getStatus());
        return CustomResponse.success("创建成功", id);
    }

    @PutMapping("/{novelId}")
    public CustomResponse<Boolean> update(@PathVariable Long novelId, @RequestBody NovelSaveRequest request) {
        Novel update = new Novel();
        update.setId(novelId);
        applySavePayload(update, request, false);
        boolean updated = novelService.updateWithContent(update, request.getTitle(), request.getCoverUrl(), request.getStatus());
        return CustomResponse.success("更新成功", updated);
    }

    @DeleteMapping("/{novelId}")
    public CustomResponse<Boolean> delete(@PathVariable Long novelId) {
        boolean removed = novelService.removeAll(novelId);
        return CustomResponse.success("删除成功", removed);
    }

    @GetMapping("/{novelId}/chapters")
    public CustomResponse<List<NovelChapterResponse>> chapters(@PathVariable Long novelId) {
        List<NovelChapter> list = chapterService.listByNovel(novelId);
        list.sort(Comparator.comparing(NovelChapter::getChapterIndex));
        List<NovelChapterResponse> result = list.stream()
                .map(this::toChapterResponse)
                .collect(Collectors.toList());
        return CustomResponse.success(result);
    }

    @GetMapping("/{novelId}/chapters/{chapterId}")
    public CustomResponse<NovelChapterDetailResponse> chapterDetail(@PathVariable Long novelId,
                                                                    @PathVariable Long chapterId) {
        NovelChapter chapter = requireChapter(novelId, chapterId);
        NovelChapterContent content = chapterContentService.findByChapterId(chapterId).orElse(null);
        return CustomResponse.success(toChapterDetail(chapter, content));
    }

    @PostMapping("/{novelId}/chapters")
    public CustomResponse<NovelChapterResponse> createChapter(@PathVariable Long novelId,
                                                              @RequestBody NovelChapterSaveRequest request) {
        requireNovel(novelId);
        NovelChapter chapter = new NovelChapter();
        chapter.setNovelId(novelId);
        applyChapterPayload(chapter, request);
        if (chapter.getChapterIndex() == null || chapter.getChapterIndex() <= 0) {
            int nextIndex = resolveNextChapterIndex(novelId);
            chapter.setChapterIndex(nextIndex);
        }
        chapterService.save(chapter);
        refreshNovelStats(novelId);
        return CustomResponse.success(toChapterResponse(chapter));
    }

    @PutMapping("/{novelId}/chapters/{chapterId}")
    public CustomResponse<NovelChapterResponse> updateChapter(@PathVariable Long novelId,
                                                              @PathVariable Long chapterId,
                                                              @RequestBody NovelChapterSaveRequest request) {
        NovelChapter existing = requireChapter(novelId, chapterId);
        NovelChapter update = new NovelChapter();
        update.setId(existing.getId());
        applyChapterPayload(update, request);
        if (update.getChapterIndex() == null) {
            update.setChapterIndex(existing.getChapterIndex());
        }
        chapterService.updateById(update);
        refreshNovelStats(novelId);
        NovelChapter refreshed = requireChapter(novelId, chapterId);
        return CustomResponse.success(toChapterResponse(refreshed));
    }

    @DeleteMapping("/{novelId}/chapters/{chapterId}")
    public CustomResponse<Boolean> deleteChapter(@PathVariable Long novelId, @PathVariable Long chapterId) {
        requireChapter(novelId, chapterId);
        boolean removed = chapterService.removeById(chapterId);
        refreshNovelStats(novelId);
        return CustomResponse.success(removed);
    }

    @PostMapping("/{novelId}/chapters/reorder")
    public CustomResponse<Boolean> reorder(@PathVariable Long novelId, @RequestBody ChapterReorderRequest request) {
        List<Long> orderedIds = request != null ? request.getOrderedChapterIds() : null;
        if (CollectionUtils.isEmpty(orderedIds) && request != null && request.getChapterIds() != null) {
            orderedIds = request.getChapterIds();
        }
        boolean result = chapterService.reorderChapters(novelId, orderedIds == null ? Collections.emptyList() : orderedIds);
        refreshNovelStats(novelId);
        return CustomResponse.success(result);
    }

    @PostMapping("/{novelId}/chapters/import")
    public CustomResponse<NovelImportResult> importNovel(@PathVariable Long novelId,
                                                         @RequestParam("file") MultipartFile file,
                                                         @RequestParam(value = "strategy", required = false) String strategy,
                                                         @RequestParam(value = "regex", required = false) String regex,
                                                         @RequestParam(value = "mode", required = false) String mode,
                                                         @RequestParam(value = "startIndex", required = false) Integer startIndex,
                                                         @RequestParam(value = "isVip", required = false) Boolean isVip) {
        NovelImportOptions options = new NovelImportOptions();
        options.setNovelId(novelId);
        if ("regex".equalsIgnoreCase(strategy)) {
            options.setSplitStrategy(NovelImportOptions.SplitStrategy.REGEX);
        }
        if (StringUtils.hasText(regex)) {
            options.setChapterPattern(regex);
        }
        if ("reset".equalsIgnoreCase(mode) || "clear".equalsIgnoreCase(mode)) {
            options.setImportMode(NovelImportOptions.ImportMode.CLEAR_AND_IMPORT);
        } else if ("replace".equalsIgnoreCase(mode)) {
            options.setImportMode(NovelImportOptions.ImportMode.REPLACE_SAME_INDEX);
        }
        if (startIndex != null && startIndex > 0) {
            options.setContinueIndex(false);
            options.setStartIndex(startIndex);
        }
        if (isVip != null) {
            options.setVip(isVip);
        }
        NovelImportResult result = importService.importFromFile(file, options);
        return CustomResponse.success("导入完成", result);
    }

    private Novel requireNovel(Long novelId) {
        Novel novel = novelService.getById(novelId);
        if (novel == null) {
            throw new IllegalArgumentException("小说不存在");
        }
        return novel;
    }

    private NovelChapter requireChapter(Long novelId, Long chapterId) {
        NovelChapter chapter = chapterService.getById(chapterId);
        if (chapter == null || !Objects.equals(chapter.getNovelId(), novelId)) {
            throw new IllegalArgumentException("章节不存在");
        }
        return chapter;
    }

    private int resolveNextChapterIndex(Long novelId) {
        return chapterService.listByNovel(novelId).stream()
                .map(NovelChapter::getChapterIndex)
                .filter(Objects::nonNull)
                .max(Integer::compareTo)
                .orElse(0) + 1;
    }

    private void applySavePayload(Novel novel, NovelSaveRequest request, boolean allowBlankTitle) {
        if (request == null) {
            return;
        }
        if (StringUtils.hasText(request.getTitle()) || allowBlankTitle) {
            novel.setTitle(request.getTitle());
        }
        if (request.getAuthor() != null) {
            novel.setAuthor(request.getAuthor());
        }
        if (request.getStatus() != null) {
            novel.setStatus(request.getStatus());
        }
        if (request.getCategories() != null) {
            novel.setCategory(joinValues(request.getCategories()));
        }
        if (request.getTags() != null) {
            novel.setTags(joinValues(request.getTags()));
        }
        if (request.getDescription() != null) {
            novel.setDescription(request.getDescription());
        }
    }

    private void applyChapterPayload(NovelChapter chapter, NovelChapterSaveRequest request) {
        if (request == null) {
            return;
        }
        if (StringUtils.hasText(request.getTitle())) {
            chapter.setTitle(request.getTitle());
        }
        if (request.getIsVip() != null) {
            chapter.setIsVip(request.getIsVip() ? 1 : 0);
        }
        if (request.getWordCount() != null) {
            chapter.setWordCount(request.getWordCount());
        }
        if (StringUtils.hasText(request.getPublishTime())) {
            chapter.setPublishTime(LocalDateTime.parse(request.getPublishTime(),
                    java.time.format.DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")));
        }
        if (request.getChapterIndex() != null) {
            chapter.setChapterIndex(request.getChapterIndex());
        }
    }

    private void applyStatsSort(List<Novel> list, String sortBy) {
        if (CollectionUtils.isEmpty(list)) {
            return;
        }
        Map<Long, ContentStats> statsMap = fetchStatsMap(list.stream().map(Novel::getId).collect(Collectors.toSet()));
        Comparator<Novel> comparator = Comparator.comparingLong(n -> {
            ContentStats stats = statsMap.get(n.getId());
            if (stats == null) {
                return 0L;
            }
            if ("favorite".equalsIgnoreCase(sortBy)) {
                return stats.getCollectCount() != null ? stats.getCollectCount() : 0L;
            }
            return stats.getViewCount() != null ? stats.getViewCount() : 0L;
        }).reversed();
        list.sort(comparator);
    }

    private Map<Long, Content> fetchContentMap(Set<Long> ids) {
        if (CollectionUtils.isEmpty(ids)) {
            return Collections.emptyMap();
        }
        return contentService.listByIds(ids).stream()
                .collect(Collectors.toMap(Content::getId, Function.identity()));
    }

    private void refreshNovelStats(Long novelId) {
        List<NovelChapter> all = chapterService.listByNovel(novelId);
        long totalWords = all.stream()
                .map(NovelChapter::getWordCount)
                .filter(Objects::nonNull)
                .mapToLong(Long::longValue)
                .sum();
        Novel update = new Novel();
        update.setId(novelId);
        update.setWordCount(totalWords);
        update.setTotalChapters(all.size());
        if (!all.isEmpty()) {
            NovelChapter last = all.get(all.size() - 1);
            update.setLatestChapterId(last.getId());
            update.setLatestChapterTitle(last.getTitle());
            update.setLatestUpdateTime(LocalDateTime.now());
        } else {
            update.setLatestChapterId(null);
            update.setLatestChapterTitle(null);
            update.setLatestUpdateTime(null);
        }
        novelService.updateById(update);
    }

    private Map<Long, ContentStats> fetchStatsMap(Set<Long> ids) {
        if (CollectionUtils.isEmpty(ids)) {
            return Collections.emptyMap();
        }
        return statsService.listByIds(ids).stream()
                .collect(Collectors.toMap(ContentStats::getContentId, Function.identity()));
    }

    private NovelSummaryResponse toSummary(Novel novel, Content content, ContentStats stats) {
        NovelSummaryResponse response = new NovelSummaryResponse();
        response.setId(novel.getId());
        response.setTitle(content != null && StringUtils.hasText(content.getTitle()) ? content.getTitle() : novel.getTitle());
        response.setAuthor(novel.getAuthor());
        response.setStatus(novel.getStatus());
        response.setCoverUrl(content != null ? content.getCoverUrl() : null);
        response.setCategory(novel.getCategory());
        response.setCategories(splitValues(novel.getCategory()));
        response.setTags(splitValues(novel.getTags()));
        response.setDescription(novel.getDescription());
        response.setTotalChapters(novel.getTotalChapters());
        response.setWordCount(novel.getWordCount());
        response.setLatestChapterId(novel.getLatestChapterId());
        response.setLatestChapterTitle(novel.getLatestChapterTitle());
        response.setLatestUpdateTime(novel.getLatestUpdateTime());
        response.setCreateTime(novel.getCreateTime());
        response.setUpdateTime(novel.getUpdateTime());
        if (stats != null) {
            response.setViewCount(stats.getViewCount());
            response.setLikeCount(stats.getLikeCount());
            response.setCollectCount(stats.getCollectCount());
        }
        return response;
    }

    private NovelChapterResponse toChapterResponse(NovelChapter chapter) {
        NovelChapterResponse response = new NovelChapterResponse();
        response.setId(chapter.getId());
        response.setNovelId(chapter.getNovelId());
        response.setTitle(chapter.getTitle());
        response.setChapterIndex(chapter.getChapterIndex());
        response.setIsVip(chapter.getIsVip() != null && chapter.getIsVip() == 1);
        response.setWordCount(chapter.getWordCount());
        response.setPublishTime(chapter.getPublishTime());
        return response;
    }

    private NovelChapterDetailResponse toChapterDetail(NovelChapter chapter, NovelChapterContent content) {
        NovelChapterDetailResponse response = new NovelChapterDetailResponse();
        response.setId(chapter.getId());
        response.setNovelId(chapter.getNovelId());
        response.setTitle(chapter.getTitle());
        response.setChapterIndex(chapter.getChapterIndex());
        response.setIsVip(chapter.getIsVip() != null && chapter.getIsVip() == 1);
        response.setWordCount(chapter.getWordCount());
        response.setPublishTime(chapter.getPublishTime());
        response.setContentText(content != null ? content.getContentText() : "");
        return response;
    }

    private List<String> splitValues(String value) {
        if (!StringUtils.hasText(value)) {
            return Collections.emptyList();
        }
        String[] parts = value.split(",");
        List<String> result = new ArrayList<>();
        for (String part : parts) {
            String trimmed = part.trim();
            if (!trimmed.isEmpty()) {
                result.add(trimmed);
            }
        }
        return result;
    }

    private String joinValues(List<String> values) {
        if (CollectionUtils.isEmpty(values)) {
            return null;
        }
        return values.stream()
                .filter(StringUtils::hasText)
                .map(String::trim)
                .collect(Collectors.joining(","));
    }

    @Data
    public static class NovelSaveRequest {
        private String title;
        private String author;
        private Integer status;
        private List<String> categories;
        private List<String> tags;
        private String description;
        private String coverUrl;
    }

    @Data
    public static class NovelSummaryResponse {
        private Long id;
        private String title;
        private String author;
        private Integer status;
        private String coverUrl;
        private String category;
        private List<String> categories;
        private List<String> tags;
        private String description;
        private Integer totalChapters;
        private Long wordCount;
        private Long latestChapterId;
        private String latestChapterTitle;
        private LocalDateTime latestUpdateTime;
        private LocalDateTime createTime;
        private LocalDateTime updateTime;
        private Long viewCount;
        private Long likeCount;
        private Long collectCount;
    }

    @Data
    @Data
    public static class NovelChapterSaveRequest {
        private String title;
        private Integer chapterIndex;
        private Boolean isVip;
        private Long wordCount;
        private String publishTime;
    }

    @Data
    public static class NovelChapterResponse {
        private Long id;
        private Long novelId;
        private String title;
        private Integer chapterIndex;
        private boolean isVip;
        private Long wordCount;
        private LocalDateTime publishTime;
    }

    @Data
    public static class NovelChapterDetailResponse {
        private Long id;
        private Long novelId;
        private String title;
        private Integer chapterIndex;
        private boolean isVip;
        private Long wordCount;
        private LocalDateTime publishTime;
        private String contentText;
    }

    @Data
    public static class ChapterReorderRequest {
        private List<Long> orderedChapterIds;
        private List<Long> chapterIds;
    }
}
