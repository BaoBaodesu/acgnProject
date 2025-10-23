// controller/AnimeController.java
package com.acgn.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.acgn.entity.Anime;
import com.acgn.entity.AnimeDetail;
import com.acgn.entity.VideoEpisode;
import com.acgn.entity.VideoMedia;
import com.acgn.service.anime.AnimeService;
import com.acgn.service.video.VideoEpisodeService;
import com.acgn.service.video.VideoMediaService;
import lombok.Data;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/anime")
@RequiredArgsConstructor
public class AnimeController {

    private final AnimeService animeService;
    private final VideoEpisodeService episodeService;
    private final VideoMediaService mediaService;

    // ============ CRUD ============

    @PostMapping
    public Long create(@RequestBody CreateAnimeReq req) {
        // 前端按照 { anime:{...}, detail:{...}, title, coverUrl, status } 发送
        if (req.getAnime() == null || req.getDetail() == null) {
            throw new IllegalArgumentException("anime/detail 不能为空");
        }
        // Service 内部会生成 content.id，并复用为 anime.id / anime_detail.anime_id
        return animeService.createWithContent(
                req.getAnime(),
                req.getDetail(),
                req.getTitle(),
                req.getCoverUrl(),
                req.getStatus()
        );
    }

    @PutMapping("/{id}")
    public boolean update(@PathVariable Long id, @RequestBody UpdateAnimeReq req) {
        if (req.getAnime() == null || req.getDetail() == null) {
            throw new IllegalArgumentException("anime/detail 不能为空");
        }
        // 关键：把 path 里的 id 设置到 Anime/AnimeDetail 上
        Anime a = req.getAnime();
        a.setId(id);

        AnimeDetail d = req.getDetail();
        d.setAnimeId(id);

        return animeService.updateWithDetail(
                a, d,
                req.getTitle(),
                req.getCoverUrl(),
                req.getStatus()
        );
    }

    @GetMapping("/{id}")
    public AnimeWithDetail get(@PathVariable Long id) {
        Anime base = animeService.getById(id);
        AnimeDetail detail = animeService.getDetail(id);
        AnimeWithDetail vo = new AnimeWithDetail();
        String sid = String.format("%06d", Math.floorMod(id, 1_000_000L));
        vo.setBase(base);
        vo.setDetail(detail);
        return vo;
    }

    @GetMapping
    public Page<Anime> page(@RequestParam(defaultValue = "1") long pageNum,
                            @RequestParam(defaultValue = "10") long pageSize,
                            @RequestParam(required = false) String keyword,
                            @RequestParam(required = false) Integer status,
                            @RequestParam(required = false) String region) {
        // 返回 Page<Anime>，前端再通过 /content/{id} 补标题/封面/内容状态
        return animeService.pageQuery(new Page<>(pageNum, pageSize), keyword, status, region);
    }

    @DeleteMapping("/{id}")
    public boolean delete(@PathVariable Long id) {
        return animeService.removeAll(id);
    }

    // ============ Episodes / Media（原样保留） ============

    @GetMapping("/{id}/episodes")
    public List<EpisodeWithSources> listEpisodes(@PathVariable Long id) {
        List<VideoEpisode> episodes = episodeService.lambdaQuery()
                .eq(VideoEpisode::getContentId, id)
                .orderByAsc(VideoEpisode::getEpNo)
                .list();
        if (episodes.isEmpty()) return Collections.emptyList();

        List<Long> episodeIds = episodes.stream().map(VideoEpisode::getId).collect(Collectors.toList());
        Map<Long, List<VideoMedia>> mediaMap = mediaService.lambdaQuery()
                .in(VideoMedia::getEpisodeId, episodeIds)
                .list()
                .stream()
                .collect(Collectors.groupingBy(VideoMedia::getEpisodeId));

        return episodes.stream().map(ep -> {
            EpisodeWithSources dto = new EpisodeWithSources();
            dto.setId(ep.getId());
            dto.setContentId(ep.getContentId());
            dto.setEpNo(ep.getEpNo());
            dto.setTitle(ep.getTitle());
            dto.setDurationSeconds(ep.getDurationSeconds());
            dto.setPublishTime(ep.getPublishTime());
            dto.setStatus(ep.getStatus());
            List<MediaInfo> mediaList = mediaMap.getOrDefault(ep.getId(), Collections.emptyList())
                    .stream().map(this::toMediaInfo).collect(Collectors.toList());
            dto.setSources(mediaList);
            return dto;
        }).collect(Collectors.toList());
    }

    private MediaInfo toMediaInfo(VideoMedia media) {
        MediaInfo info = new MediaInfo();
        info.setId(media.getId());
        info.setEpisodeId(media.getEpisodeId());
        info.setQuality(media.getQuality());
        info.setCodec(media.getCodec());
        info.setBitrateKbps(media.getBitrateKbps());
        info.setUrl(media.getUrl());
        info.setSizeBytes(media.getSizeBytes());
        info.setStatus(media.getStatus());
        info.setCreateTime(media.getCreateTime());
        return info;
    }

    // ============ DTOs ============

    @Data
    public static class CreateAnimeReq {
        // Content 用
        private String title;
        private String coverUrl;
        private Integer status;
        // 关键：与前端保持一致的嵌套实体
        private Anime anime;         // com.acgn.entity.Anime  (IdType.INPUT, releaseDate: LocalDate)
        private AnimeDetail detail;  // com.acgn.entity.AnimeDetail (PK: anime_id)
    }
    public static class UpdateAnimeReq extends CreateAnimeReq {}

    @Data
    public static class AnimeWithDetail {
        private Anime base;
        private AnimeDetail detail;
        private String shortId;
    }

    @Data
    public static class EpisodeWithSources {
        private Long id;
        private Long contentId;
        private Integer epNo;
        private String title;
        private Integer durationSeconds;
        private LocalDateTime publishTime;
        private Integer status;
        private List<MediaInfo> sources;
    }

    @Data
    public static class MediaInfo {
        private Long id;
        private Long episodeId;
        private String quality;
        private String codec;
        private Integer bitrateKbps;
        private String url;
        private Long sizeBytes;
        private Integer status;
        private LocalDateTime createTime;
    }
}
