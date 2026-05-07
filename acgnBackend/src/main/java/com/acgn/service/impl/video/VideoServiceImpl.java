// service/impl/video/VideoServiceImpl.java
package com.acgn.service.impl.video;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.baomidou.mybatisplus.extension.toolkit.SqlHelper;
import com.acgn.common.ContentType;
import com.acgn.entity.Content;
import com.acgn.entity.ContentStats;
import com.acgn.entity.Video;
import com.acgn.entity.VideoEpisode;
import com.acgn.entity.VideoMedia;
import com.acgn.mapper.VideoMapper;
import com.acgn.service.cache.ContentCacheInvalidationService;
import com.acgn.service.content.ContentService;
import com.acgn.service.content.ContentStatsService;
import com.acgn.service.impl.anime.TxCallbacks;
import com.acgn.service.storage.StorageService;
import com.acgn.service.video.VideoEpisodeService;
import com.acgn.service.video.VideoMediaService;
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
    private final VideoEpisodeService episodeService;
    private final VideoMediaService mediaService;
    private final StorageService storageService;
    private final TxCallbacks txCallbacks;
    private final ContentCacheInvalidationService contentCacheInvalidationService;

    @Override
    @Transactional
    public Long createWithContent(Video v, Long contentId, String title, String coverUrl, Integer status) {
        // 场景一：复用已有的 content 记录
        if (contentId != null) {
            Content existing = contentService.getById(contentId);
            if (existing == null) {
                throw new IllegalArgumentException("关联的内容不存在");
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
            if (Objects.equals(existing.getContentType(), ContentType.ANIME.getCode())) {
                txCallbacks.runAfterCommit(() -> contentCacheInvalidationService.evictAnime(contentId));
            }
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

        Content existing = contentService.getById(targetId);
        final String oldCover = existing != null ? existing.getCoverUrl() : null;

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

        boolean updated = updateById(v);

        final String newCover = org.springframework.util.StringUtils.hasText(coverUrl)
                ? coverUrl
                : oldCover;
        if (updated && shouldDeleteOldCover(oldCover, newCover)) {
            boolean stillReferenced = contentService.lambdaQuery()
                    .eq(Content::getCoverUrl, oldCover)
                    .ne(Content::getId, targetId)
                    .count() > 0;
            if (!stillReferenced) {
                txCallbacks.runAfterCommit(() -> storageService.deleteCoverByUrl(oldCover));
            }
        }
        if (updated && existing != null && Objects.equals(existing.getContentType(), ContentType.ANIME.getCode())) {
            txCallbacks.runAfterCommit(() -> contentCacheInvalidationService.evictAnime(targetId));
        }

        return updated;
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

        Video existingVideo = this.getById(id);
        Content content = contentService.getById(id);
        final boolean isAnimeContent = content != null && Objects.equals(content.getContentType(), ContentType.ANIME.getCode());
        final String oldCover = content != null ? content.getCoverUrl() : null;
        final boolean existed = existingVideo != null || content != null;

        // 删除媒资与分集记录
        mediaService.remove(new LambdaQueryWrapper<VideoMedia>()
                .eq(VideoMedia::getContentId, id));
        episodeService.remove(new LambdaQueryWrapper<VideoEpisode>()
                .eq(VideoEpisode::getContentId, id));

        // 先删 video 主表（包含逻辑删除和物理删除）
        this.removeByIdForce(id);

        // 若内容归属番剧，则仅清理视频信息，保留番剧的 Content/封面
        if (!isAnimeContent) {
            // 再删统计
            statsService.remove(new LambdaQueryWrapper<ContentStats>()
                    .eq(ContentStats::getContentId, id));

            // 最后删 content
            contentService.removeByIdForce(id);

            if (existed && shouldDeleteOldCover(oldCover, null)) {
                boolean stillReferenced = contentService.lambdaQuery()
                        .eq(Content::getCoverUrl, oldCover)
                        .ne(Content::getId, id)
                        .count() > 0;
                if (!stillReferenced) {
                    txCallbacks.runAfterCommit(() -> storageService.deleteCoverByUrl(oldCover));
                }
            }
        }

        if (existed) {
            txCallbacks.runAfterCommit(() -> storageService.deleteVideosByContentId(id));
            if (isAnimeContent) {
                txCallbacks.runAfterCommit(() -> contentCacheInvalidationService.evictAnime(id));
            }
        }

        return existed;
    }

    private boolean shouldDeleteOldCover(String oldCover, String newCover) {
        if (!org.springframework.util.StringUtils.hasText(oldCover)) {
            return false;
        }
        if (newCover == null) {
            // 删除视频时调用，若没有新封面则直接尝试删除旧封面
            return true;
        }
        return org.springframework.util.StringUtils.hasText(newCover)
                && !java.util.Objects.equals(oldCover, newCover);
    }

    @Override
    public boolean removeByIdForce(Long id) {
        if (id == null) {
            return false;
        }
        return SqlHelper.retBool(this.getBaseMapper().deletePhysicalById(id));
    }
}
