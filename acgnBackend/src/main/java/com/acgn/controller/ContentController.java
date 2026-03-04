package com.acgn.controller;

import com.acgn.common.CustomResponse;
import com.acgn.entity.Content;
import com.acgn.service.content.ContentRelationService;
import com.acgn.service.content.ContentService;
import com.acgn.service.storage.StorageService;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import lombok.Data;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.Collections;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/content")
@RequiredArgsConstructor
public class ContentController {

    private final ContentService contentService;
    private final ContentRelationService contentRelationService;
    private final StorageService storageService;

    @GetMapping("/{id:\\d+}")
    public Content getContent(@PathVariable Long id) {
        return contentService.getById(id);
    }

    @PostMapping("/upload/cover")
    public CustomResponse<String> uploadCover(@RequestParam("file") MultipartFile file,
                                              @RequestParam(value = "type", required = false) String type,
                                              @RequestParam(value = "contentId", required = false) Long contentId,
                                              @RequestParam(value = "title", required = false) String title) {
        if (file == null || file.isEmpty()) {
            return CustomResponse.error("上传文件为空");
        }
        try {
            String inferredTitle = title;
            if (!StringUtils.hasText(inferredTitle) && contentId != null) {
                Content content = contentService.getById(contentId);
                if (content != null && StringUtils.hasText(content.getTitle())) {
                    inferredTitle = content.getTitle();
                }
            }
            String url = storageService.saveCover(file, normalizeType(type), contentId, inferredTitle);
            return CustomResponse.success("上传成功", url);
        } catch (IOException e) {
            return CustomResponse.error("上传失败: " + e.getMessage());
        }
    }

    // =================== 内容关联 ===================

    @GetMapping("/{id:\\d+}/relations")
    public CustomResponse<List<Map<String, Object>>> getRelations(@PathVariable Long id) {
        return CustomResponse.success(contentRelationService.getRelations(id));
    }

    @PostMapping("/relation")
    @PreAuthorize("hasAnyRole('ADMIN','SUPER_ADMIN')")
    public CustomResponse<Void> setRelation(@RequestBody RelationRequest req) {
        contentRelationService.setRelation(req.getSourceId(), req.getSourceType(),
                req.getTargetId(), req.getTargetType());
        return CustomResponse.success();
    }

    @DeleteMapping("/relation")
    @PreAuthorize("hasAnyRole('ADMIN','SUPER_ADMIN')")
    public CustomResponse<Void> removeRelation(@RequestParam Long sourceId,
                                               @RequestParam Integer sourceType,
                                               @RequestParam Integer targetType) {
        contentRelationService.removeRelation(sourceId, sourceType, targetType);
        return CustomResponse.success();
    }

    @GetMapping("/search")
    @PreAuthorize("hasAnyRole('ADMIN','SUPER_ADMIN')")
    public CustomResponse<List<Content>> searchContent(@RequestParam String keyword,
                                                       @RequestParam Integer contentType) {
        if (!StringUtils.hasText(keyword)) {
            return CustomResponse.success(Collections.emptyList());
        }
        LambdaQueryWrapper<Content> qw = new LambdaQueryWrapper<Content>()
                .eq(Content::getContentType, contentType)
                .eq(Content::getIsDeleted, 0)
                .like(Content::getTitle, keyword.trim())
                .last("LIMIT 20");
        return CustomResponse.success(contentService.list(qw));
    }

    @Data
    public static class RelationRequest {
        private Long sourceId;
        private Integer sourceType;
        private Long targetId;
        private Integer targetType;
    }

    private String normalizeType(String raw) {
        if (!StringUtils.hasText(raw)) {
            return "general";
        }
        String lowered = raw.trim().toLowerCase();
        if (lowered.startsWith("anime")) {
            return "anime";
        }
        if (lowered.startsWith("video")) {
            return "video";
        }
        if (lowered.startsWith("comic") || lowered.startsWith("manga")) {
            return "comic";
        }
        return lowered;
    }
}
