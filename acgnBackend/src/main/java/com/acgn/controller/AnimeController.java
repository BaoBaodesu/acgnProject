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
import com.acgn.service.content.ContentService;
import com.acgn.service.schedule.ContentWeeklyScheduleService;
import com.acgn.service.video.VideoEpisodeService;
import com.acgn.service.video.VideoMediaService;
import lombok.Data;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;

import java.time.LocalDateTime;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/anime")
@RequiredArgsConstructor
public class AnimeController {

    private final AnimeService animeService;
    private final VideoEpisodeService episodeService;
    private final VideoMediaService mediaService;
    private final ContentWeeklyScheduleService scheduleService;
    private final ContentService contentService;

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
                req.getStatus(),
                toTagEntities(req.getTags())
        );
    }

    @PutMapping("/{id:\\d+}")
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
                req.getStatus(),
                toTagEntities(req.getTags())
        );
    }

    @GetMapping("/{id:\\d+}")
    public AnimeWithDetail get(@PathVariable Long id) {
        Anime base = animeService.getById(id);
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
        // 返回 Page<Anime>，前端再通过 /content/{id} 补标题/封面/内容状态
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

    // ============ Episodes / Media（原样保留） ============

    @GetMapping("/{id:\\d+}/episodes")
    public List<EpisodeWithSources> listEpisodes(@PathVariable Long id) {
        List<VideoEpisode> episodes = episodeService.lambdaQuery()
                .eq(VideoEpisode::getContentId, id)
                .eq(VideoEpisode::getStatus, 1)
                .orderByAsc(VideoEpisode::getEpNo)
                .list();
        if (episodes.isEmpty()) return Collections.emptyList();

        List<Long> episodeIds = episodes.stream().map(VideoEpisode::getId).collect(Collectors.toList());

        // 只取生效媒资，且“新文件在前”
        Map<Long, List<VideoMedia>> mediaMap = mediaService.list(
                new LambdaQueryWrapper<VideoMedia>()
                        .in(VideoMedia::getEpisodeId, episodeIds)
                        .eq(VideoMedia::getStatus, 1)        // 只要生效的
                        .orderByDesc(VideoMedia::getId)      // 新在前（或改为 create_time desc）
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

            // 分组后再保序（最新在前）
            List<MediaInfo> mediaList = mediaMap.getOrDefault(ep.getId(), Collections.emptyList())
                    .stream()
                    .sorted((a, b) -> Long.compare(b.getId(), a.getId()))   // 保险：再按 id 倒序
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
        // 质量统一大写，前端就不会因为大小写不一致匹配失败
        info.setQuality(media.getQuality() == null ? "默认" : media.getQuality().toUpperCase());
        info.setCodec(media.getCodec());
        info.setBitrateKbps(media.getBitrateKbps());
        // URL 统一成 /video/... 的 Web 相对路径（避免历史绝对磁盘路径）
        info.setUrl(toWebVideoPath(media.getUrl()));
        info.setSizeBytes(media.getSizeBytes());
        info.setStatus(media.getStatus());
        info.setCreateTime(media.getCreateTime());
        return info;
    }

    /** 把历史里的磁盘路径统一裁成 /video/... 相对 Web 路径 */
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
        // Content 用
        private String title;
        private String coverUrl;
        private Integer status;
        // 关键：与前端保持一致的嵌套实体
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
