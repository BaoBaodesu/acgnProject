package com.acgn.controller;

import com.acgn.common.ContentType;
import com.acgn.common.CustomResponse;
import com.acgn.common.enums.NovelStatusEnum;
import com.acgn.dto.schedule.WeeklyScheduleRequest;
import com.acgn.entity.ContentWeeklySchedule;
import com.acgn.entity.Novel;
import com.acgn.entity.NovelChapter;
import com.acgn.entity.NovelImportTaskRecord;
import com.acgn.entity.NovelVolume;
import com.acgn.entity.Tag;
import com.acgn.mapper.NovelChapterMapper;
import com.acgn.mapper.NovelImportTaskMapper;
import com.acgn.mapper.NovelVolumeMapper;
import com.acgn.service.cache.ContentCacheInvalidationService;
import com.acgn.service.content.ContentService;
import com.acgn.service.novel.NovelChapterService;
import com.acgn.service.novel.NovelChapterContentService;
import com.acgn.service.novel.NovelImportService;
import com.acgn.service.novel.NovelService;
import com.acgn.service.novel.dto.NovelImportOptions;
import com.acgn.service.novel.dto.NovelImportResult;
import com.acgn.service.schedule.ContentWeeklyScheduleService;
import com.acgn.service.storage.StorageService;
import com.acgn.service.storage.dto.UploadStatus;
import com.acgn.service.notify.ContentUpdateNotifyService;
import com.acgn.service.notify.NovelUpdateNotifyService;
import com.acgn.service.tag.ContentTagService;
import com.acgn.service.tag.TagService;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.Data;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import javax.annotation.PreDestroy;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDateTime;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.UUID;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.RejectedExecutionException;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/admin/novel")
@RequiredArgsConstructor
@PreAuthorize("hasRole('ADMIN')")
@Slf4j
public class NovelController {
    private static final int IMPORT_TASK_THREADS = 2;
    private static final int IMPORT_TASK_QUEUE_CAPACITY = 24;
    private static final int IMPORT_TASK_MAX_HISTORY = 200;
    private static final Duration IMPORT_TASK_TTL = Duration.ofHours(6);

    private final NovelService novelService;
    private final NovelChapterService chapterService;
    private final NovelChapterContentService chapterContentService;
    private final NovelImportService importService;
    private final ContentUpdateNotifyService contentUpdateNotifyService;
    private final NovelUpdateNotifyService novelUpdateNotifyService;
    private final ContentWeeklyScheduleService scheduleService;
    private final ContentService contentService;
    private final ContentCacheInvalidationService contentCacheInvalidationService;
    private final StorageService storageService;
    private final TagService tagService;
    private final ContentTagService contentTagService;
    private final NovelImportTaskMapper novelImportTaskMapper;
    private final NovelChapterMapper novelChapterMapper;
    private final NovelVolumeMapper novelVolumeMapper;
    private final ObjectMapper objectMapper;
    private final ExecutorService importTaskExecutor = new ThreadPoolExecutor(
            IMPORT_TASK_THREADS,
            IMPORT_TASK_THREADS,
            60L,
            TimeUnit.SECONDS,
            new LinkedBlockingQueue<Runnable>(IMPORT_TASK_QUEUE_CAPACITY),
            runnable -> {
                Thread thread = new Thread(runnable);
                thread.setName("novel-import-" + UUID.randomUUID());
                thread.setDaemon(true);
                return thread;
            },
            new ThreadPoolExecutor.AbortPolicy()
    );

    @GetMapping("/page")
    public CustomResponse<Page<Novel>> page(@RequestParam(value = "page", required = false) Long page,
                                            @RequestParam(value = "pageNum", required = false) Long pageNum,
                                            @RequestParam(value = "pageSize", defaultValue = "10") long pageSize,
                                            @RequestParam(required = false) String keyword,
                                            @RequestParam(required = false) String title,
                                            @RequestParam(required = false) String author,
                                            @RequestParam(required = false) Integer status,
                                            @RequestParam(required = false) String category,
                                            @RequestParam(required = false) String sort) {
        long pageIndex = resolvePage(page, pageNum);
        Page<Novel> pageResult = novelService.pageQuery(new Page<>(pageIndex, pageSize),
                keyword, title, author, category, status, sort);
        agentDebugLog835301(
                "H1",
                "NovelController#page",
                "admin novel page query",
                "{\"pageIndex\":" + pageIndex
                        + ",\"pageSize\":" + pageSize
                        + ",\"keyword\":\"" + (keyword == null ? "" : keyword.replace("\"", "\\\"")) + "\""
                        + ",\"status\":" + (status == null ? "null" : status)
                        + ",\"category\":\"" + (category == null ? "" : category.replace("\"", "\\\"")) + "\""
                        + ",\"total\":" + (pageResult == null ? 0 : pageResult.getTotal())
                        + ",\"records\":" + (pageResult == null || pageResult.getRecords() == null ? 0 : pageResult.getRecords().size())
                        + "}"
        );
        return CustomResponse.success(pageResult);
    }

