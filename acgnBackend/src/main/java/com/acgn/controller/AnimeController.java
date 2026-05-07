// controller/AnimeController.java
package com.acgn.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.acgn.entity.Anime;
import com.acgn.entity.AnimeDetail;
import com.acgn.common.ContentType;
import com.acgn.common.CustomResponse;
import com.acgn.dto.schedule.WeeklyScheduleRequest;
import com.acgn.entity.ContentWeeklySchedule;
import com.acgn.entity.Tag;
import com.acgn.entity.VideoEpisode;
import com.acgn.entity.VideoMedia;
import com.acgn.service.anime.AnimeService;
import com.acgn.service.cache.PortalCacheKey;
import com.acgn.service.cache.PortalCacheService;
import com.acgn.service.content.ContentService;
import com.acgn.service.schedule.ContentWeeklyScheduleService;
import com.acgn.service.video.VideoEpisodeService;
import com.acgn.service.video.VideoMediaService;
import com.fasterxml.jackson.core.type.TypeReference;
import lombok.Data;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.NoSuchElementException;
import java.util.Objects;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/anime")
@RequiredArgsConstructor
public class AnimeController {

    private static final Duration ANIME_DETAIL_CACHE_TTL = Duration.ofSeconds(300);
    private static final Duration ANIME_EPISODES_CACHE_TTL = Duration.ofSeconds(180);
    private static final Duration NEGATIVE_CACHE_TTL = Duration.ofSeconds(30);

    private final AnimeService animeService;
    private final VideoEpisodeService episodeService;
    private final VideoMediaService mediaService;
    private final ContentWeeklyScheduleService scheduleService;
    private final ContentService contentService;
    private final PortalCacheService portalCacheService;

    @PostMapping
    public Long create(@RequestBody CreateAnimeReq req) {
        if (req.getAnime() == null || req.getDetail() == null) {
            throw new IllegalArgumentException("anime/detail cannot be empty");
        }
        return animeService.createWithContent(
                req.getAnime(),
                req.getDetail(),
                req.getTitle(),
                req.getCoverUrl(),
                req.getStatus(),
                toTagEntities(req.getTags())
        );
    }

    @PutMapping("/{id:\\d+}")
    public boolean update(@PathVariable Long id, @RequestBody UpdateAnimeReq req) {
        if (req.getAnime() == null || req.getDetail() == null) {
            throw new IllegalArgumentException("anime/detail cannot be empty");
        }
        Anime a = req.getAnime();
        a.setId(id);

        AnimeDetail d = req.getDetail();
        d.setAnimeId(id);

        return animeService.updateWithDetail(
                a, d,
                req.getTitle(),
                req.getCoverUrl(),
                req.getStatus(),
                toTagEntities(req.getTags())
        );
    }

    @GetMapping("/{id:\\d+}")
    public AnimeWithDetail get(@PathVariable Long id) {
        AnimeWithDetail cached = portalCacheService.getOrLoad(
                PortalCacheKey.animeDetail(id),
                ANIME_DETAIL_CACHE_TTL,
                NEGATIVE_CACHE_TTL,
                AnimeWithDetail.class,
                () -> buildAnimeWithDetail(id)
        );
        if (cached == null) {
            throw new NoSuchElementException("番剧不存在");
        }
        return cached;
    }

    private AnimeWithDetail buildAnimeWithDetail(Long id) {
        Anime base = animeService.getById(id);
        if (base == null) {
            return null;
        }
        AnimeDetail detail = animeService.getDetail(id);
        AnimeWithDetail vo = new AnimeWithDetail();
        String sid = String.format("%06d", Math.floorMod(id, 1_000_000L));
        vo.setBase(base);
        vo.setDetail(detail);
        vo.setTags(detail != null ? detail.getTagList() : Collections.emptyList());
        vo.setShortId(sid);
        return vo;
    }

    @GetMapping("/page")
    public Page<Anime> pageByPath(@RequestParam(defaultValue = "1") long pageNum,
                                  @RequestParam(defaultValue = "10") long pageSize,
                                  @RequestParam(required = false) String keyword,
                                  @RequestParam(required = false) Integer status,
                                  @RequestParam(required = false) String region,
                                  @RequestParam(defaultValue = "false") boolean includeAll) {
        return page(pageNum, pageSize, keyword, status, region, includeAll);
    }

    @GetMapping
    public Page<Anime> page(@RequestParam(defaultValue = "1") long pageNum,
                            @RequestParam(defaultValue = "10") long pageSize,
                            @RequestParam(required = false) String keyword,
                            @RequestParam(required = false) Integer status,
                            @RequestParam(required = false) String region,
                            @RequestParam(defaultValue = "false") boolean includeAll) {
        return animeService.pageQuery(new Page<>(pageNum, pageSize), keyword, status, region, includeAll);
    }

    @DeleteMapping("/{id:\\d+}")
    public boolean delete(@PathVariable Long id) {
        return animeService.removeAll(id);
    }

    @GetMapping("/{id:\\d+}/weekly-schedule")
    public CustomResponse<List<ContentWeeklySchedule>> weeklySchedule(@PathVariable Long id) {
        return CustomResponse.success(scheduleService.listByContentId(id));
    }

    @PutMapping("/{id:\\d+}/weekly-schedule")
    public CustomResponse<Boolean> saveWeeklySchedule(@PathVariable Long id,
                                                      @RequestBody WeeklyScheduleRequest request) {
        if (!contentService.isTypeIn(id, ContentType.ANIME)) {
            return CustomResponse.error("番剧不存在");
        }
        boolean result = scheduleService.replaceSchedules(id, request == null ? null : request.getItems());
        return CustomResponse.success(result);
    }

