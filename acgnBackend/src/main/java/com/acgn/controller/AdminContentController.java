package com.acgn.controller;

import com.acgn.common.CustomResponse;
import com.acgn.dto.PageResult;
import com.acgn.entity.Content;
import com.acgn.service.content.ContentRelationService;
import com.acgn.service.content.ContentService;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import lombok.Data;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/admin/content")
@RequiredArgsConstructor
public class AdminContentController {

    private final ContentService contentService;
    private final ContentRelationService contentRelationService;

    @GetMapping("/search")
    @PreAuthorize("hasAnyRole('ADMIN','SUPER_ADMIN')")
    public CustomResponse<PageResult<SimpleContentSummary>> searchContent(@RequestParam(required = false, defaultValue = "") String keyword,
                                                                          @RequestParam Integer contentType,
                                                                          @RequestParam(value = "pageNo", defaultValue = "1") int pageNo,
                                                                          @RequestParam(value = "pageSize", defaultValue = "8") int pageSize) {
        if (pageNo <= 0) {
            pageNo = 1;
        }
        // 每页最多 20 条，避免弹窗一次展示过多
        if (pageSize <= 0 || pageSize > 20) {
            pageSize = 8;
        }
        LambdaQueryWrapper<Content> qw = new LambdaQueryWrapper<Content>()
                .eq(Content::getContentType, contentType);
        if (StringUtils.hasText(keyword)) {
            qw.like(Content::getTitle, keyword.trim());
        }
        // 默认按更新时间和创建时间倒序，最新的排前面
        qw.orderByDesc(Content::getUpdateTime)
          .orderByDesc(Content::getCreateTime);

        Page<Content> page = new Page<>(pageNo, pageSize);
        contentService.page(page, qw);

        List<SimpleContentSummary> items = page.getRecords().stream().map(c -> {
            SimpleContentSummary dto = new SimpleContentSummary();
            dto.setId(c.getId() == null ? null : String.valueOf(c.getId()));
            dto.setContentType(c.getContentType());
            dto.setTitle(c.getTitle());
            dto.setCoverUrl(c.getCoverUrl());
            dto.setStatus(c.getStatus());
            return dto;
        }).collect(Collectors.toList());

        PageResult<SimpleContentSummary> result = new PageResult<SimpleContentSummary>()
                .setPage((int) page.getCurrent())
                .setPageSize((int) page.getSize())
                .setTotal(page.getTotal())
                .setItems(items);

        return CustomResponse.success(result);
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

    @Data
    public static class RelationRequest {
        private Long sourceId;
        private Integer sourceType;
        private Long targetId;
        private Integer targetType;
    }

    /**
     * 管理端内容关联搜索的简化 DTO：
     * 只暴露 ID（字符串，避免前端 JS 精度丢失）、类型、标题和封面。
     */
    @Data
    public static class SimpleContentSummary {
        private String id;
        private Integer contentType;
        private String title;
        private String coverUrl;
        private Integer status;
    }
}

