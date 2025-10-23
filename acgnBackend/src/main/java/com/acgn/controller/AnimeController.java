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

    @PostMapping
    public Long create(@RequestBody CreateAnimeReq req) {
        Anime a = req.toAnime();
        AnimeDetail d = req.toDetail();
        return animeService.createWithContent(a, d, req.getTitle(), req.getCoverUrl(), req.getStatus());
    }

    @PutMapping("/{id}")
    public boolean update(@PathVariable Long id, @RequestBody UpdateAnimeReq req) {
        Anime a = req.toAnime();
        a.setId(id);
        AnimeDetail d = req.toDetail();
        return animeService.updateWithDetail(a, d, req.getTitle(), req.getCoverUrl(), req.getStatus());
    }

    @GetMapping("/{id}")
    public AnimeWithDetail get(@PathVariable Long id) {
        Anime base = animeService.getById(id);
        AnimeDetail detail = animeService.getDetail(id);
        AnimeWithDetail vo = new AnimeWithDetail();
        vo.setBase(base);
        vo.setDetail(detail);
        return vo;
    }

    @GetMapping("/{id}/episodes")
    public List<EpisodeWithSources> listEpisodes(@PathVariable Long id) {
        List<VideoEpisode> episodes = episodeService.lambdaQuery()
                .eq(VideoEpisode::getContentId, id)
                .orderByAsc(VideoEpisode::getEpNo)
                .list();
        if (episodes.isEmpty()) {
            return Collections.emptyList();
        }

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

    @GetMapping
    public Page<Anime> page(@RequestParam(defaultValue = "1") long pageNum,
                            @RequestParam(defaultValue = "10") long pageSize,
                            @RequestParam(required = false) String keyword,
                            @RequestParam(required = false) Integer status,
                            @RequestParam(required = false) String region) {
        return animeService.pageQuery(new Page<Anime>(pageNum, pageSize), keyword, status, region);
    }

    @DeleteMapping("/{id}")
    public boolean delete(@PathVariable Long id) {
        return animeService.removeAll(id);
    }

    @Data
    public static class CreateAnimeReq {
        private String title;
        private String coverUrl;
        private Integer status;
        private String region;
        private String titleCn;
        private String titleJp;
        private String titleEn;
        private String type;
        private Integer totalEpisodes;
        private String releaseDate; // yyyy-MM-dd

        private String summary;
        private String director;
        private String producer;
        private String studio;
        private String mainCharacters;
        private String mainCv;
        private String tags;

        public Anime toAnime() {
            Anime a = new Anime();
            a.setTitleCn(titleCn);
            a.setTitleJp(titleJp);
            a.setTitleEn(titleEn);
            a.setType(type);
            a.setTotalEpisodes(totalEpisodes);
            a.setRegion(region);
            a.setStatus(status);
            if (releaseDate != null && !releaseDate.trim().isEmpty()) {
                a.setReleaseDate(java.time.LocalDate.parse(releaseDate));
            }
            return a;
        }

        public AnimeDetail toDetail() {
            AnimeDetail d = new AnimeDetail();
            d.setSummary(summary);
            d.setDirector(director);
            d.setProducer(producer);
            d.setStudio(studio);
            d.setMainCharacters(mainCharacters);
            d.setMainCv(mainCv);
            d.setTags(tags);
            return d;
        }
    }

    public static class UpdateAnimeReq extends CreateAnimeReq {}

    @Data
    public static class AnimeWithDetail {
        private Anime base;
        private AnimeDetail detail;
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