    @PostMapping("/save")
    public CustomResponse<Long> save(@RequestBody NovelPayload payload) {
        if (payload == null || !StringUtils.hasText(payload.getTitle())) {
            return CustomResponse.error("title不能为空");
        }
        Novel novel = buildNovelFromPayload(payload);
        Long id = novelService.createWithContent(novel, payload.getTitle(), payload.getCoverUrl(), toStatusCode(payload));
        replaceTags(id, payload);
        agentDebugLog835301(
                "H2",
                "NovelController#save",
                "admin novel create",
                "{\"id\":" + id
                        + ",\"title\":\"" + payload.getTitle().replace("\"", "\\\"") + "\""
                        + ",\"status\":" + (payload.getStatus() == null ? "null" : payload.getStatus().getCode())
                        + "}"
        );
        return CustomResponse.success("创建成功", id);
    }

    @PostMapping("/update")
    public CustomResponse<Boolean> update(@RequestBody NovelPayload payload) {
        Novel novel = buildNovelFromPayload(payload);
        if (novel == null) {
            return CustomResponse.error("缺少小说信息");
        }
        Long novelId = novel.getId();
        if (novelId == null && payload.getNovel() != null) {
            novelId = payload.getNovel().getId();
        }
        if (novelId == null) {
            return CustomResponse.error("缺少小说ID");
        }
        novel.setId(novelId);
        boolean updated = novelService.updateWithContent(novel, payload.getTitle(), payload.getCoverUrl(), toStatusCode(payload));
        replaceTags(novelId, payload);
        agentDebugLog835301(
                "H3",
                "NovelController#update",
                "admin novel update",
                "{\"id\":" + novelId
                        + ",\"updated\":" + updated
                        + ",\"title\":\"" + (payload.getTitle() == null ? "" : payload.getTitle().replace("\"", "\\\"")) + "\""
                        + ",\"status\":" + (payload.getStatus() == null ? "null" : payload.getStatus().getCode())
                        + "}"
        );
        return CustomResponse.success("更新成功", updated);
    }

    @DeleteMapping("/{id:\\d+}")
    public CustomResponse<Boolean> delete(@PathVariable Long id) {
        boolean removed = novelService.removeAll(id);
        if (!removed) {
            agentDebugLog835301(
                    "H5",
                    "NovelController#delete",
                    "admin novel delete failed",
                    "{\"id\":" + id + ",\"removed\":false}"
            );
            throw new IllegalArgumentException("delete failed: record not found or already deleted (possible id precision loss)");
        }
        agentDebugLog835301(
                "H5",
                "NovelController#delete",
                "admin novel delete success",
                "{\"id\":" + id + ",\"removed\":true}"
        );
        return CustomResponse.success("删除成功", removed);
    }

    @GetMapping("/{id:\\d+}/chapters")
    public CustomResponse<List<NovelChapter>> chapters(@PathVariable Long id) {
        return CustomResponse.success(chapterService.listByNovel(id));
    }

    @PostMapping("/chapter/update")
    public CustomResponse<Boolean> updateChapter(@RequestBody NovelChapter chapter) {
        if (chapter.getId() == null) {
            return CustomResponse.error("章节ID不能为空");
        }
        boolean updated = chapterService.updateById(chapter);
        if (updated) {
            NovelChapter after = chapterService.getById(chapter.getId());
            if (after != null && after.getNovelId() != null) {
                contentCacheInvalidationService.evictNovel(after.getNovelId());
            }
            if (after != null && after.getNovelId() != null && after.getChapterIndex() != null) {
                java.util.Map<String, Object> extra = new java.util.LinkedHashMap<String, Object>();
                extra.put("chapterIndex", after.getChapterIndex());
                extra.put("chapterTitle", after.getTitle());
                contentUpdateNotifyService.notifyContentUpdated(
                        ContentType.NOVEL.getCode(),
                        after.getNovelId(),
                        "CH_" + after.getId(),
                        "Chapter " + after.getChapterIndex(),
                        "/novel/" + after.getNovelId() + "?chapterId=" + after.getId(),
                        extra,
                        false
                );
            }
        }
        if (updated && chapter.getNovelId() != null) {
            contentCacheInvalidationService.evictNovel(chapter.getNovelId());
        }
        return CustomResponse.success("更新成功", updated);
    }

