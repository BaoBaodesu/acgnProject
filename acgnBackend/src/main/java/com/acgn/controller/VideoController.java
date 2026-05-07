// controller/VideoController.java
package com.acgn.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.acgn.common.CustomResponse;
import com.acgn.entity.Content;
import com.acgn.entity.Video;
import com.acgn.entity.VideoEpisode;
import com.acgn.entity.VideoMedia;
import com.acgn.service.cache.ContentCacheInvalidationService;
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
    private final ContentCacheInvalidationService contentCacheInvalidationService;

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

    // -------- 鍒嗛泦 --------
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
        // 閬垮厤杩濆弽 (content_id, ep_no) 鍞竴绾︽潫锛氬厛妫€鏌ユ槸鍚﹀凡瀛樺湪鍚岄泦鏁板垎闆?
        Integer epNo = ep.getEpNo();
        if (epNo != null && epNo > 0) {
            VideoEpisode existing = episodeService.lambdaQuery()
                    .eq(VideoEpisode::getContentId, contentId)
                    .eq(VideoEpisode::getEpNo, epNo)
                    .one();
            if (existing != null) {
                // 宸插瓨鍦ㄥ垯璧版洿鏂伴€昏緫锛屾部鐢ㄧ粺涓€鐨勭姸鎬?閫氱煡澶勭悊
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
        if (saved) {
            contentCacheInvalidationService.evictAnime(contentId);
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
        Long beforeContentId = before == null ? null : before.getContentId();
        Long afterContentId = after == null ? null : after.getContentId();
        contentCacheInvalidationService.evictAnime(beforeContentId);
        if (afterContentId != null && !afterContentId.equals(beforeContentId)) {
            contentCacheInvalidationService.evictAnime(afterContentId);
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
        boolean removed = episodeService.removeById(episodeId);
        if (removed) {
            contentCacheInvalidationService.evictAnime(episode.getContentId());
        }
        return removed;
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

        // 浣跨敤涓存椂鐨?epNo 鍏堝崰浣嶏紝閬垮厤鍞竴绱㈠紩鍐茬獊锛坈ontent_id, ep_no锛?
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
        boolean reordered = episodeService.updateBatchById(finalUpdates);
        if (reordered) {
            contentCacheInvalidationService.evictAnime(contentId);
        }
        return reordered;
    }


    // -------- 濯掕祫 --------
    @GetMapping("/{contentId:\\d+}/media")
    public List<VideoMedia> listMedia(@PathVariable Long contentId,
                                      @RequestParam(required = false) Long episodeId) {
        List<VideoMedia> list = mediaService.list(
                new LambdaQueryWrapper<VideoMedia>()
                        .eq(VideoMedia::getContentId, contentId)
                        .eq(episodeId != null, VideoMedia::getEpisodeId, episodeId)
                        .eq(VideoMedia::getStatus, 1)           // 鍙鐢熸晥鐨?
                        .orderByDesc(VideoMedia::getId)         // 鏂板湪鍓嶏紙鎴?create_time desc锛?
        );
        // 瑙勮寖 URL锛堝氨鍦板鐞嗭紝鍏嶅緱鍓嶇鎷垮埌缁濆纾佺洏璺緞锛?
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
            contentCacheInvalidationService.evictAnime(contentId);
        }
        return saved;
    }

    @PutMapping("/media/{mediaId:\\d+}")
    public boolean updateMedia(@PathVariable Long mediaId, @RequestBody VideoMedia m) {
        VideoMedia before = mediaService.getById(mediaId);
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
            Long beforeContentId = before == null ? null : before.getContentId();
            Long afterContentId = m.getContentId();
            contentCacheInvalidationService.evictAnime(beforeContentId);
            if (afterContentId != null && !afterContentId.equals(beforeContentId)) {
                contentCacheInvalidationService.evictAnime(afterContentId);
            }
        }
        return updated;
    }

    @DeleteMapping("/media/{mediaId:\\d+}")
    public boolean deleteMedia(@PathVariable Long mediaId) {
        VideoMedia media = mediaService.getById(mediaId);
        if (media == null) {
            return false;
        }
        boolean removed = mediaService.removeById(mediaId);
        if (removed) {
            contentCacheInvalidationService.evictAnime(media.getContentId());
        }
        return removed;
    }

    // -------- 涓婁紶灏侀潰锛堟柊澧烇級--------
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

    // -------- 涓婁紶瑙嗛锛堝寮猴細鑷姩纭繚鍒嗛泦瀛樺湪锛?-------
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
            // 1) 鑷姩纭繚鍒嗛泦瀛樺湪锛堣嫢涓嶅瓨鍦ㄥ垯琛ュ缓锛?
            ensureEpisodeExists(animeId, episodeNo, content.getTitle());

            // 2) 璋冪敤瀛樺偍鏈嶅姟锛氭湰鍦拌惤鐩?+ 鍐欏叆 video_media
            String title = StringUtils.hasText(content.getTitle()) ? content.getTitle() : "";
            String url = storageService.saveVideo(file, animeId, title, episodeNo, quality, durationSeconds);
            contentCacheInvalidationService.evictAnime(animeId);
            return CustomResponse.success("上传成功", url);
        } catch (Exception e) {
            return CustomResponse.error("上传失败: " + e.getMessage());
        }
    }

    /** 鑻?contentId + episodeNo 瀵瑰簲鐨勫垎闆嗕笉瀛樺湪锛屽垯鑷姩鍒涘缓涓€鏉?*/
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
            // 鍒嗛泦鏍囬锛氬唴瀹规爣棰樹紭鍏堬紝鍚﹀垯鈥滅X闆嗏€?
            String title = StringUtils.hasText(contentTitle)
                    ? contentTitle + " - 第" + episodeNo + "集"
                    : "第" + episodeNo + "集";
            ep.setTitle(title);
            // 鍏朵粬瀛楁锛坉urationSeconds/publishTime/status锛夊彲鎸夐渶鍦ㄥ墠绔垨鍚庣画鎺ュ彛琛ュ厖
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