    // ============ Episodes / Media锛堝師鏍蜂繚鐣欙級 ============

    @GetMapping("/{id:\\d+}/episodes")
    public List<EpisodeWithSources> listEpisodes(@PathVariable Long id) {
        List<EpisodeWithSources> cached = portalCacheService.getOrLoad(
                PortalCacheKey.animeEpisodes(id),
                ANIME_EPISODES_CACHE_TTL,
                NEGATIVE_CACHE_TTL,
                new TypeReference<List<EpisodeWithSources>>() {
                },
                () -> loadEpisodes(id)
        );
        return cached == null ? Collections.emptyList() : cached;
    }

    private List<EpisodeWithSources> loadEpisodes(Long id) {
        List<VideoEpisode> episodes = episodeService.lambdaQuery()
                .eq(VideoEpisode::getContentId, id)
                .eq(VideoEpisode::getStatus, 1)
                .orderByAsc(VideoEpisode::getEpNo)
                .list();
        if (episodes.isEmpty()) return Collections.emptyList();

        List<Long> episodeIds = episodes.stream().map(VideoEpisode::getId).collect(Collectors.toList());

        Map<Long, List<VideoMedia>> mediaMap = mediaService.list(
                new LambdaQueryWrapper<VideoMedia>()
                        .in(VideoMedia::getEpisodeId, episodeIds)
                        .eq(VideoMedia::getStatus, 1)
                        .orderByDesc(VideoMedia::getId)
        ).stream().collect(Collectors.groupingBy(VideoMedia::getEpisodeId));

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
                    .stream()
                    .sorted((a, b) -> Long.compare(b.getId(), a.getId()))
                    .map(this::toMediaInfo)
                    .collect(Collectors.toList());
            dto.setSources(mediaList);
            return dto;
        }).collect(Collectors.toList());
    }

    private MediaInfo toMediaInfo(VideoMedia media) {
        MediaInfo info = new MediaInfo();
        info.setId(media.getId());
        info.setEpisodeId(media.getEpisodeId());
        // 璐ㄩ噺缁熶竴澶у啓锛屽墠绔氨涓嶄細鍥犱负澶у皬鍐欎笉涓€鑷村尮閰嶅け璐?
        info.setQuality(media.getQuality() == null ? "DEFAULT" : media.getQuality().toUpperCase());
        info.setCodec(media.getCodec());
        info.setBitrateKbps(media.getBitrateKbps());
        // URL 缁熶竴鎴?/video/... 鐨?Web 鐩稿璺緞锛堥伩鍏嶅巻鍙茬粷瀵圭鐩樿矾寰勶級
        info.setUrl(toWebVideoPath(media.getUrl()));
        info.setSizeBytes(media.getSizeBytes());
        info.setStatus(media.getStatus());
        info.setCreateTime(media.getCreateTime());
        return info;
    }

    /** 鎶婂巻鍙查噷鐨勭鐩樿矾寰勭粺涓€瑁佹垚 /video/... 鐩稿 Web 璺緞 */
    private String toWebVideoPath(String p) {
        if (p == null) return null;
        String s = p.replace("\\", "/");
        int i = s.lastIndexOf("/video/");
        if (i >= 0) {
            s = s.substring(i);
        } else {
            int j = s.lastIndexOf("/videos/");
            if (j >= 0) s = "/video/" + s.substring(j + "/videos/".length());
        }
        if (!s.startsWith("/")) s = "/" + s;
        return s;
    }

//    private MediaInfo toMediaInfo(VideoMedia media) {
//        MediaInfo info = new MediaInfo();
//        info.setId(media.getId());
//        info.setEpisodeId(media.getEpisodeId());
//        info.setQuality(media.getQuality());
//        info.setCodec(media.getCodec());
//        info.setBitrateKbps(media.getBitrateKbps());
//        info.setUrl(media.getUrl());
//        info.setSizeBytes(media.getSizeBytes());
//        info.setStatus(media.getStatus());
//        info.setCreateTime(media.getCreateTime());
//        return info;
//    }

    // ============ DTOs ============

    @Data
    public static class CreateAnimeReq {
        // Content 鐢?
        private String title;
        private String coverUrl;
        private Integer status;
        // 鍏抽敭锛氫笌鍓嶇淇濇寔涓€鑷寸殑宓屽瀹炰綋
        private Anime anime;         // com.acgn.entity.Anime  (IdType.INPUT, releaseDate: LocalDate)
        private AnimeDetail detail;  // com.acgn.entity.AnimeDetail (PK: anime_id)
        private List<TagPayload> tags;
    }
    public static class UpdateAnimeReq extends CreateAnimeReq {}

    @Data
    public static class AnimeWithDetail {
        private Anime base;
        private AnimeDetail detail;
        private String shortId;
        private List<Tag> tags;
    }

    @Data
    public static class TagPayload {
        private Long id;
        private String name;
    }

    private List<Tag> toTagEntities(List<TagPayload> payloads) {
        if (payloads == null || payloads.isEmpty()) {
            return Collections.emptyList();
        }
        return payloads.stream()
                .filter(Objects::nonNull)
                .map(payload -> {
                    Long id = payload.getId();
                    String name = payload.getName();
                    if (id == null && (name == null || name.trim().isEmpty())) {
                        return null;
                    }
                    Tag tag = new Tag();
                    tag.setId(id);
                    if (name != null) {
                        tag.setName(name.trim());
                    }
                    return tag;
                })
                .filter(Objects::nonNull)
                .collect(Collectors.toList());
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