    @PostMapping("/chapter/create")
    public CustomResponse<Long> createChapter(@RequestBody NovelChapter chapter) {
        if (chapter == null || chapter.getNovelId() == null) {
            return CustomResponse.error("缺少小说ID");
        }
        if (!StringUtils.hasText(chapter.getTitle())) {
            return CustomResponse.error("章节标题不能为空");
        }
        List<NovelChapter> exists = chapterService.listByNovel(chapter.getNovelId());
        int nextIndex = exists.stream()
                .map(NovelChapter::getChapterIndex)
                .filter(Objects::nonNull)
                .max(Integer::compareTo)
                .orElse(0) + 1;
        if (chapter.getChapterIndex() == null || chapter.getChapterIndex() <= 0) {
            chapter.setChapterIndex(nextIndex);
        }
        if (chapter.getIsVip() == null) {
            chapter.setIsVip(0);
        }
        if (chapter.getWordCount() == null) {
            chapter.setWordCount(0L);
        }
        if (chapter.getScheduledPublishTime() != null) {
            chapter.setIsDeleted(1);
            chapter.setNotified(0);
        }
        boolean saved = chapterService.save(chapter);
        if (!saved || chapter.getId() == null) {
            return CustomResponse.error("创建章节失败");
        }
        contentCacheInvalidationService.evictNovel(chapter.getNovelId());
        return CustomResponse.success("创建成功", chapter.getId());
    }

    @GetMapping("/chapter/{chapterId:\\d+}/content")
    public CustomResponse<String> chapterContent(@PathVariable Long chapterId) {
        String content = chapterContentService.findByChapterId(chapterId)
                .map(c -> c.getContentText() == null ? "" : c.getContentText())
                .orElse("");
        return CustomResponse.success(content);
    }

    @PostMapping("/chapter/{chapterId:\\d+}/content")
    public CustomResponse<Boolean> saveChapterContent(@PathVariable Long chapterId,
                                                      @RequestBody ChapterContentPayload payload) {
        if (chapterId == null) {
            return CustomResponse.error("章节ID不能为空");
        }
        NovelChapter chapter = chapterService.getById(chapterId);
        if (chapter == null) {
            return CustomResponse.error("chapter not found");
        }
        String contentText = payload == null || payload.getContentText() == null ? "" : payload.getContentText();
        com.acgn.entity.NovelChapterContent content = chapterContentService.findByChapterId(chapterId).orElse(null);
        boolean ok;
        if (content == null) {
            content = new com.acgn.entity.NovelChapterContent();
            content.setChapterId(chapterId);
            content.setContentText(contentText);
            ok = chapterContentService.save(content);
        } else {
            content.setContentText(contentText);
            ok = chapterContentService.updateById(content);
        }
        if (ok) {
            chapterService.updateWordCountFromContent(chapterId);
        }
        return CustomResponse.success("保存成功", ok);
    }

    @DeleteMapping("/chapter/{chapterId:\\d+}")
    public CustomResponse<Boolean> deleteChapter(@PathVariable Long chapterId) {
        boolean removed = chapterService.deleteChapter(chapterId);
        if (!removed) {
            return CustomResponse.error("删除失败：章节不存在");
        }
        return CustomResponse.success("删除成功", removed);
    }

    @PostMapping("/chapter/{chapterId:\\d+}/publish")
    public CustomResponse<Boolean> publishChapter(@PathVariable Long chapterId) {
        NovelChapter chapter = chapterService.getById(chapterId);
        if (chapter == null) {
            chapter = novelChapterMapper.selectByIdIgnoreLogic(chapterId);
            if (chapter != null && Integer.valueOf(1).equals(chapter.getIsDeleted())) {
                if (chapter.getNotified() == null || chapter.getNotified() == 0) {
                    novelUpdateNotifyService.notifyChapterPublished(chapter.getNovelId(), chapter.getChapterIndex(), chapter.getTitle());
                }
                int rows = novelChapterMapper.publishScheduledById(chapterId);
                if (rows > 0 && chapter.getNovelId() != null) {
                    contentCacheInvalidationService.evictNovel(chapter.getNovelId());
                }
                return CustomResponse.success("上架成功", rows > 0);
            }
            return CustomResponse.error("上架失败：章节不存在");
        }
        boolean updated = chapterService.publishChapter(chapterId);
        if (!updated) {
            return CustomResponse.error("上架失败：章节不存在");
        }
        if (chapter.getNotified() == null || chapter.getNotified() == 0) {
            novelUpdateNotifyService.notifyChapterPublished(chapter.getNovelId(), chapter.getChapterIndex(), chapter.getTitle());
            chapter.setNotified(1);
            chapterService.updateById(chapter);
            if (chapter.getNovelId() != null) {
                contentCacheInvalidationService.evictNovel(chapter.getNovelId());
            }
        }
        return CustomResponse.success("上架成功", updated);
    }

