package com.acgn.controller.admin;

import com.acgn.common.CustomResponse;
import com.acgn.dto.PageResult;
import com.acgn.dto.portal.AlbumPickerItem;
import com.acgn.dto.portal.ContentPickerItem;
import com.acgn.entity.Album;
import com.acgn.entity.Content;
import com.acgn.entity.ContentStats;
import com.acgn.mapper.AlbumMapper;
import com.acgn.mapper.ContentStatsMapper;
import com.acgn.service.content.ContentService;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.util.CollectionUtils;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/admin")
@RequiredArgsConstructor
public class ContentPickerAdminController {

    private final ContentService contentService;
    private final ContentStatsMapper contentStatsMapper;
    private final AlbumMapper albumMapper;

    @GetMapping("/content/picker")
    public CustomResponse<PageResult<ContentPickerItem>> pickContent(
            @RequestParam(value = "keyword", required = false) String keyword,
            @RequestParam(value = "contentType", required = false) Integer contentType,
            @RequestParam(value = "status", required = false) Integer status,
            @RequestParam(value = "page", required = false) Integer page,
            @RequestParam(value = "size", required = false) Integer size,
            @RequestParam(value = "sort", required = false) String sort
    ) {
        int pageNo = page == null || page < 1 ? 1 : page;
        int pageSize = size == null || size < 1 ? 10 : size;
        Page<Content> pageReq = new Page<>(pageNo, pageSize);
        QueryWrapper<Content> wrapper = new QueryWrapper<>();
        if (StringUtils.hasText(keyword)) {
            wrapper.like("title", keyword);
        }
        if (contentType != null) {
            wrapper.eq("content_type", contentType);
        }
        if (status != null) {
            wrapper.eq("status", status);
        }
        wrapper.orderByDesc("update_time");
        Page<Content> result = contentService.page(pageReq, wrapper);
        List<Content> records = result.getRecords();
        if (CollectionUtils.isEmpty(records)) {
            return CustomResponse.success(PageResult.<ContentPickerItem>empty(pageNo, pageSize));
        }
        List<Long> ids = records.stream().map(Content::getId).filter(Objects::nonNull).collect(Collectors.toList());
        Map<Long, ContentStats> statsMap = contentStatsMapper.selectList(new QueryWrapper<ContentStats>()
                        .in("content_id", ids))
                .stream()
                .collect(Collectors.toMap(ContentStats::getContentId, Function.identity(), (a, b) -> a));
        List<ContentPickerItem> items = records.stream().map(content -> {
            ContentStats stats = statsMap.get(content.getId());
            ContentPickerItem item = new ContentPickerItem();
            item.setId(content.getId());
            item.setContentType(content.getContentType());
            item.setTitle(content.getTitle());
            item.setCoverUrl(content.getCoverUrl());
            item.setUpdateTime(content.getUpdateTime());
            if (stats != null) {
                item.setViewCount(stats.getViewCount());
                item.setCollectCount(stats.getCollectCount());
                item.setLikeCount(stats.getLikeCount());
                item.setStatsText("播放 " + stats.getViewCount() + " / 收藏 " + stats.getCollectCount());
            }
            return item;
        }).collect(Collectors.toList());
        PageResult<ContentPickerItem> pageResult = new PageResult<ContentPickerItem>()
                .setTotal(result.getTotal())
                .setPage((int) result.getCurrent())
                .setPageSize((int) result.getSize())
                .setItems(items);
        return CustomResponse.success(pageResult);
    }

    @GetMapping("/album/picker")
    public CustomResponse<PageResult<AlbumPickerItem>> pickAlbum(
            @RequestParam(value = "keyword", required = false) String keyword,
            @RequestParam(value = "page", required = false) Integer page,
            @RequestParam(value = "size", required = false) Integer size
    ) {
        int pageNo = page == null || page < 1 ? 1 : page;
        int pageSize = size == null || size < 1 ? 10 : size;
        Page<Album> pageReq = new Page<>(pageNo, pageSize);
        QueryWrapper<Album> wrapper = new QueryWrapper<>();
        if (StringUtils.hasText(keyword)) {
            wrapper.like("title", keyword);
        }
        wrapper.orderByDesc("update_time");
        Page<Album> result = albumMapper.selectPage(pageReq, wrapper);
        List<Album> records = result.getRecords();
        if (CollectionUtils.isEmpty(records)) {
            return CustomResponse.success(PageResult.<AlbumPickerItem>empty(pageNo, pageSize));
        }
        List<AlbumPickerItem> items = records.stream().map(album -> {
            AlbumPickerItem item = new AlbumPickerItem();
            item.setId(album.getId());
            item.setTitle(album.getTitle());
            item.setCoverUrl(album.getCoverUrl());
            item.setUpdateTime(album.getUpdateTime());
            return item;
        }).collect(Collectors.toList());
        PageResult<AlbumPickerItem> pageResult = new PageResult<AlbumPickerItem>()
                .setTotal(result.getTotal())
                .setPage((int) result.getCurrent())
                .setPageSize((int) result.getSize())
                .setItems(items);
        return CustomResponse.success(pageResult);
    }
}
