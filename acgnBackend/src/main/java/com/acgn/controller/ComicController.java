package com.acgn.controller;

import com.acgn.common.ContentType;
import com.acgn.common.CustomResponse;
import com.acgn.dto.schedule.WeeklyScheduleRequest;
import com.acgn.entity.Comic;
import com.acgn.entity.ComicChapter;
import com.acgn.entity.ComicPage;
import com.acgn.entity.Content;
import com.acgn.entity.ContentWeeklySchedule;
import com.acgn.entity.Tag;
import com.acgn.service.cache.PortalCacheKey;
import com.acgn.service.cache.PortalCacheService;
import com.acgn.service.comic.ComicChapterService;
import com.acgn.service.comic.ComicPageService;
import com.acgn.service.notify.ComicUpdateNotifyService;
import com.acgn.service.notify.ContentUpdateNotifyService;
import com.acgn.service.comic.ComicService;
import com.acgn.service.content.ContentService;
import com.acgn.service.schedule.ContentWeeklyScheduleService;
import com.acgn.service.storage.StorageService;
import com.acgn.service.tag.ContentTagService;
import com.acgn.service.storage.dto.ComicArchiveResult;
import com.acgn.service.storage.dto.ComicPageInfo;
import com.acgn.service.storage.dto.UploadStatus;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.MediaType;
import org.springframework.util.CollectionUtils;
import org.springframework.util.StringUtils;
import org.springframework.validation.annotation.Validated;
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

import javax.validation.Valid;
import javax.validation.constraints.AssertTrue;
import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotEmpty;
import javax.validation.constraints.NotNull;
import java.io.IOException;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.NoSuchElementException;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;
import java.util.function.Function;
import java.util.stream.Collectors;

@Slf4j
@RestController
@RequestMapping("/comics")
@RequiredArgsConstructor
@Validated
@io.swagger.v3.oas.annotations.tags.Tag(name = "ComicManagement", description = "漫画管理端接口")
public class ComicController {

    private static final List<String> SUPPORTED_ARCHIVE_EXT =
            java.util.Arrays.asList("zip", "cbz", "rar", "cbr", "7z", "cb7");
    private static final Duration COMIC_DETAIL_CACHE_TTL = Duration.ofSeconds(300);
    private static final Duration NEGATIVE_CACHE_TTL = Duration.ofSeconds(30);

    private final ComicService comicService;
    private final ComicChapterService chapterService;
    private final ComicPageService pageService;
    private final ContentService contentService;
    private final StorageService storageService;
    private final ContentUpdateNotifyService contentUpdateNotifyService;
    private final ComicUpdateNotifyService comicUpdateNotifyService;
    private final ContentTagService contentTagService;
    private final ContentWeeklyScheduleService scheduleService;
    private final PortalCacheService portalCacheService;

    private final ConcurrentMap<String, UploadTask> uploadTasks = new ConcurrentHashMap<>();

    @Operation(summary = "创建漫画")
    @PostMapping
    public CustomResponse<ComicDetailResponse> createComic(@Valid @RequestBody CreateComicRequest request) {
        Comic comic = new Comic();
        comic.setSourceType(request.getSourceType());
        comic.setSeriesType(request.getSeriesType());
        comic.setTotalChapters(request.getTotalChapters());
        comic.setStatus(request.getStatus());
        comic.setSummary(request.getSummary());
        applyReadingSettings(comic, request.getReadingMode(), request.getPageTurnDirection());
        comic.setPageDisplayMode(request.getPageDisplayMode());
        Long comicId = comicService.createWithContent(
            comic,
            request.getContentId(),
            request.getTitle(),
            request.getCoverUrl(),
            request.getStatus(),
            toTagEntities(request.getTags())
        );
        return CustomResponse.success("创建成功", buildComicDetail(comicId));
    }

    @Operation(summary = "更新漫画")
    @PutMapping("/{comicId}")
    public CustomResponse<ComicDetailResponse> updateComic(@PathVariable Long comicId,
                                                           @Valid @RequestBody UpdateComicRequest request) {
        Comic update = new Comic();
        update.setId(comicId);
        if (request.getSourceType() != null) {
            update.setSourceType(request.getSourceType());
        }
        if (request.getSeriesType() != null) {
            update.setSeriesType(request.getSeriesType());
        }
        if (request.getTotalChapters() != null) {
            update.setTotalChapters(request.getTotalChapters());
        }
        if (request.getSummary() != null) {
            update.setSummary(request.getSummary());
        }
        applyReadingSettings(update, request.getReadingMode(), request.getPageTurnDirection());
        if (request.getPageDisplayMode() != null) {
            update.setPageDisplayMode(request.getPageDisplayMode());
        }
        if (request.getStatus() != null) {
            update.setStatus(request.getStatus());
        }
        boolean success = comicService.updateWithContent(
            update,
            null,
            request.getTitle(),
            request.getCoverUrl(),
            request.getStatus(),
            toTagEntities(request.getTags())
        );
        if (!success) {
            throw new IllegalArgumentException("漫画更新失败");
        }
        return CustomResponse.success("更新成功", buildComicDetail(comicId));
    }

    @Operation(summary = "获取漫画每周更新表")
    @GetMapping("/{comicId:\\d+}/weekly-schedule")
    public CustomResponse<List<ContentWeeklySchedule>> getWeeklySchedule(@PathVariable Long comicId) {
        return CustomResponse.success(scheduleService.listByContentId(comicId));
    }

    @Operation(summary = "更新漫画每周更新表")
    @PutMapping("/{comicId:\\d+}/weekly-schedule")
    public CustomResponse<Boolean> saveWeeklySchedule(@PathVariable Long comicId,
                                                      @RequestBody WeeklyScheduleRequest request) {
        if (!contentService.isTypeIn(comicId, ContentType.COMIC)) {
            return CustomResponse.error("漫画不存在");
        }
        boolean result = scheduleService.replaceSchedules(comicId, request == null ? null : request.getItems());
        return CustomResponse.success(result);
    }