    @PostMapping("/chapter/{chapterId:\\d+}/resend-notify")
    public CustomResponse<Boolean> resendChapterNotify(@PathVariable Long chapterId) {
        NovelChapter chapter = chapterService.getById(chapterId);
        if (chapter == null) {
            chapter = novelChapterMapper.selectByIdIgnoreLogic(chapterId);
        }
        if (chapter == null) {
            return CustomResponse.error("chapter not found");
        }
        novelUpdateNotifyService.notifyChapterPublished(chapter.getNovelId(), chapter.getChapterIndex(), chapter.getTitle());
        return CustomResponse.success(true);
    }

    @PostMapping("/chapter/{chapterId:\\d+}/unpublish")
    public CustomResponse<Boolean> unpublishChapter(@PathVariable Long chapterId) {
        boolean updated = chapterService.unpublishChapter(chapterId);
        if (!updated) {
            return CustomResponse.error("下架失败：章节不存在");
        }
        return CustomResponse.success("下架成功", updated);
    }

    @PostMapping("/{id:\\d+}/chapters/reorder")
    public CustomResponse<Boolean> reorder(@PathVariable Long id, @RequestBody List<Long> chapterIds) {
        boolean result = chapterService.reorderChapters(id, chapterIds);
        return CustomResponse.success(result);
    }

    /** 根据章节正文重新计算并更新所有章节字数及小说总字�?*/
    @PostMapping("/{id:\\d+}/chapters/refresh-word-counts")
    public CustomResponse<Boolean> refreshChapterWordCounts(@PathVariable Long id) {
        if (!contentService.isTypeIn(id, ContentType.NOVEL)) {
            return CustomResponse.error("novel not found");
        }
        List<NovelChapter> chapters = chapterService.listByNovel(id);
        for (NovelChapter ch : chapters) {
            if (ch.getId() != null) {
                chapterService.updateWordCountFromContent(ch.getId());
            }
        }
        novelService.refreshNovelWordCount(id);
        return CustomResponse.success("word count refreshed", true);
    }

    @Deprecated
    @PostMapping("/{id:\\d+}/import")
    public CustomResponse<NovelImportTaskResponse> importNovel(@PathVariable Long id,
                                                               @RequestPart("file") MultipartFile file,
                                                               @RequestPart(value = "options", required = false) String options) {
        return enqueueImportTask(id, file, options);
    }

    @PostMapping("/{id:\\d+}/cover")
    @PreAuthorize("hasRole('ADMIN')")
    public CustomResponse<String> uploadNovelCover(@PathVariable("id") Long id,
                                                   @RequestParam("file") MultipartFile file) {
        String coverUrl = novelService.updateCover(id, file);
        return CustomResponse.success(coverUrl);
    }

    @GetMapping("/{id:\\d+}/weekly-schedule")
    public CustomResponse<List<ContentWeeklySchedule>> weeklySchedule(@PathVariable Long id) {
        return CustomResponse.success(scheduleService.listByContentId(id));
    }

    @PostMapping("/{id:\\d+}/weekly-schedule")
    @PreAuthorize("hasRole('ADMIN')")
    public CustomResponse<Boolean> saveWeeklySchedule(@PathVariable Long id,
                                                      @RequestBody WeeklyScheduleRequest request) {
        if (!contentService.isTypeIn(id, ContentType.NOVEL)) {
            return CustomResponse.error("novel not found");
        }
        boolean result = scheduleService.replaceSchedules(id, request == null ? null : request.getItems());
        return CustomResponse.success(result);
    }

    @GetMapping("/{id:\\d+}/volumes")
    public CustomResponse<List<NovelVolume>> listVolumes(@PathVariable Long id) {
        List<NovelVolume> volumes = novelVolumeMapper.selectByNovelIdIncludeDeleted(id);
        return CustomResponse.success(volumes);
    }

    @PostMapping("/{id:\\d+}/volumes")
    public CustomResponse<Long> createVolume(@PathVariable Long id,
                                            @RequestBody VolumeUpdatePayload payload) {
        if (!contentService.isTypeIn(id, ContentType.NOVEL)) {
            return CustomResponse.error("novel not found");
        }
        String title = payload != null && StringUtils.hasText(payload.getTitle()) 
                ? payload.getTitle().trim() 
                : "新卷";
        int maxVolumeIndex = novelVolumeMapper.selectMaxVolumeIndexByNovelId(id);
        NovelVolume volume = new NovelVolume();
        volume.setNovelId(id);
        volume.setTitle(title);
        volume.setVolumeIndex(maxVolumeIndex + 1);
        volume.setSourceType(0);
        novelVolumeMapper.insert(volume);
        return CustomResponse.success("创建成功", volume.getId());
    }

