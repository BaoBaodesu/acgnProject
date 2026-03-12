// controller/VideoController.java
package com.acgn.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.acgn.common.CustomResponse;
import com.acgn.entity.Content;
import com.acgn.entity.Video;
import com.acgn.entity.VideoEpisode;
import com.acgn.entity.VideoMedia;
import com.acgn.service.video.VideoEpisodeService;
import com.acgn.service.video.VideoMediaService;
import com.acgn.service.video.VideoService;
import com.acgn.service.content.ContentService;
import com.acgn.service.storage.StorageService;
import com.acgn.service.notify.AnimeUpdateNotifyService;
import com.acgn.service.storage.video.VideoTranscodeService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.multipart.MultipartFile;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

@RestController
@RequestMapping("/video")
@RequiredArgsConstructor
public class VideoController {

    private final VideoService videoService;
    private final VideoEpisodeService episodeService;
    private final VideoMediaService mediaService;
    private final ContentService contentService;
    private final StorageService storageService;
    private final VideoTranscodeService transcodeService;
    private final AnimeUpdateNotifyService animeUpdateNotifyService;

    @PostMapping
    public Long create(@RequestBody CreateVideoReq req) {
        Video v = req.toVideo();
        try {
            return videoService.createWithContent(
                    v, req.getContentId(), req.getTitle(), req.getCoverUrl(), req.getStatus());
        } catch (IllegalArgumentException ex) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, ex.getMessage(), ex);
        }
    }

    @PutMapping("/{id:\\d+}")
    public boolean update(@PathVariable Long id, @RequestBody UpdateVideoReq req) {
        Video v = req.toVideo();
        v.setId(id);
        return videoService.updateWithContent(
                v, req.getContentId(), req.getTitle(), req.getCoverUrl(), req.getStatus());
    }

    @GetMapping("/{id:\\d+}")
    public Video get(@PathVariable Long id) { return videoService.getById(id); }

    @GetMapping("/page")
    public Page<Video> pageByPath(@RequestParam(defaultValue = "1") long pageNum,
                                  @RequestParam(defaultValue = "10") long pageSize,
                                  @RequestParam(required = false) String keyword,
                                  @RequestParam(required = false) Integer status,
                                  @RequestParam(required = false) Integer sourceType) {
        return page(pageNum, pageSize, keyword, status, sourceType);
    }

    @GetMapping
    public Page<Video> page(@RequestParam(defaultValue = "1") long pageNum,
                            @RequestParam(defaultValue = "10") long pageSize,
                            @RequestParam(required = false) String keyword,
                            @RequestParam(required = false) Integer status,
                            @RequestParam(required = false) Integer sourceType) {
        return videoService.pageQuery(new Page<Video>(pageNum, pageSize), keyword, status, sourceType);
    }

    @DeleteMapping("/{id:\\d+}")
    public boolean delete(@PathVariable Long id) { return videoService.removeAll(id); }

    // -------- 分集 --------
    @GetMapping("/{contentId:\\d+}/episodes")
    public List<VideoEpisode> listEpisodes(@PathVariable Long contentId) {
        return episodeService.lambdaQuery()
                .eq(VideoEpisode::getContentId, contentId)
                .eq(VideoEpisode::getStatus, 1)
                .orderByAsc(VideoEpisode::getEpNo)
                .list();
    }

    @PostMapping("/{contentId:\\d+}/episodes")
    public boolean addEpisode(@PathVariable Long contentId, @RequestBody VideoEpisode ep) {
        // 避免违反 (content_id, ep_no) 唯一约束：先检查是否已存在同集数分集
        Integer epNo = ep.getEpNo();
        if (epNo != null && epNo > 0) {
            VideoEpisode existing = episodeService.lambdaQuery()
                    .eq(VideoEpisode::getContentId, contentId)
                    .eq(VideoEpisode::getEpNo, epNo)
                    .one();
            if (existing != null) {
                // 已存在则走更新逻辑，沿用统一的状态/通知处理
                return updateEpisode(existing.getId(), ep);
            }
        }

        ep.setContentId(contentId);
        if (ep.getStatus() == null) {
            ep.setStatus(1);
        }
        if (ep.getNotified() == null) {
            ep.setNotified(0);
        }
        if (ep.getScheduledPublishTime() != null) {
            ep.setStatus(0);
            ep.setNotified(0);
        }
        boolean saved = episodeService.save(ep);
        if (saved && isEpisodePublished(ep)) {
            animeUpdateNotifyService.onEpisodePublished(ep, false);
            ep.setNotified(1);
            episodeService.updateById(ep);
        }
        return saved;
    }

    @PutMapping("/episodes/{episodeId:\\d+}")
    public boolean updateEpisode(@PathVariable Long episodeId, @RequestBody VideoEpisode ep) {
        VideoEpisode before = episodeService.getById(episodeId);
        ep.setId(episodeId);
        boolean updated = episodeService.updateById(ep);
        if (!updated) {
            return false;
        }
        VideoEpisode after = episodeService.getById(episodeId);
        if (before != null && Integer.valueOf(0).equals(before.getStatus()) && Integer.valueOf(1).equals(after.getStatus())) {
            after.setScheduledPublishTime(null);
            if (after.getNotified() == null || after.getNotified() == 0) {
                animeUpdateNotifyService.onEpisodePublished(after, false);
                after.setNotified(1);
            }
            episodeService.updateById(after);
        } else if (shouldTriggerEpisodeNotify(before, after)) {
            animeUpdateNotifyService.onEpisodePublished(after, false);
            after.setNotified(1);
            episodeService.updateById(after);
        }
        return true;
    }

    @DeleteMapping("/episodes/{episodeId:\\d+}")
    public boolean deleteEpisode(@PathVariable Long episodeId) {
        VideoEpisode episode = episodeService.getById(episodeId);
        if (episode == null) {
            return false;
        }
        storageService.deleteVideosByEpisodeId(episodeId);
        return episodeService.removeById(episodeId);
    }

    @PutMapping("/{contentId:\\d+}/episodes/order")
    public boolean reorderEpisodes(@PathVariable Long contentId,
                                   @RequestBody List<EpisodeOrderItem> orderItems) {
        if (orderItems == null || orderItems.isEmpty()) {
            return true;
        }
        List<EpisodeOrderItem> validItems = new ArrayList<>();
        for (EpisodeOrderItem item : orderItems) {
            if (item == null || item.getId() == null || item.getEpNo() == null) {
                continue;
            }
            validItems.add(item);
        }

        if (validItems.isEmpty()) {
            return false;
        }

        // 使用临时的 epNo 先占位，避免唯一索引冲突（content_id, ep_no）
        int maxEpNo = episodeService.lambdaQuery()
                .eq(VideoEpisode::getContentId, contentId)
                .orderByDesc(VideoEpisode::getEpNo)
                .last("limit 1")
                .oneOpt()
                .map(VideoEpisode::getEpNo)
                .orElse(0);

        int tempBase = maxEpNo + validItems.size() + 10;
        List<VideoEpisode> tempUpdates = new ArrayList<>(validItems.size());
        int offset = 0;
        for (EpisodeOrderItem item : validItems) {
            VideoEpisode ep = new VideoEpisode();
            ep.setId(item.getId());
            ep.setEpNo(tempBase + offset++);
            tempUpdates.add(ep);
        }
        if (!episodeService.updateBatchById(tempUpdates)) {
            return false;
        }
        List<VideoEpisode> finalUpdates = new ArrayList<>(validItems.size());
        for (EpisodeOrderItem item : validItems) {
            VideoEpisode ep = new VideoEpisode();
            ep.setId(item.getId());
            ep.setEpNo(item.getEpNo());
            finalUpdates.add(ep);
        }
        return episodeService.updateBatchById(finalUpdates);
    }


    // -------- 媒资 --------
    @GetMapping("/{contentId:\\d+}/media")
    public List<VideoMedia> listMedia(@PathVariable Long contentId,
                                      @RequestParam(required = false) Long episodeId) {
        List<VideoMedia> list = mediaService.list(
                new LambdaQueryWrapper<VideoMedia>()
                        .eq(VideoMedia::getContentId, contentId)
                        .eq(episodeId != null, VideoMedia::getEpisodeId, episodeId)
                        .eq(VideoMedia::getStatus, 1)           // 只要生效的
                        .orderByDesc(VideoMedia::getId)         // 新在前（或 create_time desc）
        );
        // 规范 URL（就地处理，免得前端拿到绝对磁盘路径）
        Map<String, VideoMedia> uniqueMap = new LinkedHashMap<>();
        list.forEach(m -> {
            m.setUrl(toWebVideoPath(m.getUrl()));
            String key = buildMediaKey(m);
            uniqueMap.putIfAbsent(key, m);
        });
        return new ArrayList<>(uniqueMap.values());
    }

    @GetMapping("/{contentId:\\d+}/transcode/progress")
    public CustomResponse<List<VideoTranscodeService.TranscodeProgress>> transcodeProgress(@PathVariable Long contentId,
                                                                                           @RequestParam(required = false) Long episodeId) {
        List<VideoTranscodeService.TranscodeProgress> progressList = transcodeService.getProgress(contentId, episodeId);
        return CustomResponse.success("OK", progressList);
    }


    private boolean isEpisodePublished(VideoEpisode episode) {
        return episode != null
                && episode.getStatus() != null
                && episode.getStatus() == 1
                && episode.getEpNo() != null
                && episode.getEpNo() > 0;
    }

    private boolean shouldTriggerEpisodeNotify(VideoEpisode before, VideoEpisode after) {
        if (!isEpisodePublished(after)) {
            return false;
        }
        if (before == null) {
            return true;
        }
        Integer beforeStatus = before.getStatus();
        Integer beforeEpNo = before.getEpNo();
        Integer afterEpNo = after.getEpNo();
        if (beforeStatus == null || beforeStatus != 1) {
            return true;
        }
        return beforeEpNo == null || !beforeEpNo.equals(afterEpNo);
    }

    private String toWebVideoPath(String p) {
        if (p == null) return null;
        String s = p.replace("\\", "/");
        int i = s.lastIndexOf("/video/");
        if (i >= 0) {
            s = s.substring(i);
        } else {
            int j = s.lastIndexOf("/videos/");
            if (j >= 0) {
                s = "/video/" + s.substring(j + "/videos/".length());
            }
        }
        if (!s.startsWith("/")) s = "/" + s;
        return s;
    }

    private String buildQualityKey(VideoMedia media) {
        if (media == null) {
            return "UNKNOWN";
        }
        String quality = media.getQuality();
        if (!StringUtils.hasText(quality)) {
            return "UNKNOWN-" + (media.getId() == null ? "" : media.getId());
        }
        return quality.trim().toUpperCase(Locale.ROOT);
    }

    private String buildMediaKey(VideoMedia media) {
        String qualityKey = buildQualityKey(media);
        String episodeKey = media == null
                ? "UNKNOWN_EPISODE"
                : (media.getEpisodeId() == null ? "GLOBAL" : "EP-" + media.getEpisodeId());
        return episodeKey + "|" + qualityKey;
    }

    private void normalizeMediaStatus(VideoMedia media) {
        if (media == null || media.getContentId() == null || !StringUtils.hasText(media.getQuality())) {
            return;
        }
        Integer status = media.getStatus();
        if (status == null || status != 1) {
            return;
        }
        mediaService.lambdaUpdate()
                .set(VideoMedia::getStatus, 0)
                .eq(VideoMedia::getContentId, media.getContentId())
                .eq(media.getEpisodeId() != null, VideoMedia::getEpisodeId, media.getEpisodeId())
                .eq(VideoMedia::getQuality, media.getQuality())
                .eq(VideoMedia::getStatus, 1)
                .ne(media.getId() != null, VideoMedia::getId, media.getId())
                .update();
    }

    @PostMapping("/{contentId:\\d+}/media")
    public boolean addMedia(@PathVariable Long contentId, @RequestBody VideoMedia m) {
        m.setContentId(contentId);
        boolean saved = mediaService.save(m);
        if (saved) {
            normalizeMediaStatus(m);
        }
        return saved;
    }

    @PutMapping("/media/{mediaId:\\d+}")
    public boolean updateMedia(@PathVariable Long mediaId, @RequestBody VideoMedia m) {
        m.setId(mediaId);
        if (m.getContentId() == null || m.getEpisodeId() == null || !StringUtils.hasText(m.getQuality()) || m.getStatus() == null) {
            VideoMedia db = mediaService.getById(mediaId);
            if (db != null) {
                if (m.getContentId() == null) m.setContentId(db.getContentId());
                if (m.getEpisodeId() == null) m.setEpisodeId(db.getEpisodeId());
                if (!StringUtils.hasText(m.getQuality())) m.setQuality(db.getQuality());
                if (m.getStatus() == null) m.setStatus(db.getStatus());
            }
        }
        boolean updated = mediaService.updateById(m);
        if (updated) {
            normalizeMediaStatus(m);
        }
        return updated;
    }

    @DeleteMapping("/media/{mediaId:\\d+}")
    public boolean deleteMedia(@PathVariable Long mediaId) {
        return mediaService.removeById(mediaId);
    }

    // -------- 上传封面（新增）--------
    @PostMapping("/upload/cover")
    public CustomResponse<String> uploadCover(@RequestPart("file") MultipartFile file,
                                              @RequestParam("category") String category,
                                              @RequestParam(value = "contentId", required = false) Long contentId,
                                              @RequestParam(value = "fileNameHint", required = false) String fileNameHint) {
        if (file == null || file.isEmpty()) {
            return CustomResponse.error("上传文件为空");
        }
        try {
            String url = storageService.saveCover(file, category, contentId, fileNameHint);
            return CustomResponse.success("上传成功", url);
        } catch (Exception e) {
            return CustomResponse.error("上传失败: " + e.getMessage());
        }
    }

    // -------- 上传视频（增强：自动确保分集存在）--------
    @PostMapping("/upload/file")
    public CustomResponse<String> uploadVideo(@RequestParam("file") MultipartFile file,
                                              @RequestParam("animeId") Long animeId,
                                              @RequestParam("episodeNo") Integer episodeNo,
                                              @RequestParam(value = "quality", required = false) String quality,
                                              @RequestParam(value = "durationSeconds", required = false) Integer durationSeconds) {
        if (file == null || file.isEmpty()) {
            return CustomResponse.error("上传文件为空");
        }
        Content content = contentService.getById(animeId);
        if (content == null) {
            return CustomResponse.error("关联番剧不存在");
        }
        try {
            // 1) 自动确保分集存在（若不存在则补建）
            ensureEpisodeExists(animeId, episodeNo, content.getTitle());

            // 2) 调用存储服务：本地落盘 + 写入 video_media
            String title = StringUtils.hasText(content.getTitle()) ? content.getTitle() : "";
            String url = storageService.saveVideo(file, animeId, title, episodeNo, quality, durationSeconds);

            return CustomResponse.success("上传成功", url);
        } catch (Exception e) {
            return CustomResponse.error("上传失败: " + e.getMessage());
        }
    }

    /** 若 contentId + episodeNo 对应的分集不存在，则自动创建一条 */
    private void ensureEpisodeExists(Long contentId, Integer episodeNo, String contentTitle) {
        if (episodeNo == null || episodeNo < 1) episodeNo = 1;
        VideoEpisode exists = episodeService.lambdaQuery()
                .eq(VideoEpisode::getContentId, contentId)
                .eq(VideoEpisode::getEpNo, episodeNo)
                .one();
        if (exists == null) {
            VideoEpisode ep = new VideoEpisode();
            ep.setContentId(contentId);
            ep.setEpNo(episodeNo);
            // 分集标题：内容标题优先，否则“第X集”
            String title = StringUtils.hasText(contentTitle)
                    ? contentTitle + " - 第" + episodeNo + "集"
                    : "第" + episodeNo + "集";
            ep.setTitle(title);
            // 其他字段（durationSeconds/publishTime/status）可按需在前端或后续接口补充
            episodeService.save(ep);
        }
    }

    // -------- DTO --------
    @lombok.Data
    public static class CreateVideoReq {
        private Long contentId;
        private String title; private String coverUrl; private Integer status;
        private Integer sourceType; private Integer seriesType; private Integer durationSeconds;
        private String resolution; private String videoUrl;

        public Video toVideo() {
            Video v = new Video();
            v.setSourceType(sourceType); v.setSeriesType(seriesType);
            v.setDurationSeconds(durationSeconds); v.setResolution(resolution); v.setVideoUrl(videoUrl);
            v.setStatus(status);
            return v;
        }
    }
    public static class UpdateVideoReq extends CreateVideoReq {}

    @lombok.Data
    public static class EpisodeOrderItem {
        private Long id;
        private Integer epNo;
    }
}
