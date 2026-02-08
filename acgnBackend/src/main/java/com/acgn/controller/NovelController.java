package com.acgn.controller;

import com.acgn.common.ContentType;
import com.acgn.common.CustomResponse;
import com.acgn.common.enums.NovelStatusEnum;
import com.acgn.dto.schedule.WeeklyScheduleRequest;
import com.acgn.entity.ContentWeeklySchedule;
import com.acgn.entity.Novel;
import com.acgn.entity.NovelChapter;
import com.acgn.service.content.ContentService;
import com.acgn.service.novel.NovelChapterService;
import com.acgn.service.novel.NovelImportService;
import com.acgn.service.novel.NovelService;
import com.acgn.service.novel.dto.NovelImportOptions;
import com.acgn.service.novel.dto.NovelImportResult;
import com.acgn.service.schedule.ContentWeeklyScheduleService;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.Data;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.List;

@RestController
@RequestMapping("/novel")
@RequiredArgsConstructor
@PreAuthorize("hasRole('ADMIN')")
public class NovelController {

    private final NovelService novelService;
    private final NovelChapterService chapterService;
    private final NovelImportService importService;
    private final ContentWeeklyScheduleService scheduleService;
    private final ContentService contentService;
    private final ObjectMapper objectMapper;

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
        Long id = novelService.createWithContent(payload.getNovel(), payload.getTitle(), payload.getCoverUrl(), toStatusCode(payload));
        return CustomResponse.success("创建成功", id);
    }

    @PostMapping("/update")
    public CustomResponse<Boolean> update(@RequestBody NovelPayload payload) {
        Novel novel = payload.getNovel();
        if (novel == null || novel.getId() == null) {
            return CustomResponse.error("缺少小说ID");
        }
        boolean updated = novelService.updateWithContent(novel, payload.getTitle(), payload.getCoverUrl(), toStatusCode(payload));
        return CustomResponse.success("更新成功", updated);
    }

    @DeleteMapping("/{id:\\d+}")
    public CustomResponse<Boolean> delete(@PathVariable Long id) {
        boolean removed = novelService.removeAll(id);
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
        return CustomResponse.success("更新成功", updated);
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
        NovelImportOptions opts = resolveImportOptions(options);
        opts.setNovelId(id);
        NovelImportResult result = importService.importFromFile(file, opts);
        return CustomResponse.success("导入完成", result);
    }

    @PostMapping("/{id:\\d+}/cover")
    @PreAuthorize("hasAnyRole('ADMIN','SUPER_ADMIN')")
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

    @Data
    public static class NovelPayload {
        private Novel novel;
        private String title;
        private String coverUrl;
        private NovelStatusEnum status;
    }
}