    @PostMapping("/{id:\\d+}/volumes/{vid:\\d+}")
    public CustomResponse<Boolean> updateVolume(@PathVariable Long id,
                                                @PathVariable Long vid,
                                                @RequestBody VolumeUpdatePayload payload) {
        NovelVolume existed = novelVolumeMapper.selectByIdAndNovelId(vid, id);
        if (existed == null) {
            return CustomResponse.error("卷不存在");
        }
        if (payload == null) {
            return CustomResponse.error("参数不能为空");
        }
        NovelVolume update = new NovelVolume();
        update.setId(vid);
        if (StringUtils.hasText(payload.getTitle())) {
            update.setTitle(payload.getTitle().trim());
        }
        if (payload.getShelved() != null) {
            update.setIsDeleted(payload.getShelved() ? 0 : 1);
        }
        if (update.getTitle() == null && update.getIsDeleted() == null) {
            return CustomResponse.error("title or delete status is required");
        }
        return CustomResponse.success(novelVolumeMapper.updateById(update) > 0);
    }

    @DeleteMapping("/{id:\\d+}/volumes/{vid:\\d+}")
    @Transactional(rollbackFor = Exception.class)
    public CustomResponse<Boolean> deleteVolume(@PathVariable Long id,
                                                @PathVariable Long vid) {
        NovelVolume existed = novelVolumeMapper.selectByIdAndNovelId(vid, id);
        if (existed == null) {
            return CustomResponse.error("卷不存在");
        }
        // 1. 删除该卷下所有章节（含章节内容表�?
        List<NovelChapter> chapters = chapterService.listByVolume(id, vid);
        if (!chapters.isEmpty()) {
            List<Long> chapterIds = chapters.stream()
                    .map(NovelChapter::getId)
                    .filter(Objects::nonNull)
                    .collect(Collectors.toList());
            chapterService.deleteChapters(chapterIds);
        }
        // 2. 物理删除卷记�?
        int deleted = novelVolumeMapper.deletePhysicalById(vid);
        if (deleted <= 0) {
            return CustomResponse.error("failed to delete volume record");
        }
        // 3. 删除卷目录下的文件（raw/extract 等）
        try {
            storageService.deleteNovelVolume(id, vid);
        } catch (IOException e) {
            log.warn("failed to delete novel volume files, novelId={}, volumeId={}", id, vid, e);
        }
        return CustomResponse.success("删除成功", true);
    }

    @PreDestroy
    public void shutdownImportExecutor() {
        importTaskExecutor.shutdown();
    }

