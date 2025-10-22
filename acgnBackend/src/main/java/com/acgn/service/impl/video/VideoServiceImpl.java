// service/impl/video/VideoServiceImpl.java
package com.acgn.service.impl.video;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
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

@Service
@RequiredArgsConstructor
public class VideoServiceImpl extends ServiceImpl<VideoMapper, Video> implements VideoService {

    private final ContentService contentService;
    private final ContentStatsService statsService;

    @Override
    @Transactional
    public Long createWithContent(Video v, String title, String coverUrl, Integer status, String region) {
        // 1) content
        Content c = new Content();
        c.setTitle(title);
        c.setCoverUrl(coverUrl);
        c.setType(2); // 2=VIDEO
        c.setStatus(status);
        c.setRegion(region);
        contentService.save(c);

        // 2) stats
        ContentStats s = new ContentStats();
        s.setContentId(c.getId());
        s.setPlayCount(0L);
        s.setLikeCount(0L);
        s.setFavoriteCount(0L);
        s.setCommentCount(0L);
        statsService.save(s);

        // 3) video
        v.setId(c.getId());
        save(v);
        return c.getId();
    }

    @Override
    @Transactional
    public boolean updateWithContent(Video v, String title, String coverUrl, Integer status, String region) {
        Content c = new Content();
        c.setId(v.getId());
        c.setTitle(title);
        c.setCoverUrl(coverUrl);
        c.setStatus(status);
        c.setRegion(region);
        contentService.updateById(c);

        return updateById(v);
    }

    @Override
    public Page<Video> pageQuery(Page<Video> page, String keyword, Integer status, Integer sourceType) {
        LambdaQueryWrapper<Video> qw = new LambdaQueryWrapper<>();
        qw.eq(status != null, Video::getStatus, status)
                .eq(sourceType != null, Video::getSourceType, sourceType);
        return page(page, qw);
    }

    @Override
    @Transactional
    public boolean removeAll(Long id) {
        // 先删业务表，再删 content/stats
        boolean ok = removeById(id);
        statsService.removeById(id);
        contentService.removeById(id);
        return ok;
    }
}
