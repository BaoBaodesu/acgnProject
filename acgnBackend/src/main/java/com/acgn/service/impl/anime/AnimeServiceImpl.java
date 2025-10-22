// service/impl/anime/AnimeServiceImpl.java
package com.acgn.service.impl.anime;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.acgn.common.ContentType;
import com.acgn.entity.Anime;
import com.acgn.entity.AnimeDetail;
import com.acgn.entity.Content;
import com.acgn.entity.ContentStats;
import com.acgn.mapper.AnimeDetailMapper;
import com.acgn.mapper.AnimeMapper;
import com.acgn.service.content.ContentService;
import com.acgn.service.content.ContentStatsService;
import com.acgn.service.anime.AnimeService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class AnimeServiceImpl extends ServiceImpl<AnimeMapper, Anime> implements AnimeService {

    private final AnimeDetailMapper detailMapper;
    private final ContentService contentService;
    private final ContentStatsService statsService;

    @Override
    @Transactional
    public Long createWithContent(Anime base, AnimeDetail detail, String title, String coverUrl, Integer status) {
        // 1) 写入 content，生成 ID
        Content c = new Content();
        c.setTitle(title);
        c.setCoverUrl(coverUrl);
        c.setContentType(ContentType.ANIME.getCode());
        c.setStatus(status);
        contentService.save(c);

        // 2) 默认统计
        ContentStats s = new ContentStats();
        s.setContentId(c.getId());
        s.setContentType(ContentType.ANIME.getCode());
        s.setViewCount(0L);
        s.setLikeCount(0L);
        s.setCollectCount(0L);
        s.setShareCount(0L);
        s.setCommentCount(0L);
        statsService.save(s);

        // 3) 写入 anime + detail（复用 content.id）
        base.setId(c.getId());
        save(base);
        if (detail != null) {
            detail.setAnimeId(c.getId());
            detailMapper.insert(detail);
        }
        return c.getId();
    }

    @Override
    @Transactional
    public boolean updateWithDetail(Anime base, AnimeDetail detail, String title, String coverUrl, Integer status) {
        // 同步更新 content
        Content c = new Content();
        c.setId(base.getId());
        c.setTitle(title);
        c.setCoverUrl(coverUrl);
        c.setStatus(status);
        contentService.updateById(c);

        // 更新 anime
        updateById(base);

        if (detail != null) {
            detail.setAnimeId(base.getId());
            AnimeDetail existing = detailMapper.selectById(base.getId());
            if (existing == null) {
                detailMapper.insert(detail);
            } else {
                detail.setVersion(existing.getVersion());
                detailMapper.updateById(detail);
            }
        }
        return true;
    }

    @Override
    public AnimeDetail getDetail(Long animeId) {
        return detailMapper.selectById(animeId);
    }

    @Override
    public Page<Anime> pageQuery(Page<Anime> page, String keyword, Integer status, String region) {
        LambdaQueryWrapper<Anime> qw = new LambdaQueryWrapper<>();
        boolean hasKeyword = keyword != null && !keyword.trim().isEmpty();
        boolean hasRegion = region != null && !region.trim().isEmpty();

        // 这里只按 anime 表的字段筛；若需按 content.title 模糊，请在 Controller 层做联合查询或在搜索层处理
        qw.like(hasKeyword, Anime::getTitleCn, keyword)
                .eq(status != null, Anime::getStatus, status)
                .eq(hasRegion, Anime::getRegion, region);
        return page(page, qw);
    }

    @Override
    @Transactional
    public boolean removeAll(Long id) {
        detailMapper.deleteById(id);
        // 逻辑或物理删除 content 与 stats（按你的全局逻辑删除策略选择）
        statsService.remove(new LambdaQueryWrapper<ContentStats>()
                .eq(ContentStats::getContentId, id)
                .eq(ContentStats::getContentType, ContentType.ANIME.getCode()));
        contentService.removeById(id);
        return removeById(id);
    }
}