    private NovelImportOptions resolveImportOptions(String options) {
        if (!StringUtils.hasText(options)) {
            return new NovelImportOptions();
        }
        try {
            return objectMapper.readValue(options, NovelImportOptions.class);
        } catch (IOException e) {
            throw new IllegalArgumentException("导入参数解析失败", e);
        }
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

    private Integer toStatusCode(NovelPayload payload) {
        if (payload == null || payload.getStatus() == null) {
            return 0;
        }
        return payload.getStatus().getCode();
    }

    private Novel buildNovelFromPayload(NovelPayload payload) {
        if (payload == null) {
            return null;
        }
        Novel novel = payload.getNovel() != null ? payload.getNovel() : new Novel();
        if (novel.getId() == null && payload.getNovel() != null) {
            novel.setId(payload.getNovel().getId());
        }
        if (StringUtils.hasText(payload.getTitle())) {
            novel.setTitle(payload.getTitle());
        }
        if (StringUtils.hasText(payload.getAuthor())) {
            novel.setAuthor(payload.getAuthor());
        }
        String category = resolveCategory(payload);
        if (StringUtils.hasText(category)) {
            novel.setCategory(category);
        }
        if (payload.getStatus() != null) {
            novel.setStatus(payload.getStatus().getCode());
        }
        if (payload.getDescription() != null) {
            novel.setDescription(payload.getDescription());
        }
        return novel;
    }

    private String resolveCategory(NovelPayload payload) {
        if (payload == null) {
            return null;
        }
        if (StringUtils.hasText(payload.getCategory())) {
            return payload.getCategory().trim();
        }
        if (payload.getCategories() != null) {
            return payload.getCategories().stream()
                    .filter(StringUtils::hasText)
                    .findFirst()
                    .orElse(null);
        }
        return null;
    }

    private void replaceTags(Long novelId, NovelPayload payload) {
        if (novelId == null || payload == null) {
            return;
        }
        List<Tag> tags = resolveTags(payload);
        contentTagService.replaceTags(novelId, ContentType.NOVEL.getCode(), tags);
    }

    private List<Tag> resolveTags(NovelPayload payload) {
        if (payload == null || payload.getTags() == null) {
            return Collections.emptyList();
        }
        List<Tag> candidates = payload.getTags().stream()
                .filter(Objects::nonNull)
                .map(tag -> {
                    Tag entity = new Tag();
                    entity.setName(tag.trim());
                    return entity;
                })
                .filter(tag -> StringUtils.hasText(tag.getName()))
                .collect(Collectors.toList());
        return tagService.ensureTags(candidates);
    }

    private CustomResponse<NovelImportTaskResponse> enqueueImportTask(Long novelId,
                                                                      MultipartFile file,
                                                                      String options) {
        if (file == null || file.isEmpty()) {
            return CustomResponse.error("上传文件为空");
        }
        try {
            cleanupImportTasks();
            if (processingTaskCount() >= IMPORT_TASK_THREADS + IMPORT_TASK_QUEUE_CAPACITY) {
                return CustomResponse.error("导入任务过多，请稍后重试");
            }
            NovelImportOptions opts = resolveImportOptions(options);
            opts.setNovelId(novelId);
            Path tempFile = Files.createTempFile("novel-import-", ".upload");
            file.transferTo(tempFile.toFile());
            String originalFilename = file.getOriginalFilename();
            String contentType = file.getContentType();
            String taskId = UUID.randomUUID().toString();
            NovelImportTaskRecord task = createTaskRecord(taskId, novelId);
            try {
                importTaskExecutor.execute(() -> runImportTask(taskId, originalFilename, contentType, tempFile, opts));
            } catch (RejectedExecutionException ex) {
                novelImportTaskMapper.deleteById(task.getId());
                deleteQuietly(tempFile);
                return CustomResponse.error("导入任务过多，请稍后重试");
            }
            return CustomResponse.success(new NovelImportTaskResponse(taskId, UploadStatus.PROCESSING, null));
        } catch (Exception ex) {
            return CustomResponse.error("启动导入任务失败: " + ex.getMessage());
        }
    }

    private void runImportTask(String taskId,
                               String originalFilename,
                               String contentType,
                               Path tempFile,
                               NovelImportOptions options) {
        NovelImportTaskRecord task = getTaskByTaskId(taskId);
        if (task == null) {
            deleteQuietly(tempFile);
            return;
        }
        updateTaskProgress(task, 15);
        try {
            MultipartFile safeFile = new PathMultipartFile(originalFilename, contentType, tempFile);
            updateTaskProgress(task, 45);
            NovelImportResult result = importService.importFromFile(safeFile, options);
            updateTaskProgress(task, 95);
            completeTask(task, result);
        } catch (Exception ex) {
            String error = ex.getMessage();
            if (!StringUtils.hasText(error)) {
                error = "导入失败";
            }
            log.error("novel import task failed, taskId={}, novelId={}", taskId, task.getNovelId(), ex);
            failTask(task, error);
        } finally {
            deleteQuietly(tempFile);
            cleanupImportTasks();
        }
    }

    private NovelImportTaskStatusResponse toTaskStatus(NovelImportTaskRecord task) {
        NovelImportTaskStatusResponse response = new NovelImportTaskStatusResponse();
        response.setTaskId(task.getTaskId());
        response.setNovelId(task.getNovelId());
        response.setStatus(parseUploadStatus(task.getStatus()));
        response.setProgress(task.getProgress());
        response.setError(task.getError());
        response.setCreatedAt(toInstant(task.getCreatedAt()));
        response.setUpdatedAt(toInstant(task.getUpdatedAt()));
        response.setResult(parseTaskResult(task.getResultJson()));
        return response;
    }

    private NovelImportTaskRecord createTaskRecord(String taskId, Long novelId) {
        NovelImportTaskRecord task = new NovelImportTaskRecord();
        task.setTaskId(taskId);
        task.setNovelId(novelId);
        task.setStatus(UploadStatus.PROCESSING.name());
        task.setProgress(5);
        novelImportTaskMapper.insert(task);
        return task;
    }

    private NovelImportTaskRecord getTaskByTaskId(String taskId) {
        return novelImportTaskMapper.selectOne(
                new LambdaQueryWrapper<NovelImportTaskRecord>()
                        .eq(NovelImportTaskRecord::getTaskId, taskId)
                        .last("LIMIT 1")
        );
    }

    private void updateTaskProgress(NovelImportTaskRecord task, int progress) {
        if (task == null || task.getId() == null) {
            return;
        }
        NovelImportTaskRecord update = new NovelImportTaskRecord();
        update.setId(task.getId());
        update.setProgress(Math.max(0, Math.min(99, progress)));
        update.setStatus(UploadStatus.PROCESSING.name());
        novelImportTaskMapper.updateById(update);
    }

    private void completeTask(NovelImportTaskRecord task, NovelImportResult result) {
        if (task == null || task.getId() == null) {
            return;
        }
        NovelImportTaskRecord update = new NovelImportTaskRecord();
        update.setId(task.getId());
        update.setStatus(UploadStatus.COMPLETED.name());
        update.setProgress(100);
        try {
            update.setResultJson(objectMapper.writeValueAsString(result));
        } catch (Exception e) {
            update.setResultJson(null);
        }
        novelImportTaskMapper.updateById(update);
    }

    private void failTask(NovelImportTaskRecord task, String error) {
        if (task == null || task.getId() == null) {
            return;
        }
        NovelImportTaskRecord update = new NovelImportTaskRecord();
        update.setId(task.getId());
        update.setStatus(UploadStatus.FAILED.name());
        update.setError(error);
        novelImportTaskMapper.updateById(update);
    }

    private void cleanupImportTasks() {
        LocalDateTime expireAt = LocalDateTime.now().minus(IMPORT_TASK_TTL);
        novelImportTaskMapper.delete(new LambdaQueryWrapper<NovelImportTaskRecord>()
                .ne(NovelImportTaskRecord::getStatus, UploadStatus.PROCESSING.name())
                .lt(NovelImportTaskRecord::getUpdatedAt, expireAt));

        Integer total = novelImportTaskMapper.selectCount(null);
        int overflow = total == null ? 0 : total - IMPORT_TASK_MAX_HISTORY;
        if (overflow <= 0) {
            return;
        }
        List<NovelImportTaskRecord> oldestCompleted = novelImportTaskMapper.selectList(
                new LambdaQueryWrapper<NovelImportTaskRecord>()
                        .ne(NovelImportTaskRecord::getStatus, UploadStatus.PROCESSING.name())
                        .orderByAsc(NovelImportTaskRecord::getUpdatedAt)
                        .last("LIMIT " + overflow)
        );
        if (oldestCompleted == null || oldestCompleted.isEmpty()) {
            return;
        }
        List<Long> ids = oldestCompleted.stream()
                .map(NovelImportTaskRecord::getId)
                .filter(Objects::nonNull)
                .collect(Collectors.toList());
        if (!ids.isEmpty()) {
            novelImportTaskMapper.deleteBatchIds(ids);
        }
    }

    private long processingTaskCount() {
        Integer count = novelImportTaskMapper.selectCount(
                new LambdaQueryWrapper<NovelImportTaskRecord>()
                        .eq(NovelImportTaskRecord::getStatus, UploadStatus.PROCESSING.name())
        );
        return count == null ? 0L : count.longValue();
    }

    private UploadStatus parseUploadStatus(String value) {
        if (!StringUtils.hasText(value)) {
            return UploadStatus.PROCESSING;
        }
        try {
            return UploadStatus.valueOf(value);
        } catch (Exception ex) {
            return UploadStatus.PROCESSING;
        }
    }

    private NovelImportResult parseTaskResult(String json) {
        if (!StringUtils.hasText(json)) {
            return null;
        }
        try {
            return objectMapper.readValue(json, NovelImportResult.class);
        } catch (Exception ex) {
            return null;
        }
    }

    private Instant toInstant(LocalDateTime time) {
        if (time == null) {
            return null;
        }
        return time.atZone(java.time.ZoneId.systemDefault()).toInstant();
    }

    private void deleteQuietly(Path path) {
        if (path == null) {
            return;
        }
        try {
            Files.deleteIfExists(path);
        } catch (IOException ignore) {
        }
    }

    @Data
    public static class NovelImportTaskResponse {
        private final String taskId;
        private final UploadStatus status;
        private final String message;
    }

    @Data
    public static class NovelImportTaskStatusResponse {
        private String taskId;
        private Long novelId;
        private UploadStatus status;
        private Integer progress;
        private String error;
        private Instant createdAt;
        private Instant updatedAt;
        private NovelImportResult result;
    }

    @PostMapping("/{id:\\d+}/imports")
    public CustomResponse<NovelImportTaskResponse> startImportTask(@PathVariable Long id,
                                                                   @RequestPart("file") MultipartFile file,
                                                                   @RequestPart(value = "options", required = false) String options) {
        // #region agent log
        agentDebugLogCtl(
                "CTL1",
                "NovelController#startImportTask",
                "startImportTask called",
                "{\"novelId\":" + id
                        + ",\"fileName\":\"" + (file == null ? "" : String.valueOf(file.getOriginalFilename())) + "\""
                        + ",\"optionsPresent\":" + (options != null) + "}"
        );
        // #endregion
        return enqueueImportTask(id, file, options);
    }

    @GetMapping("/imports/{taskId}")
    public CustomResponse<NovelImportTaskStatusResponse> getImportTaskStatus(@PathVariable String taskId) {
        cleanupImportTasks();
        NovelImportTaskRecord task = getTaskByTaskId(taskId);
        if (task == null) {
            return CustomResponse.error("task not found");
        }
        return CustomResponse.success(toTaskStatus(task));
    }

    private static class PathMultipartFile implements MultipartFile {
        private final String originalFilename;
        private final String contentType;
        private final Path path;

        private PathMultipartFile(String originalFilename, String contentType, Path path) {
            this.originalFilename = originalFilename;
            this.contentType = contentType;
            this.path = path;
        }

        @Override
        public String getName() {
            return "file";
        }

        @Override
        public String getOriginalFilename() {
            return originalFilename;
        }

        @Override
        public String getContentType() {
            return contentType;
        }

        @Override
        public boolean isEmpty() {
            return getSize() <= 0;
        }

        @Override
        public long getSize() {
            try {
                return Files.size(path);
            } catch (IOException e) {
                return 0L;
            }
        }

        @Override
        public byte[] getBytes() throws IOException {
            return Files.readAllBytes(path);
        }

        @Override
        public InputStream getInputStream() throws IOException {
            return Files.newInputStream(path);
        }

        @Override
        public void transferTo(java.io.File dest) throws IOException, IllegalStateException {
            Files.copy(path, dest.toPath(), StandardCopyOption.REPLACE_EXISTING);
        }
    }

    @Data
    public static class NovelPayload {
        private Novel novel;
        private String title;
        private String author;
        private List<String> categories;
        private String category;
        private List<String> tags;
        private String description;
        private String coverUrl;
        private NovelStatusEnum status;
    }

    @Data
    public static class ChapterContentPayload {
        private String contentText;
    }

    @Data
    public static class VolumeUpdatePayload {
        private String title;
        /** 上架 true / 下架 false，下架为软删除（is_deleted=1�?*/
        private Boolean shelved;
    }

    // #region agent log
    private void agentDebugLogCtl(String hypothesisId, String location, String message, String dataJson) {
        try {
            String json = "{\"sessionId\":\"d8611c\""
                    + ",\"runId\":\"pre-fix\""
                    + ",\"hypothesisId\":\"" + hypothesisId + "\""
                    + ",\"location\":\"" + location + "\""
                    + ",\"message\":\"" + message + "\""
                    + ",\"data\":" + dataJson
                    + ",\"timestamp\":" + System.currentTimeMillis()
                    + "}";
            java.nio.file.Path debugDir = java.nio.file.Paths.get("debugLog");
            java.nio.file.Files.createDirectories(debugDir);
            java.nio.file.Path debugFile = debugDir.resolve("debug-d8611c.log");
            java.nio.file.Files.write(
                    debugFile,
                    (json + System.lineSeparator()).getBytes(java.nio.charset.StandardCharsets.UTF_8),
                    java.nio.file.StandardOpenOption.CREATE,
                    java.nio.file.StandardOpenOption.APPEND
            );
        } catch (Exception ignored) {
        }
    }
    // #endregion

    // #region agent log 835301
    private void agentDebugLog835301(String hypothesisId, String location, String message, String dataJson) {
        try {
            String json = "{\"sessionId\":\"835301\""
                    + ",\"runId\":\"pre-fix\""
                    + ",\"hypothesisId\":\"" + hypothesisId + "\""
                    + ",\"location\":\"" + location + "\""
                    + ",\"message\":\"" + message + "\""
                    + ",\"data\":" + dataJson
                    + ",\"timestamp\":" + System.currentTimeMillis()
                    + "}";
            java.nio.file.Path debugDir = java.nio.file.Paths.get("debugLog");
            java.nio.file.Files.createDirectories(debugDir);
            java.nio.file.Path debugFile = debugDir.resolve("debug-835301.log");
            java.nio.file.Files.write(
                    debugFile,
                    (json + System.lineSeparator()).getBytes(java.nio.charset.StandardCharsets.UTF_8),
                    java.nio.file.StandardOpenOption.CREATE,
                    java.nio.file.StandardOpenOption.APPEND
            );
        } catch (Exception ignored) {
        }
    }
    // #endregion
}
