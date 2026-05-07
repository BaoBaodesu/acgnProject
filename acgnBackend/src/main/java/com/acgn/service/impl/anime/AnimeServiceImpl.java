// src/main/java/com/acgn/service/impl/anime/AnimeServiceImpl.java
package com.acgn.service.impl.anime;

import com.acgn.entity.*;
import com.acgn.service.tag.ContentTagService;
import com.acgn.service.tag.TagService;
import com.acgn.service.video.VideoEpisodeService;
import com.acgn.service.video.VideoMediaService;
import com.acgn.service.video.VideoService;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.acgn.common.ContentType;
import com.acgn.mapper.AnimeDetailMapper;
import com.acgn.mapper.AnimeMapper;
import com.acgn.service.anime.AnimeService;
import com.acgn.service.cache.ContentCacheInvalidationService;
import com.acgn.service.content.ContentService;
import com.acgn.service.content.ContentStatsService;
import com.acgn.service.schedule.ContentWeeklyScheduleService;
import com.acgn.service.storage.StorageService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.CollectionUtils;
import org.springframework.util.StringUtils;

import java.util.Collections;
import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class AnimeServiceImpl extends ServiceImpl<AnimeMapper, Anime> implements AnimeService {

    private static final int MAX_TAGS_PER_ANIME = 4;

    private final AnimeDetailMapper detailMapper;
    private final ContentService contentService;
    private final ContentStatsService statsService;
    private final VideoService videoService;
    private final VideoEpisodeService episodeService;
    private final VideoMediaService mediaService;
    private final TagService tagService;
    private final ContentTagService contentTagService;
    private final ContentWeeklyScheduleService scheduleService;
    private final ContentCacheInvalidationService contentCacheInvalidationService;

    // 用于删除旧封面文件
    private final StorageService storageService;
    private final TxCallbacks txCallbacks; // 若项目中没有，见文末最小实现

    @Override
    @Transactional
    public Long createWithContent(Anime base, AnimeDetail detail, String title, String coverUrl, Integer status, List<Tag> tags) {
        List<Tag> resolvedTags = tagService.ensureTags(tags, MAX_TAGS_PER_ANIME);
        // 1) content
        Content c = new Content();
        c.setTitle(title);
        c.setCoverUrl(coverUrl);
        c.setContentType(ContentType.ANIME.getCode());
        c.setStatus(status);
        contentService.save(c);

        // 2) 初始化统计
        ContentStats s = new ContentStats();
        s.setContentId(c.getId());
        s.setContentType(ContentType.ANIME.getCode());
        s.setViewCount(0L);
        s.setLikeCount(0L);
        s.setCollectCount(0L);
        s.setShareCount(0L);
        s.setCommentCount(0L);
        statsService.save(s);

        // 3) anime + detail（复用 content.id）
        base.setId(c.getId());
        this.save(base);
        if (detail != null) {
            detail.setAnimeId(c.getId());
            detail.setTags(joinTagNames(resolvedTags));
            detailMapper.insert(detail);
        }
        contentTagService.replaceTags(c.getId(), ContentType.ANIME.getCode(), resolvedTags);
        contentCacheInvalidationService.evictAnime(c.getId());
        return c.getId();
    }

    @Override
    @Transactional
    public boolean updateWithDetail(Anime base, AnimeDetail detail, String title, String coverUrl, Integer status, List<Tag> tags) {
        List<Tag> resolvedTags = tagService.ensureTags(tags, MAX_TAGS_PER_ANIME);
        final Long id = base.getId();
        // 0) 读取旧封面
        Content old = contentService.getById(id);
        final String oldCover = (old != null) ? old.getCoverUrl() : null;

        // 1) 更新 content
        Content c = new Content();
        c.setId(id);
        c.setTitle(title);
        c.setCoverUrl(coverUrl);
        c.setStatus(status);
        contentService.updateById(c);

        // 2) 更新 anime
        this.updateById(base);

        // 3) upsert detail
        if (detail != null) {
            detail.setAnimeId(id);
            detail.setTags(joinTagNames(resolvedTags));
            AnimeDetail exist = detailMapper.selectById(id);
            if (exist == null) {
                detailMapper.insert(detail);
            } else {
                detailMapper.updateById(detail);
            }
        }

        contentTagService.replaceTags(id, ContentType.ANIME.getCode(), resolvedTags);

        // 4) 提交后删除旧封面（引用校验）
        final String newCover = coverUrl;
        if (shouldDeleteOldCover(oldCover, newCover)) {
            boolean stillReferenced = contentService.lambdaQuery()
                    .eq(Content::getCoverUrl, oldCover)
                    .ne(Content::getId, id)
                    .count() > 0;
            if (!stillReferenced) {
                txCallbacks.runAfterCommit(new Runnable() {
                    @Override
                    public void run() {
                        storageService.deleteCoverByUrl(oldCover);
                    }
                });
            }
        }
        contentCacheInvalidationService.evictAnime(id);
        return true;
    }

    private boolean shouldDeleteOldCover(String oldCover, String newCover) {
        return oldCover != null && !oldCover.isEmpty()
                && newCover != null && !newCover.isEmpty()
                && !oldCover.equals(newCover);
    }

    @Override
    public AnimeDetail getDetail(Long animeId) {
        AnimeDetail detail = detailMapper.selectById(animeId);
        List<Tag> tags = contentTagService.listTags(animeId, ContentType.ANIME.getCode());
        if (detail != null) {
            detail.setTagList(tags);
            detail.setTags(joinTagNames(tags));
        }
        return detail;
    }

    @Override
    public Page<Anime> pageQuery(Page<Anime> page, String keyword, Integer status, String region, boolean includeAll) {
        LambdaQueryWrapper<Anime> qw = new LambdaQueryWrapper<Anime>();
        boolean hasKeyword = keyword != null && !keyword.trim().isEmpty();
        boolean hasRegion = region != null && !region.trim().isEmpty();

        qw.like(hasKeyword, Anime::getTitleCn, keyword)
                .eq(status != null, Anime::getStatus, status)
                .in(status == null && !includeAll, Anime::getStatus, java.util.Arrays.asList(1, 2))
                .eq(hasRegion, Anime::getRegion, region)
                .orderByDesc(Anime::getUpdateTime)
                .orderByDesc(Anime::getCreateTime)
                .orderByDesc(Anime::getId);

        return this.page(page, qw);
    }

    @Override
    @Transactional
    public boolean updateShelfStatus(Long id, boolean online) {
        if (id == null) {
            return false;
        }
        Anime anime = this.getById(id);
        if (anime == null) {
            return false;
        }

        anime.setStatus(online ? 1 : 3);
        this.updateById(anime);

        if (online) {
            contentService.restoreById(id, 1);
        } else {
            contentService.markDeletedById(id);
        }
        contentCacheInvalidationService.evictAnime(id);
        return true;
    }

    @Override
    @Transactional
    public boolean removeAll(Long id) {
        // 0) 记录旧数据
        Content content = contentService.getById(id);
        Anime anime = this.getById(id);
        Video video = videoService.getById(id);
        final String oldCover = (content != null) ? content.getCoverUrl() : null;
        final boolean existed = content != null || anime != null || video != null;
        final boolean hasVideo = video != null;

        // 1) 删 detail 与 anime 本体
        detailMapper.deleteById(id);
        if (anime != null) {
            this.removeById(id);
        }

        // 2) 若没有关联视频，再执行彻底删除（保留有视频的数据及文件）
        if (!hasVideo) {
            // 删除关联的视频信息、分集和媒资（无视频时清理残留）
            videoService.removeByIdForce(id);
            mediaService.remove(new LambdaQueryWrapper<VideoMedia>()
                    .eq(VideoMedia::getContentId, id));
            episodeService.remove(new LambdaQueryWrapper<VideoEpisode>()
                    .eq(VideoEpisode::getContentId, id));

            // 删统计
            statsService.remove(new LambdaQueryWrapper<ContentStats>()
                    .eq(ContentStats::getContentId, id));

            // 删标签关联
            contentTagService.replaceTags(id, ContentType.ANIME.getCode(), Collections.emptyList());

            // 删更新计划（外键 fk_cws_content 引用 content，必须先删子表）
            scheduleService.remove(new LambdaQueryWrapper<ContentWeeklySchedule>()
                    .eq(ContentWeeklySchedule::getContentId, id));

            // 删 content
            contentService.removeByIdForce(id);

            // 提交后删物理文件（若无其他引用）
            if (existed) {
                if (oldCover != null && !oldCover.isEmpty()) {
                    boolean stillReferenced = contentService.lambdaQuery()
                            .eq(Content::getCoverUrl, oldCover)
                            .ne(Content::getId, id)
                            .count() > 0;
                    if (!stillReferenced) {
                        txCallbacks.runAfterCommit(new Runnable() {
                            @Override
                            public void run() {
                                storageService.deleteCoverByUrl(oldCover);
                            }
                        });
                    }
                }
                txCallbacks.runAfterCommit(new Runnable() {
                    @Override
                    public void run() {
                        storageService.deleteVideosByContentId(id);
                    }
                });
            }
        }

        if (existed) {
            contentCacheInvalidationService.evictAnime(id);
        }
        return existed;
    }

    private String joinTagNames(List<Tag> tags) {
        if (CollectionUtils.isEmpty(tags)) {
            return null;
        }
        return tags.stream()
                .map(Tag::getName)
                .filter(StringUtils::hasText)
                .map(String::trim)
                .filter(name -> !name.isEmpty())
                .distinct()
                .collect(Collectors.joining(","));
    }
}
