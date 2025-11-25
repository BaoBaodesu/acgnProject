package com.acgn.controller;

import com.acgn.common.CustomResponse;
import com.acgn.entity.Novel;
import com.acgn.entity.NovelChapter;
import com.acgn.service.novel.NovelChapterService;
import com.acgn.service.novel.NovelImportService;
import com.acgn.service.novel.NovelService;
import com.acgn.service.novel.dto.NovelImportOptions;
import com.acgn.service.novel.dto.NovelImportResult;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import lombok.Data;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

@RestController
@RequestMapping("/admin/novel")
@RequiredArgsConstructor
@PreAuthorize("hasRole('ADMIN')")
public class NovelAdminController {

    private final NovelService novelService;
    private final NovelChapterService chapterService;
    private final NovelImportService importService;

    @GetMapping("/page")
    public CustomResponse<Page<Novel>> page(@RequestParam(defaultValue = "1") long pageNum,
                                            @RequestParam(defaultValue = "10") long pageSize,
                                            @RequestParam(required = false) String title,
                                            @RequestParam(required = false) String author,
                                            @RequestParam(required = false) Integer status,
                                            @RequestParam(required = false) String category) {
        Page<Novel> page = novelService.pageQuery(new Page<>(pageNum, pageSize), title, author, status, category);
        return CustomResponse.success(page);
    }

    @PostMapping("/save")
    public CustomResponse<Long> save(@RequestBody NovelPayload payload) {
        Long id = novelService.createWithContent(payload.getNovel(), payload.getTitle(), payload.getCoverUrl(), payload.getStatus());
        return CustomResponse.success("创建成功", id);
    }

    @PostMapping("/update")
    public CustomResponse<Boolean> update(@RequestBody NovelPayload payload) {
        Novel novel = payload.getNovel();
        if (novel == null || novel.getId() == null) {
            return CustomResponse.error("缺少小说ID");
        }
        boolean updated = novelService.updateWithContent(novel, payload.getTitle(), payload.getCoverUrl(), payload.getStatus());
        return CustomResponse.success("更新成功", updated);
    }

    @DeleteMapping("/{id}")
    public CustomResponse<Boolean> delete(@PathVariable Long id) {
        boolean removed = novelService.removeAll(id);
        return CustomResponse.success("删除成功", removed);
    }

    @GetMapping("/{id}/chapters")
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

    @PostMapping("/{id}/chapters/reorder")
    public CustomResponse<Boolean> reorder(@PathVariable Long id, @RequestBody List<Long> chapterIds) {
        boolean result = chapterService.reorderChapters(id, chapterIds);
        return CustomResponse.success(result);
    }

    @PostMapping("/{id}/import")
    public CustomResponse<NovelImportResult> importNovel(@PathVariable Long id,
                                                         @RequestPart("file") MultipartFile file,
                                                         @RequestPart(value = "options", required = false) NovelImportOptions options) {
        NovelImportOptions opts = options != null ? options : new NovelImportOptions();
        opts.setNovelId(id);
        NovelImportResult result = importService.importFromFile(file, opts);
        return CustomResponse.success("导入完成", result);
    }

    @Data
    public static class NovelPayload {
        private Novel novel;
        private String title;
        private String coverUrl;
        private Integer status;
    }
}