    @Operation(summary = "获取漫画详情")
    @GetMapping("/{comicId}")
    public CustomResponse<ComicDetailResponse> getComic(@PathVariable Long comicId) {
        ComicDetailResponse cached = portalCacheService.getOrLoad(
                PortalCacheKey.comicDetail(comicId),
                COMIC_DETAIL_CACHE_TTL,
                NEGATIVE_CACHE_TTL,
                ComicDetailResponse.class,
                () -> buildComicDetailSafely(comicId)
        );
        if (cached == null) {
            return CustomResponse.error("漫画不存在");
        }
        return CustomResponse.success(cached);
    }

    private ComicDetailResponse buildComicDetailSafely(Long comicId) {
        try {
            return buildComicDetail(comicId);
        } catch (NoSuchElementException ex) {
            return null;
        }
    }

    @Operation(summary = "分页查询漫画")
    @GetMapping
    public CustomResponse<IPage<ComicSummaryResponse>> pageComics(
            @RequestParam(defaultValue = "1") long pageNum,
            @RequestParam(defaultValue = "10") long pageSize,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) Integer status,
            @RequestParam(required = false) Integer sourceType,
            @RequestParam(required = false) Integer seriesType) {
        Page<Comic> page = comicService.pageQuery(new Page<>(pageNum, pageSize), keyword, status, sourceType, seriesType);
        Set<Long> contentIds = page.getRecords().stream().map(Comic::getId).collect(Collectors.toSet());
        Map<Long, Content> contentMap = contentIds.isEmpty()
                ? Collections.emptyMap()
                : contentService.listByIds(contentIds).stream()
                .collect(Collectors.toMap(Content::getId, Function.identity()));
        IPage<ComicSummaryResponse> result = page.convert(comic -> toSummary(comic, contentMap.get(comic.getId())));
        return CustomResponse.success(result);
    }

    @Operation(summary = "删除漫画")
    @DeleteMapping("/{comicId}")
    public CustomResponse<Boolean> deleteComic(@PathVariable Long comicId) {
        List<ComicChapter> chapters = chapterService.lambdaQuery()
                .eq(ComicChapter::getContentId, comicId)
                .list();
        for (ComicChapter chapter : chapters) {
            try {
                storageService.deleteComicAssets(comicId, chapter.getChapterNo(), chapter.getId());
            } catch (IOException ex) {
                log.warn("删除章节目录失败: comicId={}, chapterId={}", comicId, chapter.getId(), ex);
            }
        }
        boolean removed = comicService.removeAll(comicId);
        uploadTasks.values().removeIf(task -> Objects.equals(task.getComicId(), comicId));
        return CustomResponse.success("删除成功", removed);
    }

    @Operation(summary = "创建章节")
    @PostMapping("/{comicId}/chapters")
    public CustomResponse<ChapterResponse> createChapter(@PathVariable Long comicId,
                                                         @Valid @RequestBody CreateChapterRequest request) {
        Comic comic = requireComic(comicId);
        ComicChapter chapter = new ComicChapter();
        chapter.setContentId(comic.getId());
        chapter.setChapterNo(request.getChapterNo());
        chapter.setTitle(request.getTitle());
        if (request.getScheduledPublishTime() != null) {
            chapter.setStatus(0);
            chapter.setScheduledPublishTime(request.getScheduledPublishTime());
            chapter.setNotified(0);
        } else {
            chapter.setStatus(Optional.ofNullable(request.getStatus()).orElse(1));
        }
        chapter.setPublishTime(request.getPublishTime());
        chapter.setPageCount(request.getPageCount());
        ComicChapter created = chapterService.createChapter(chapter);
        if (created.getStatus() != null && created.getStatus() == 1) {
            comicUpdateNotifyService.notifyChapterPublished(created.getContentId(), created.getChapterNo(), created.getTitle());
            java.util.Map<String, Object> extra = new java.util.LinkedHashMap<String, Object>();
            extra.put("chapterNo", created.getChapterNo());
            extra.put("chapterTitle", created.getTitle());
            contentUpdateNotifyService.notifyContentUpdated(
                    ContentType.COMIC.getCode(),
                    comicId,
                    "CH_" + created.getId(),
                    "第" + created.getChapterNo() + "话",
                    "/comic/" + comicId + "?chapterId=" + created.getId(),
                    extra,
                    false
            );
            created.setNotified(1);
            chapterService.updateById(created);
        }
        return CustomResponse.success(toChapterResponse(created));
    }

    @Operation(summary = "更新章节")
    @PutMapping("/{comicId}/chapters/{chapterId}")
    public CustomResponse<ChapterResponse> updateChapter(@PathVariable Long comicId,
                                                         @PathVariable Long chapterId,
                                                         @Valid @RequestBody UpdateChapterRequest request) {
        ComicChapter existing = requireChapter(comicId, chapterId);
        ComicChapter update = new ComicChapter();
        update.setId(existing.getId());
        if (request.getChapterNo() != null) {
            update.setChapterNo(request.getChapterNo());
        }
        if (request.getTitle() != null) {
            update.setTitle(request.getTitle());
        }
        if (request.getStatus() != null) {
            update.setStatus(request.getStatus());
        }
        if (request.getPublishTime() != null) {
            update.setPublishTime(request.getPublishTime());
        }
        if (request.getScheduledPublishTime() != null) {
            update.setScheduledPublishTime(request.getScheduledPublishTime());
        }
        if (request.getPageCount() != null) {
            update.setPageCount(request.getPageCount());
        }
        chapterService.updateChapter(update);
        ComicChapter after = requireChapter(comicId, chapterId);
        if (Integer.valueOf(0).equals(existing.getStatus()) && Integer.valueOf(1).equals(after.getStatus())) {
            after.setScheduledPublishTime(null);
            if (after.getNotified() == null || after.getNotified() == 0) {
                comicUpdateNotifyService.notifyChapterPublished(after.getContentId(), after.getChapterNo(), after.getTitle());
                java.util.Map<String, Object> extra = new java.util.LinkedHashMap<String, Object>();
                extra.put("chapterNo", after.getChapterNo());
                extra.put("chapterTitle", after.getTitle());
                contentUpdateNotifyService.notifyContentUpdated(
                        ContentType.COMIC.getCode(),
                        comicId,
                        "CH_" + after.getId(),
                        "第" + after.getChapterNo() + "话",
                        "/comic/" + comicId + "?chapterId=" + after.getId(),
                        extra,
                        false
                );
                after.setNotified(1);
                chapterService.updateById(after);
            }
        }
        return CustomResponse.success(toChapterResponse(after));
    }

    @Operation(summary = "重发章节更新通知")
    @PostMapping("/{comicId}/chapters/{chapterId}/resend-notify")
    public CustomResponse<Boolean> resendChapterNotify(@PathVariable Long comicId, @PathVariable Long chapterId) {
        ComicChapter chapter = requireChapter(comicId, chapterId);
        comicUpdateNotifyService.notifyChapterPublished(chapter.getContentId(), chapter.getChapterNo(), chapter.getTitle());
        java.util.Map<String, Object> extra = new java.util.LinkedHashMap<String, Object>();
        extra.put("chapterNo", chapter.getChapterNo());
        extra.put("chapterTitle", chapter.getTitle());
        contentUpdateNotifyService.notifyContentUpdated(
                ContentType.COMIC.getCode(),
                comicId,
                "CH_" + chapter.getId(),
                "第" + chapter.getChapterNo() + "话",
                "/comic/" + comicId + "?chapterId=" + chapter.getId(),
                extra,
                true
        );
        return CustomResponse.success(true);
    }

    @Operation(summary = "删除章节")
    @DeleteMapping("/{comicId}/chapters/{chapterId}")
    public CustomResponse<Boolean> deleteChapter(@PathVariable Long comicId,
                                                 @PathVariable Long chapterId) {
        ComicChapter chapter = requireChapter(comicId, chapterId);
        try {
            storageService.deleteComicAssets(comicId, chapter.getChapterNo(), chapterId);
        } catch (IOException ex) {
            log.warn("删除章节目录失败: comicId={}, chapterId={}", comicId, chapterId, ex);
        }
        return CustomResponse.success(chapterService.deleteChapter(chapterId));
    }

    @Operation(summary = "调整章节排序", description = "根据前端 ComicManage 拖拽顺序批量重排章节编号")
    @PostMapping("/{comicId}/chapters/reorder")
    public CustomResponse<List<ChapterResponse>> reorderChapters(@PathVariable Long comicId,
                                                                 @Valid @RequestBody ReorderChaptersRequest request) {
        requireComic(comicId);
        List<ComicChapter> chapters = chapterService.lambdaQuery()
                .eq(ComicChapter::getContentId, comicId)
                .list();
        if (CollectionUtils.isEmpty(chapters)) {
            return CustomResponse.success(Collections.emptyList());
        }
        Map<Long, ComicChapter> chapterMap = chapters.stream()
                .collect(Collectors.toMap(ComicChapter::getId, Function.identity()));
        List<Long> orderedChapterIds = request.getOrderedChapterIds();
        List<Long> resolvedOrder = new ArrayList<>(orderedChapterIds.size());
        for (Long chapterId : orderedChapterIds) {
            ComicChapter chapter = chapterMap.get(chapterId);
            if (chapter == null) {
                throw new IllegalArgumentException("章节不属于当前漫画: " + chapterId);
            }
            resolvedOrder.add(chapterId);
        }
        chapterService.adjustChapterNumbers(comicId, resolvedOrder);
        List<ComicChapter> orderedChapters = chapterService.lambdaQuery()
                .eq(ComicChapter::getContentId, comicId)
                .orderByAsc(ComicChapter::getChapterNo)
                .list();
        List<ChapterResponse> responses = orderedChapters.stream()
                .map(this::toChapterResponse)
                .collect(Collectors.toList());
        return CustomResponse.success(responses);
    }


    @Operation(summary = "分页获取章节")
    @GetMapping("/{comicId}/chapters")
    public CustomResponse<IPage<ChapterResponse>> listChapters(@PathVariable Long comicId,
                                                               @RequestParam(defaultValue = "1") long pageNum,
                                                               @RequestParam(defaultValue = "10") long pageSize,
                                                               @RequestParam(required = false) Integer status) {
        Page<ComicChapter> page = chapterService.pageByComic(new Page<>(pageNum, pageSize), comicId, status);
        IPage<ChapterResponse> converted = page.convert(this::toChapterResponse);
        return CustomResponse.success(converted);

    }

    @Operation(summary = "获取章节详情")
    @GetMapping("/{comicId}/chapters/{chapterId}")
    public CustomResponse<ChapterDetailResponse> getChapter(@PathVariable Long comicId,
                                                            @PathVariable Long chapterId) {
        ComicChapter chapter = requireChapter(comicId, chapterId);
        List<ComicPage> pages = pageService.lambdaQuery()
                .eq(ComicPage::getChapterId, chapterId)
                .orderByAsc(ComicPage::getPageNo)
                .list();
        ChapterDetailResponse response = new ChapterDetailResponse();
        response.copyFrom(toChapterResponse(chapter));
        response.setPages(pages.stream().map(this::toPageResponse).collect(Collectors.toList()));
        return CustomResponse.success(response);
    }

    @Operation(summary = "添加页面")
    @PostMapping("/{comicId}/chapters/{chapterId}/pages")
    public CustomResponse<PageResponse> addPage(@PathVariable Long comicId,
                                                @PathVariable Long chapterId,
                                                @Valid @RequestBody CreatePageRequest request) {
        requireChapter(comicId, chapterId);
        ComicPage page = new ComicPage();
        page.setChapterId(chapterId);
        page.setImageUrl(request.getImageUrl());
        page.setWidth(request.getWidth());
        page.setHeight(request.getHeight());
        page.setSizeBytes(request.getSizeBytes());
        ComicPage created = pageService.addPage(page);
        return CustomResponse.success(toPageResponse(created));
    }

    @Operation(summary = "更新页面")
    @PutMapping("/{comicId}/chapters/{chapterId}/pages/{pageId}")
    public CustomResponse<PageResponse> updatePage(@PathVariable Long comicId,
                                                   @PathVariable Long chapterId,
                                                   @PathVariable Long pageId,
                                                   @Valid @RequestBody UpdatePageRequest request) {
        requireChapter(comicId, chapterId);
        ComicPage existing = pageService.getById(pageId);
        if (existing == null || !Objects.equals(existing.getChapterId(), chapterId)) {
            throw new NoSuchElementException("页面不存在");
        }
        ComicPage update = new ComicPage();
        update.setId(pageId);
        if (request.getImageUrl() != null) {
            update.setImageUrl(request.getImageUrl());
        }
        if (request.getWidth() != null) {
            update.setWidth(request.getWidth());
        }
        if (request.getHeight() != null) {
            update.setHeight(request.getHeight());
        }
        if (request.getSizeBytes() != null) {
            update.setSizeBytes(request.getSizeBytes());
        }
        if (request.getPageNo() != null) {
            update.setPageNo(request.getPageNo());
        }
        pageService.updateById(update);
        return CustomResponse.success(toPageResponse(pageService.getById(pageId)));
    }

    @Operation(summary = "删除页面")
    @DeleteMapping("/{comicId}/chapters/{chapterId}/pages/{pageId}")
    public CustomResponse<Boolean> deletePage(@PathVariable Long comicId,
                                              @PathVariable Long chapterId,
                                              @PathVariable Long pageId) {
        requireChapter(comicId, chapterId);
        return CustomResponse.success(storageService.deleteComicPage(pageId));
    }

    @Operation(summary = "获取页面列表")
    @GetMapping("/{comicId}/chapters/{chapterId}/pages")
    public CustomResponse<List<PageResponse>> listPages(@PathVariable Long comicId,
                                                        @PathVariable Long chapterId) {
        requireChapter(comicId, chapterId);
        List<ComicPage> pages = pageService.lambdaQuery()
                .eq(ComicPage::getChapterId, chapterId)
                .orderByAsc(ComicPage::getPageNo)
                .list();
        List<PageResponse> responses = pages.stream().map(this::toPageResponse).collect(Collectors.toList());
        return CustomResponse.success(responses);
    }

    @Operation(summary = "上传章节压缩包", description = "接收 zip/cbz 压缩包，异步解压并写入页面")
    @PostMapping(value = "/{comicId}/chapters/{chapterId}/upload", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public CustomResponse<UploadTaskResponse> uploadChapterArchive(@PathVariable Long comicId,
                                                                   @PathVariable Long chapterId,
                                                                   @RequestParam("file") MultipartFile file,
                                                                   @RequestParam(value = "overwrite", defaultValue = "false") boolean overwrite) throws IOException {
        ComicChapter chapter = requireChapter(comicId, chapterId);
        validateArchive(file);
        String taskId = UUID.randomUUID().toString();
        UploadTask task = UploadTask.processing(taskId, comicId, chapterId);
        uploadTasks.put(taskId, task);
        Integer chapterNo = chapter.getChapterNo();
        CompletableFuture<ComicArchiveResult> future = overwrite
                ? storageService.overwriteComicArchive(file, comicId, chapterNo, chapterId, resolveTitle(comicId), chapter.getTitle())
                : storageService.storeComicArchive(file, comicId, chapterNo, chapterId, resolveTitle(comicId), chapter.getTitle());
        future.whenComplete((result, throwable) -> handleArchiveCompletion(taskId, result, throwable));
        return CustomResponse.success(new UploadTaskResponse(taskId, UploadStatus.PROCESSING, null));
    }

    @Operation(summary = "查询上传任务状态")
    @GetMapping("/uploads/{taskId}")
    public CustomResponse<UploadTaskStatusResponse> getUploadStatus(@PathVariable String taskId) {
        UploadTask task = uploadTasks.get(taskId);
        if (task == null) {
            throw new NoSuchElementException("任务不存在");
        }
        return CustomResponse.success(toTaskStatus(task));
    }

    @Operation(summary = "调整页面排序")
    @PostMapping("/{comicId}/chapters/{chapterId}/pages/reorder")
    public CustomResponse<List<PageResponse>> reorderPages(@PathVariable Long comicId,
                                                           @PathVariable Long chapterId,
                                                           @Valid @RequestBody ReorderPagesRequest request) {
        ComicChapter chapter = requireChapter(comicId, chapterId);
        List<Long> orderedIds = request.getOrderedPageIds();
        List<String> orderedFileNames = Optional.ofNullable(request.getOrderedFileNames())
                .orElse(Collections.emptyList());
        List<ComicPage> pages = pageService.lambdaQuery()
                .eq(ComicPage::getChapterId, chapterId)
                .list();
        if (CollectionUtils.isEmpty(pages)) {
            return CustomResponse.success(Collections.emptyList());
        }
        Map<Long, ComicPage> pageMap = pages.stream()
                .collect(Collectors.toMap(ComicPage::getId, Function.identity()));
        Map<String, ComicPage> pageByFileName = new HashMap<>();
        for (ComicPage page : pages) {
            String fileName = extractFileName(page.getImageUrl());
            if (StringUtils.hasText(fileName) && !pageByFileName.containsKey(fileName)) {
                pageByFileName.put(fileName, page);
            }
        }
        List<Long> resolvedOrder = new ArrayList<>();
        for (int i = 0; i < orderedIds.size(); i++) {
            Long requestedId = orderedIds.get(i);
            ComicPage target = requestedId != null ? pageMap.remove(requestedId) : null;
            if (target == null) {
                String fileName = i < orderedFileNames.size() ? orderedFileNames.get(i) : null;
                if (StringUtils.hasText(fileName)) {
                    target = pageByFileName.remove(fileName);
                    if (target != null) {
                        pageMap.remove(target.getId());
                    }
                }
            }
            if (target == null) {
                String identifier = requestedId != null ? String.valueOf(requestedId)
                        : (i < orderedFileNames.size() ? orderedFileNames.get(i) : "未知");
                throw new IllegalArgumentException("页面不属于当前章节: " + identifier);
            }
            resolvedOrder.add(target.getId());
        }
        if (!pageMap.isEmpty()) {
            pageMap.values().stream()
                    .sorted(Comparator.comparing(ComicPage::getPageNo, Comparator.nullsLast(Integer::compareTo)))
                    .map(ComicPage::getId)
                    .forEach(resolvedOrder::add);
        }
        ComicArchiveResult storageResult = null;
        if (request.isSyncStorage()) {
            String comicTitle = resolveTitle(comicId);
            try {
                storageResult = storageService.rearrangeComicPages(comicId, chapter.getChapterNo(), chapterId, resolvedOrder, comicTitle, chapter.getTitle());
            } catch (IOException ex) {
                log.warn("重排物理文件失败: comicId={}, chapterId={}", comicId, chapterId, ex);
            }
        }
        if (storageResult == null) {
            pageService.reorderPages(chapterId, resolvedOrder);
        } else {
            synchronizePagesWithStorage(chapterId, storageResult);
        }
        List<ComicPage> orderedPages = pageService.lambdaQuery()
                .eq(ComicPage::getChapterId, chapterId)
                .orderByAsc(ComicPage::getPageNo)
                .list();
        List<PageResponse> responses = orderedPages.stream().map(this::toPageResponse).collect(Collectors.toList());
        return CustomResponse.success(responses);
    }

    @Operation(summary = "设置阅读方向")
    @PutMapping("/{comicId}/reading-direction")
    public CustomResponse<ComicDetailResponse> updateReadingDirection(@PathVariable Long comicId,
                                                                      @Valid @RequestBody UpdateReadingDirectionRequest request) {
        requireComic(comicId);
        Comic update = new Comic();
        update.setId(comicId);
        applyReadingSettings(update, request.getMode(), request.getPageTurnDirection());
        comicService.updateById(update);
        return CustomResponse.success(buildComicDetail(comicId));
    }

    private void handleArchiveCompletion(String taskId, ComicArchiveResult result, Throwable throwable) {
        UploadTask task = uploadTasks.get(taskId);
        if (task == null) {
            return;
        }
        if (throwable != null) {
            Throwable cause = throwable instanceof java.util.concurrent.CompletionException && throwable.getCause() != null
                    ? throwable.getCause()
                    : throwable;
            log.error("漫画上传任务失败: taskId={}, comicId={}, chapterId={}", taskId, task.getComicId(), task.getChapterId(), cause);
            task.fail(cause.getMessage());
            return;
        }
        if (result == null) {
            task.fail("上传结果为空");
            return;
        }
        try {
            if (result.getStatus() == UploadStatus.COMPLETED) {
                applyArchiveResult(task.getChapterId(), result);
                task.complete(result);
            } else if (result.getStatus() == UploadStatus.REORDERED) {
                synchronizePagesWithStorage(task.getChapterId(), result);
                task.complete(result);
            } else if (result.getStatus() == UploadStatus.FAILED) {
                task.fail("上传失败");
            } else {
                task.updateStatus(result.getStatus(), result);
            }
        } catch (Exception ex) {
            log.error("处理漫画上传结果失败: taskId={}", taskId, ex);
            task.fail(ex.getMessage());
        }
    }

    private void applyArchiveResult(Long chapterId, ComicArchiveResult result) {
        if (result == null || CollectionUtils.isEmpty(result.getPages())) {
            pageService.replacePages(chapterId, Collections.emptyList());
            return;
        }
        List<ComicPage> pages = result.getPages().stream()
                .sorted(Comparator.comparingInt(ComicPageInfo::getPageNumber))
                .map(info -> {
                    ComicPage page = new ComicPage();
                    page.setChapterId(chapterId);
                    page.setPageNo(info.getPageNumber());
                    page.setImageUrl(info.getUrl());
                    page.setSizeBytes(info.getSizeBytes());
                    page.setWidth(info.getWidth());
                    page.setHeight(info.getHeight());
                    return page;
                })
                .collect(Collectors.toList());
        pageService.replacePages(chapterId, pages);
    }

    private void synchronizePagesWithStorage(Long chapterId, ComicArchiveResult result) {
        if (result == null || CollectionUtils.isEmpty(result.getPages())) {
            return;
        }
        List<ComicPage> existing = pageService.lambdaQuery()
                .eq(ComicPage::getChapterId, chapterId)
                .list();
        if (CollectionUtils.isEmpty(existing)) {
            applyArchiveResult(chapterId, result);
            return;
        }
        Map<Integer, ComicPage> pageByNo = existing.stream()
                .collect(Collectors.toMap(ComicPage::getPageNo, Function.identity()));
        List<ComicPage> updates = new ArrayList<>();
        List<Long> orderedIds = new ArrayList<>();
        for (ComicPageInfo info : result.getPages()) {
            ComicPage existingPage = pageByNo.get(info.getPageNumber());
            if (existingPage != null) {
                ComicPage update = new ComicPage();
                update.setId(existingPage.getId());
                update.setPageNo(info.getPageNumber());
                update.setImageUrl(info.getUrl());
                update.setSizeBytes(info.getSizeBytes());
                update.setWidth(info.getWidth());
                update.setHeight(info.getHeight());
                updates.add(update);
                orderedIds.add(existingPage.getId());
            }
        }
        if (!updates.isEmpty()) {
            pageService.updateBatchById(updates);
            pageService.reorderPages(chapterId, orderedIds);
        }
    }

    private UploadTaskStatusResponse toTaskStatus(UploadTask task) {
        UploadTaskStatusResponse response = new UploadTaskStatusResponse();
        response.setTaskId(task.getTaskId());
        response.setStatus(task.getStatus());
        response.setComicId(task.getComicId());
        response.setChapterId(task.getChapterId());
        response.setCreatedAt(task.getCreatedAt());
        response.setUpdatedAt(task.getUpdatedAt());
        response.setError(task.getError());
        response.setProgress(task.getProgress());
        if (task.getResult() != null) {
            response.setPageCount(task.getResult().getPageCount());
            response.setPages(task.getResult().getPages().stream()
                    .sorted(Comparator.comparingInt(ComicPageInfo::getPageNumber))
                    .map(info -> new UploadPageFile(info.getPageNumber(), info.getFileName(), info.getUrl(),
                            info.getSizeBytes(), info.getWidth(), info.getHeight()))
                    .collect(Collectors.toList()));
        }
        return response;
    }

    private void validateArchive(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new IllegalArgumentException("上传文件不能为空");
        }
        String original = file.getOriginalFilename();
        if (!StringUtils.hasText(original)) {
            throw new IllegalArgumentException("文件名不能为空");
        }
        String ext = getExt(original);
        if (!SUPPORTED_ARCHIVE_EXT.contains(ext)) {
            throw new IllegalArgumentException("仅支持上传 zip/cbz/rar/7z 压缩包");
        }
    }

    private void applyReadingSettings(Comic comic, ReadingMode readingMode, PageTurnDirection pageTurnDirection) {
        if (comic == null) {
            return;
        }
        if (readingMode == null && pageTurnDirection == null) {
            return;
        }
        ReadingMode resolvedMode = readingMode;
        if (resolvedMode == null && pageTurnDirection != null) {
            resolvedMode = ReadingMode.HORIZONTAL_FLIP;
        }
        if (resolvedMode == null) {
            return;
        }
        comic.setReadingMode(resolvedMode.name());
        if (resolvedMode == ReadingMode.VERTICAL_SCROLL) {
            comic.setReadingDirection(ReadingDirection.UP_DOWN.name());
            comic.setPageTurnDirection(null);
            return;
        }
        PageTurnDirection resolvedDirection = pageTurnDirection != null ? pageTurnDirection : PageTurnDirection.NORMAL;
        comic.setPageTurnDirection(resolvedDirection.name());
        comic.setReadingDirection(resolvedDirection.toReadingDirection().name());
    }

    private ComicDetailResponse buildComicDetail(Long comicId) {
        Comic comic = requireComic(comicId);
        Content content = contentService.getById(comicId);
        List<Tag> tags = contentTagService.listTags(comicId, ContentType.COMIC.getCode());
        ComicDetailResponse response = new ComicDetailResponse();
        response.setComicId(comicId);
        response.setTitle(content != null ? content.getTitle() : null);
        response.setCoverUrl(content != null ? content.getCoverUrl() : null);
        response.setStatus(content != null ? content.getStatus() : comic.getStatus());
        response.setSummary(comic.getSummary());
        response.setSourceType(comic.getSourceType());
        response.setSeriesType(comic.getSeriesType());
        response.setTotalChapters(comic.getTotalChapters());
        response.setReadingMode(ReadingMode.fromValue(comic.getReadingMode()));
        response.setPageTurnDirection(PageTurnDirection.fromValue(comic.getPageTurnDirection()));
        response.setReadingDirection(ReadingDirection.fromValue(comic.getReadingDirection()));
        response.setPageDisplayMode(comic.getPageDisplayMode());
        response.setUploadTime(comic.getUploadTime());
        response.setUpdateTime(comic.getUpdateTime());
        response.setTagList(tags);
        response.setTags(joinTagNames(tags));
        List<ComicChapter> chapters = chapterService.lambdaQuery()
                .eq(ComicChapter::getContentId, comicId)
                .orderByAsc(ComicChapter::getChapterNo)
                .list();
        response.setChapters(chapters.stream().map(this::toChapterResponse).collect(Collectors.toList()));
        return response;
    }

    private Comic requireComic(Long comicId) {
        Comic comic = comicService.getById(comicId);
        if (comic == null) {
            throw new NoSuchElementException("漫画不存在");
        }
        return comic;
    }

    private ComicChapter requireChapter(Long comicId, Long chapterId) {
        ComicChapter chapter = chapterService.getById(chapterId);
        if (chapter == null || !Objects.equals(chapter.getContentId(), comicId)) {
            throw new NoSuchElementException("章节不存在");
        }
        return chapter;
    }

    private ComicSummaryResponse toSummary(Comic comic, Content content) {
        ComicSummaryResponse summary = new ComicSummaryResponse();
        summary.setComicId(comic.getId());
        summary.setTitle(content != null ? content.getTitle() : null);
        summary.setCoverUrl(content != null ? content.getCoverUrl() : null);
        summary.setStatus(content != null ? content.getStatus() : comic.getStatus());
        summary.setSummary(comic.getSummary());
        summary.setSourceType(comic.getSourceType());
        summary.setSeriesType(comic.getSeriesType());
        summary.setTotalChapters(comic.getTotalChapters());
        summary.setReadingMode(ReadingMode.fromValue(comic.getReadingMode()));
        summary.setPageTurnDirection(PageTurnDirection.fromValue(comic.getPageTurnDirection()));
        summary.setReadingDirection(ReadingDirection.fromValue(comic.getReadingDirection()));
        summary.setPageDisplayMode(comic.getPageDisplayMode());
        summary.setUploadTime(comic.getUploadTime());
        return summary;
    }

    private ChapterResponse toChapterResponse(ComicChapter chapter) {
        ChapterResponse response = new ChapterResponse();
        response.setChapterId(chapter.getId());
        response.setContentId(chapter.getContentId());
        response.setChapterNo(chapter.getChapterNo());
        response.setTitle(chapter.getTitle());
        response.setStatus(chapter.getStatus());
        response.setPageCount(chapter.getPageCount());
        response.setPublishTime(chapter.getPublishTime());
        response.setScheduledPublishTime(chapter.getScheduledPublishTime());
        response.setCreateTime(chapter.getCreateTime());
        response.setUpdateTime(chapter.getUpdateTime());
        return response;
    }

    private PageResponse toPageResponse(ComicPage page) {
        PageResponse response = new PageResponse();
        response.setPageId(page.getId());
        response.setChapterId(page.getChapterId());
        response.setPageNo(page.getPageNo());
        response.setImageUrl(page.getImageUrl());
        response.setPreviewUrl(page.getImageUrl());
        response.setWidth(page.getWidth());
        response.setHeight(page.getHeight());
        response.setSizeBytes(page.getSizeBytes());
        response.setCreateTime(page.getCreateTime());
        return response;
    }

    private List<Tag> toTagEntities(List<TagPayload> payloads) {
        if (payloads == null || payloads.isEmpty()) {
            return Collections.emptyList();
        }
        return payloads.stream()
                .filter(Objects::nonNull)
                .map(payload -> {
                    Long id = payload.getId();
                    String name = payload.getName();
                    if (id == null && !StringUtils.hasText(name)) {
                        return null;
                    }
                    Tag tag = new Tag();
                    tag.setId(id);
                    if (name != null) {
                        tag.setName(name.trim());
                    }
                    return tag;
                })
                .filter(Objects::nonNull)
                .collect(Collectors.toList());
    }

    private String joinTagNames(List<Tag> tags) {
        if (CollectionUtils.isEmpty(tags)) {
            return "";
        }
        return tags.stream()
                .map(Tag::getName)
                .filter(StringUtils::hasText)
                .collect(Collectors.joining(","));
    }

    private String resolveTitle(Long comicId) {
        Content content = contentService.getById(comicId);
        return content != null && StringUtils.hasText(content.getTitle()) ? content.getTitle() : "comic";
    }

    private String getExt(String filename) {
        String name = filename == null ? "" : filename.toLowerCase();
        int idx = name.lastIndexOf('.');
        return idx >= 0 ? name.substring(idx + 1) : "";
    }

    private String extractFileName(String url) {
        if (!StringUtils.hasText(url)) {
            return "";
        }
        String normalized = url.replace('\\', '/');
        int idx = normalized.lastIndexOf('/');
        return idx >= 0 ? normalized.substring(idx + 1) : normalized;
    }

    @Data
    public static class CreateComicRequest {
        @Schema(description = "内容ID，可选：关联现有内容")
        private Long contentId;

        @NotNull(message = "sourceType 不能为空")
        @Schema(description = "来源类型")
        private Integer sourceType;

        @NotNull(message = "seriesType 不能为空")
        @Schema(description = "系列类型")
        private Integer seriesType;

        @Schema(description = "总章节数，默认0")
        private Integer totalChapters;

        @Schema(description = "状态")
        private Integer status;

        @Schema(description = "标题")
        private String title;

        @Schema(description = "封面地址")
        private String coverUrl;

        @Schema(description = "阅读模式：左右翻页或上下滚动")
        private ReadingMode readingMode;

        @Schema(description = "翻页方向，仅在左右翻页时有效")
        private PageTurnDirection pageTurnDirection;

        @Schema(description = "页面模式：SINGLE/DOUBLE")
        private String pageDisplayMode;

        @Schema(description = "标签列表")
        private List<TagPayload> tags;

        @Schema(description = "简介 / 摘要，用于前台详情页展示")
        private String summary;

        @AssertTrue(message = "左右翻页模式下必须提供翻页方向")
        public boolean isFlipDirectionValid() {
            return readingMode != ReadingMode.HORIZONTAL_FLIP || pageTurnDirection != null;
        }
    }

    @Data
    public static class UpdateComicRequest {
        @Schema(description = "标题")
        private String title;

        @Schema(description = "封面地址")
        private String coverUrl;

        @Schema(description = "状态")
        private Integer status;

        @Schema(description = "来源类型")
        private Integer sourceType;

        @Schema(description = "系列类型")
        private Integer seriesType;

        @Schema(description = "总章节数")
        private Integer totalChapters;

        @Schema(description = "阅读模式：左右翻页或上下滚动")
        private ReadingMode readingMode;

        @Schema(description = "翻页方向，仅在左右翻页时有效")
        private PageTurnDirection pageTurnDirection;

        @Schema(description = "页面模式：SINGLE/DOUBLE")
        private String pageDisplayMode;

        @Schema(description = "标签列表")
        private List<TagPayload> tags;

        @Schema(description = "简介 / 摘要，用于前台详情页展示")
        private String summary;

        @AssertTrue(message = "左右翻页模式下必须提供翻页方向")
        public boolean isFlipDirectionValid() {
            return readingMode != ReadingMode.HORIZONTAL_FLIP || pageTurnDirection != null;
        }
    }

    @Data
    public static class TagPayload {
        private Long id;
        private String name;
    }

    @Data
    public static class ChapterResponse {
        private Long chapterId;
        private Long contentId;
        private Integer chapterNo;
        private String title;
        private Integer status;
        private Integer pageCount;
        private LocalDateTime publishTime;
        private LocalDateTime scheduledPublishTime;
        private LocalDateTime createTime;
        private LocalDateTime updateTime;
    }

    @Data
    public static class ChapterDetailResponse extends ChapterResponse {
        private List<PageResponse> pages = new ArrayList<>();

        private void copyFrom(ChapterResponse base) {
            this.setChapterId(base.getChapterId());
            this.setContentId(base.getContentId());
            this.setChapterNo(base.getChapterNo());
            this.setTitle(base.getTitle());
            this.setStatus(base.getStatus());
            this.setPageCount(base.getPageCount());
            this.setPublishTime(base.getPublishTime());
            this.setScheduledPublishTime(base.getScheduledPublishTime());
            this.setCreateTime(base.getCreateTime());
            this.setUpdateTime(base.getUpdateTime());
        }
    }

    @Data
    public static class CreateChapterRequest {
        @NotNull(message = "chapterNo 不能为空")
        private Integer chapterNo;

        @NotBlank(message = "章节标题不能为空")
        private String title;

        private Integer status;

        private Integer pageCount;

        private LocalDateTime publishTime;

        private LocalDateTime scheduledPublishTime;
    }

    @Data
    public static class UpdateChapterRequest {
        private Integer chapterNo;
        private String title;
        private Integer status;
        private Integer pageCount;
        private LocalDateTime publishTime;

        private LocalDateTime scheduledPublishTime;
    }

    @Data
    public static class PageResponse {
        private Long pageId;
        private Long chapterId;
        private Integer pageNo;
        private String imageUrl;
        private String previewUrl;
        private Integer width;
        private Integer height;
        private Long sizeBytes;
        private LocalDateTime createTime;
    }

    @Data
    public static class CreatePageRequest {
        @NotBlank(message = "图片地址不能为空")
        private String imageUrl;
        private Integer width;
        private Integer height;
        private Long sizeBytes;
    }

    @Data
    public static class UpdatePageRequest {
        private String imageUrl;
        private Integer width;
        private Integer height;
        private Long sizeBytes;
        private Integer pageNo;
    }

    @Data
    public static class ReorderPagesRequest {
        @NotEmpty(message = "orderedPageIds 不能为空")
        private List<Long> orderedPageIds;
        private List<String> orderedFileNames;
        private boolean syncStorage = true;
    }

    @Data
    public static class ReorderChaptersRequest {
        @NotEmpty(message = "orderedChapterIds 不能为空")
        @Schema(description = "章节 ID 的排序列表")
        private List<Long> orderedChapterIds;
    }


    @Data
    public static class UploadTaskResponse {
        private final String taskId;
        private final UploadStatus status;
        private final String message;
    }

    @Data
    public static class UploadTaskStatusResponse {
        private String taskId;
        private UploadStatus status;
        private Long comicId;
        private Long chapterId;
        private Integer pageCount;
        private List<UploadPageFile> pages;
        private String error;
        private Instant createdAt;
        private Instant updatedAt;
        private int progress;
    }

    @Data
    public static class UploadPageFile {
        private final int pageNumber;
        private final String fileName;
        private final String url;
        private final long sizeBytes;
        private final Integer width;
        private final Integer height;
    }

    @Data
    public static class ComicSummaryResponse {
        private Long comicId;
        private String title;
        private String coverUrl;
        private Integer status;
        private String summary;
        private Integer sourceType;
        private Integer seriesType;
        private Integer totalChapters;
        private ReadingMode readingMode;
        private PageTurnDirection pageTurnDirection;
        private ReadingDirection readingDirection;
        private String pageDisplayMode;
        private LocalDateTime uploadTime;
    }

    @Data
    public static class ComicDetailResponse {
        private Long comicId;
        private String title;
        private String coverUrl;
        private Integer status;
        private String summary;
        private Integer sourceType;
        private Integer seriesType;
        private Integer totalChapters;
        private ReadingMode readingMode;
        private PageTurnDirection pageTurnDirection;
        private ReadingDirection readingDirection;
        private String pageDisplayMode;
        private LocalDateTime uploadTime;
        private LocalDateTime updateTime;
        private String tags;
        private List<Tag> tagList = new ArrayList<>();
        private List<ChapterResponse> chapters = new ArrayList<>();
    }

    @Data
    public static class UpdateReadingDirectionRequest {
        @NotNull(message = "mode 不能为空")
        @Schema(description = "阅读模式：左右翻页或上下滚动")
        private ReadingMode mode;

        @Schema(description = "翻页方向，仅在左右翻页模式有效")
        private PageTurnDirection pageTurnDirection;

        @AssertTrue(message = "左右翻页模式下必须提供翻页方向")
        public boolean isFlipDirectionValid() {
            return mode != ReadingMode.HORIZONTAL_FLIP || pageTurnDirection != null;
        }
    }

    public enum ReadingMode {
        HORIZONTAL_FLIP,
        VERTICAL_SCROLL;

        public static ReadingMode fromValue(String value) {
            if (!StringUtils.hasText(value)) {
                return null;
            }
            try {
                return ReadingMode.valueOf(value);
            } catch (IllegalArgumentException ex) {
                return null;
            }
        }
    }

    public enum PageTurnDirection {
        NORMAL(ReadingDirection.LEFT_TO_RIGHT),
        MANGA(ReadingDirection.RIGHT_TO_LEFT);

        private final ReadingDirection readingDirection;

        PageTurnDirection(ReadingDirection readingDirection) {
            this.readingDirection = readingDirection;
        }

        public ReadingDirection toReadingDirection() {
            return readingDirection;
        }

        public static PageTurnDirection fromValue(String value) {
            if (!StringUtils.hasText(value)) {
                return null;
            }
            try {
                return PageTurnDirection.valueOf(value);
            } catch (IllegalArgumentException ex) {
                return null;
            }
        }
    }

    public enum ReadingDirection {
        LEFT_TO_RIGHT,
        RIGHT_TO_LEFT,
        UP_DOWN;

        public static ReadingDirection fromValue(String value) {
            if (!StringUtils.hasText(value)) {
                return null;
            }
            try {
                return ReadingDirection.valueOf(value);
            } catch (IllegalArgumentException ex) {
                return null;
            }
        }
    }

    private static class UploadTask {
        private final String taskId;
        private final Long comicId;
        private final Long chapterId;
        private volatile UploadStatus status;
        private volatile ComicArchiveResult result;
        private volatile String error;
        private volatile Instant createdAt;
        private volatile Instant updatedAt;
        private volatile int progress;

        private UploadTask(String taskId, Long comicId, Long chapterId, UploadStatus status) {
            this.taskId = taskId;
            this.comicId = comicId;
            this.chapterId = chapterId;
            this.status = status;
            Instant now = Instant.now();
            this.createdAt = now;
            this.updatedAt = now;
            this.progress = 0;
        }

        public static UploadTask processing(String taskId, Long comicId, Long chapterId) {
            return new UploadTask(taskId, comicId, chapterId, UploadStatus.PROCESSING);
        }

        public void fail(String error) {
            this.status = UploadStatus.FAILED;
            this.error = error;
            this.updatedAt = Instant.now();
            this.progress = 0;
        }

        public void complete(ComicArchiveResult result) {
            this.status = result != null ? result.getStatus() : UploadStatus.COMPLETED;
            this.result = result;
            this.updatedAt = Instant.now();
            this.progress = result != null ? result.getProgress() : 100;
        }

        public void updateStatus(UploadStatus status, ComicArchiveResult result) {
            this.status = status;
            this.result = result;
            this.updatedAt = Instant.now();
            this.progress = result != null ? result.getProgress() : this.progress;
        }

        public String getTaskId() {
            return taskId;
        }

        public Long getComicId() {
            return comicId;
        }

        public Long getChapterId() {
            return chapterId;
        }

        public UploadStatus getStatus() {
            return status;
        }

        public ComicArchiveResult getResult() {
            return result;
        }

        public String getError() {
            return error;
        }

        public Instant getCreatedAt() {
            return createdAt;
        }

        public Instant getUpdatedAt() {
            return updatedAt;
        }

        public int getProgress() {
            return progress;
        }
    }
}
