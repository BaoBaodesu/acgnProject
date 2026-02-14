package com.acgn.controller;

import com.acgn.common.ContentType;
import com.acgn.common.CustomResponse;
import com.acgn.common.enums.NovelStatusEnum;
import com.acgn.dto.schedule.WeeklyScheduleRequest;
import com.acgn.entity.ContentWeeklySchedule;
import com.acgn.entity.Novel;
import com.acgn.entity.NovelChapter;
import com.acgn.entity.Tag;
import com.acgn.service.content.ContentService;
import com.acgn.service.novel.NovelChapterService;
import com.acgn.service.novel.NovelImportService;
import com.acgn.service.novel.NovelService;
import com.acgn.service.novel.dto.NovelImportOptions;
import com.acgn.service.novel.dto.NovelImportResult;
import com.acgn.service.schedule.ContentWeeklyScheduleService;
import com.acgn.service.storage.dto.UploadStatus;
import com.acgn.service.notify.ContentUpdateNotifyService;
import com.acgn.service.tag.ContentTagService;
import com.acgn.service.tag.TagService;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.Data;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.time.Instant;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/admin/novel")
@RequiredArgsConstructor
@PreAuthorize("hasRole('ADMIN')")
public class NovelController {

    private final NovelService novelService;
    private final NovelChapterService chapterService;
    private final NovelImportService importService;
    private final ContentUpdateNotifyService contentUpdateNotifyService;
    private final ContentWeeklyScheduleService scheduleService;
    private final ContentService contentService;
    private final TagService tagService;
    private final ContentTagService contentTagService;
    private final ObjectMapper objectMapper;
    private final ConcurrentMap<String, NovelImportTask> importTasks = new ConcurrentHashMap<>();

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
        return CustomResponse.success("创建成功", id);
    }

    @PostMapping("/update")
    public CustomResponse<Boolean> update(@RequestBody NovelPayload payload) {
        Novel novel = buildNovelFromPayload(payload);
        if (novel == null || novel.getId() == null) {
            return CustomResponse.error("缺少小说ID");
        }
        boolean updated = novelService.updateWithContent(novel, payload.getTitle(), payload.getCoverUrl(), toStatusCode(payload));
        replaceTags(novel.getId(), payload);
        return CustomResponse.success("更新成功", updated);
    }

    @DeleteMapping("/{id:\\d+}")
    public CustomResponse<Boolean> delete(@PathVariable Long id) {
        boolean removed = novelService.removeAll(id);
        if (!removed) {
            throw new IllegalArgumentException("删除失败：记录不存在或已删除（可能是前端ID精度丢失）");
        }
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
            if (after != null && after.getNovelId() != null && after.getChapterIndex() != null) {
                java.util.Map<String, Object> extra = new java.util.LinkedHashMap<String, Object>();
                extra.put("chapterIndex", after.getChapterIndex());
                extra.put("chapterTitle", after.getTitle());
                contentUpdateNotifyService.notifyContentUpdated(
                        ContentType.NOVEL.getCode(),
                        after.getNovelId(),
                        "CH_" + after.getId(),
                        "第" + after.getChapterIndex() + "章",
                        "/novel/" + after.getNovelId() + "?chapterId=" + after.getId(),
                        extra,
                        false
                );
            }
        }
        return CustomResponse.success("更新成功", updated);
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
        boolean updated = chapterService.publishChapter(chapterId);
        if (!updated) {
            return CustomResponse.error("上架失败：章节不存在");
        }
        return CustomResponse.success("上架成功", updated);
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

    @PostMapping("/{id:\\d+}/import")
    public CustomResponse<NovelImportResult> importNovel(@PathVariable Long id,
                                                         @RequestPart("file") MultipartFile file,
                                                         @RequestPart(value = "options", required = false) String options) {
        try {
            NovelImportOptions opts = resolveImportOptions(options);
            opts.setNovelId(id);
            NovelImportResult result = importService.importFromFile(file, opts);
            return CustomResponse.success("导入完成", result);
        } catch (Exception ex) {
            return CustomResponse.error("导入失败: " + ex.getMessage());
        }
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
            return CustomResponse.error("小说不存在");
        }
        boolean result = scheduleService.replaceSchedules(id, request == null ? null : request.getItems());
        return CustomResponse.success(result);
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

    private static class NovelImportTask {
        private final String taskId;
        private final Long novelId;
        private volatile UploadStatus status;
        private volatile Integer progress;
        private volatile String error;
        private volatile Instant createdAt;
        private volatile Instant updatedAt;
        private volatile NovelImportResult result;

        private NovelImportTask(String taskId, Long novelId) {
            this.taskId = taskId;
            this.novelId = novelId;
            this.status = UploadStatus.PROCESSING;
            this.progress = 5;
            Instant now = Instant.now();
            this.createdAt = now;
            this.updatedAt = now;
        }

        static NovelImportTask processing(String taskId, Long novelId) {
            return new NovelImportTask(taskId, novelId);
        }

        void updateProgress(int value) {
            this.progress = Math.max(0, Math.min(99, value));
            this.updatedAt = Instant.now();
        }

        void complete(NovelImportResult result) {
            this.status = UploadStatus.COMPLETED;
            this.progress = 100;
            this.result = result;
            this.updatedAt = Instant.now();
        }

        void fail(String error) {
            this.status = UploadStatus.FAILED;
            this.error = error;
            this.updatedAt = Instant.now();
        }

        String getTaskId() {
            return taskId;
        }

        Long getNovelId() {
            return novelId;
        }

        UploadStatus getStatus() {
            return status;
        }

        Integer getProgress() {
            return progress;
        }

        String getError() {
            return error;
        }

        Instant getCreatedAt() {
            return createdAt;
        }

        Instant getUpdatedAt() {
            return updatedAt;
        }

        NovelImportResult getResult() {
            return result;
        }
    }

    private static class ByteArrayMultipartFile implements MultipartFile {
        private final String originalFilename;
        private final String contentType;
        private final byte[] bytes;

        private ByteArrayMultipartFile(String originalFilename, String contentType, byte[] bytes) {
            this.originalFilename = originalFilename;
            this.contentType = contentType;
            this.bytes = bytes == null ? new byte[0] : bytes;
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
            return bytes.length == 0;
        }

        @Override
        public long getSize() {
            return bytes.length;
        }

        @Override
        public byte[] getBytes() {
            return bytes;
        }

        @Override
        public InputStream getInputStream() {
            return new java.io.ByteArrayInputStream(bytes);
        }

        @Override
        public void transferTo(java.io.File dest) throws IOException, IllegalStateException {
            java.nio.file.Files.write(dest.toPath(), bytes);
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
}
