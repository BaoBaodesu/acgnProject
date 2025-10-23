// service/impl/video/VideoServiceImpl.java
package com.acgn.service.impl.video;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.acgn.common.ContentType;
import com.acgn.entity.Content;
import com.acgn.entity.ContentStats;
import com.acgn.entity.Video;
import com.acgn.mapper.VideoMapper;
import com.acgn.service.content.ContentService;
import com.acgn.service.content.ContentStatsService;
import com.acgn.service.video.VideoService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class VideoServiceImpl extends ServiceImpl<VideoMapper, Video> implements VideoService {

    private final ContentService contentService;
    private final ContentStatsService statsService;


    @Override
    @Transactional
    public Long createWithContent(Video v, Long contentId, String title, String coverUrl, Integer status) {
        // 场景一：复用已有的 content 记录
        if (contentId != null) {
            Content existing = contentService.getById(contentId);
            if (existing == null) {
                throw new IllegalArgumentException("关联的内容不存在");
            }
            if (!Objects.equals(existing.getContentType(), ContentType.ANIME.getCode())
                    && !Objects.equals(existing.getContentType(), ContentType.VIDEO.getCode())) {
                throw new IllegalArgumentException("仅允许关联番剧或视频类型的内容");
            }
            if (getById(contentId) != null) {
                throw new IllegalArgumentException("该内容已存在视频信息");
            }

            // 同步必要的 content 字段
            Content update = new Content();
            update.setId(contentId);
            if (org.springframework.util.StringUtils.hasText(title)) {
                update.setTitle(title);
            }
            if (org.springframework.util.StringUtils.hasText(coverUrl)) {
                update.setCoverUrl(coverUrl);
            }
            if (status != null) {
                update.setStatus(status);
            }
            contentService.updateById(update);

            // 建立 video 记录，id 与 content 对齐
            v.setId(contentId);
            v.setStatus(status);
            save(v);
            return contentId;
        }

        // 场景二：新建 content + stats + video
        Content c = new Content();
        c.setTitle(title);
        c.setCoverUrl(coverUrl);
        c.setContentType(ContentType.VIDEO.getCode());
        c.setStatus(status);
        contentService.save(c);

        ContentStats s = new ContentStats();
        s.setContentId(c.getId());
        s.setContentType(ContentType.VIDEO.getCode());
        s.setViewCount(0L);
        s.setLikeCount(0L);
        s.setCollectCount(0L);
        s.setShareCount(0L);
        s.setCommentCount(0L);
        statsService.save(s);

        v.setId(c.getId());
        v.setStatus(status);
        save(v);
        return c.getId();
    }

    @Override
    @Transactional
    public boolean updateWithContent(Video v, Long contentId, String title, String coverUrl, Integer status) {
        Long targetId = contentId != null ? contentId : v.getId();
        if (targetId == null) {
            throw new IllegalArgumentException("缺少视频ID");
        }
        v.setId(targetId);

        Content c = new Content();
        c.setId(targetId);
        if (org.springframework.util.StringUtils.hasText(title)) {
            c.setTitle(title);
        }
        if (org.springframework.util.StringUtils.hasText(coverUrl)) {
            c.setCoverUrl(coverUrl);
        }
        if (status != null) {
            c.setStatus(status);
            v.setStatus(status);
        }
        contentService.updateById(c);

        return updateById(v);
    }

    @Override
    public Page<Video> pageQuery(Page<Video> page, String keyword, Integer status, Integer sourceType) {
        LambdaQueryWrapper<Video> qw = new LambdaQueryWrapper<>();
        qw.eq(status != null, Video::getStatus, status)
                .eq(sourceType != null, Video::getSourceType, sourceType);

        if (keyword != null && !keyword.trim().isEmpty()) {
            List<Long> contentIds = contentService.lambdaQuery()
                    .select(Content::getId)
                    .eq(Content::getContentType, ContentType.VIDEO.getCode())
                    .like(Content::getTitle, keyword)
                    .list()
                    .stream()
                    .map(Content::getId)
                    .collect(Collectors.toList());

            if (contentIds.isEmpty()) {
                page.setRecords(Collections.emptyList());
                page.setTotal(0);
                return page;
            }
            qw.in(Video::getId, contentIds);
        }

        return this.page(page, qw);
    }

    @Override
    @Transactional
    public boolean removeAll(Long id) {
        if (id == null) {
            throw new IllegalArgumentException("缺少ID");
        }
        // 先删 video 主表
        boolean okVideo = this.removeById(id);

        // 再删统计
        boolean okStats = statsService.remove(new LambdaQueryWrapper<ContentStats>()
                .eq(ContentStats::getContentId, id)
                .eq(ContentStats::getContentType, ContentType.VIDEO.getCode()));

        // 最后删 content
        boolean okContent = contentService.removeById(id);

        return okVideo && okStats && okContent;
    }
}
