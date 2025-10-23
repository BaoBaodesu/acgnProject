// controller/VideoController.java
package com.acgn.controller;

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
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

@RestController
@RequestMapping("/video")
@RequiredArgsConstructor
public class VideoController {

    private final VideoService videoService;
    private final VideoEpisodeService episodeService;
    private final VideoMediaService mediaService;
    private final ContentService contentService;
    private final StorageService storageService;

    @PostMapping
    public Long create(@RequestBody CreateVideoReq req) {
        Video v = req.toVideo();
        try {
            return videoService.createWithContent(v, req.getContentId(), req.getTitle(), req.getCoverUrl(), req.getStatus());
        } catch (IllegalArgumentException ex) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, ex.getMessage(), ex);
        }
    }

    @PutMapping("/{id}")
    public boolean update(@PathVariable Long id, @RequestBody UpdateVideoReq req) {
        Video v = req.toVideo();
        v.setId(id);
        return videoService.updateWithContent(v, req.getContentId(), req.getTitle(), req.getCoverUrl(), req.getStatus());
    }

    @GetMapping("/{id}")
    public Video get(@PathVariable Long id) { return videoService.getById(id); }

    @GetMapping
    public Page<Video> page(@RequestParam(defaultValue = "1") long pageNum,
                            @RequestParam(defaultValue = "10") long pageSize,
                            @RequestParam(required = false) String keyword,
                            @RequestParam(required = false) Integer status,
                            @RequestParam(required = false) Integer sourceType) {
        return videoService.pageQuery(new Page<Video>(pageNum, pageSize), keyword, status, sourceType);
    }

    @DeleteMapping("/{id}")
    public boolean delete(@PathVariable Long id) { return videoService.removeAll(id); }

    // 分集
    @GetMapping("/{contentId}/episodes")
    public List<VideoEpisode> listEpisodes(@PathVariable Long contentId) {
        return episodeService.lambdaQuery().eq(VideoEpisode::getContentId, contentId)
                .orderByAsc(VideoEpisode::getEpNo).list();
    }

    @PostMapping("/{contentId}/episodes")
    public boolean addEpisode(@PathVariable Long contentId, @RequestBody VideoEpisode ep) {
        ep.setContentId(contentId);
        return episodeService.save(ep);
    }

    @PutMapping("/episodes/{episodeId}")
    public boolean updateEpisode(@PathVariable Long episodeId, @RequestBody VideoEpisode ep) {
        ep.setId(episodeId);
        return episodeService.updateById(ep);
    }

    @DeleteMapping("/episodes/{episodeId}")
    public boolean deleteEpisode(@PathVariable Long episodeId) {
        return episodeService.removeById(episodeId);
    }

    // 媒资
    @GetMapping("/{contentId}/media")
    public List<VideoMedia> listMedia(@PathVariable Long contentId,
                                      @RequestParam(required = false) Long episodeId) {
        return mediaService.lambdaQuery()
                .eq(VideoMedia::getContentId, contentId)
                .eq(episodeId != null, VideoMedia::getEpisodeId, episodeId).list();
    }

    @PostMapping("/{contentId}/media")
    public boolean addMedia(@PathVariable Long contentId, @RequestBody VideoMedia m) {
        m.setContentId(contentId);
        return mediaService.save(m);
    }

    @PutMapping("/media/{mediaId}")
    public boolean updateMedia(@PathVariable Long mediaId, @RequestBody VideoMedia m) {
        m.setId(mediaId);
        return mediaService.updateById(m);
    }

    @DeleteMapping("/media/{mediaId}")
    public boolean deleteMedia(@PathVariable Long mediaId) {
        return mediaService.removeById(mediaId);
    }

    @PostMapping("/upload/file")
    public CustomResponse<String> uploadVideo(@RequestParam("file") MultipartFile file,
                                              @RequestParam("animeId") Long animeId,
                                              @RequestParam("episodeNo") Integer episodeNo,
                                              @RequestParam(value = "quality", required = false) String quality) {
        if (file == null || file.isEmpty()) {
            return CustomResponse.error("上传文件为空");
        }
        Content content = contentService.getById(animeId);
        if (content == null) {
            return CustomResponse.error("关联番剧不存在");
        }
        try {
            String title = StringUtils.hasText(content.getTitle()) ? content.getTitle() : "";
            String url = storageService.saveVideo(file, animeId, title, episodeNo, quality);
            return CustomResponse.success("上传成功", url);
        } catch (Exception e) {
            return CustomResponse.error("上传失败: " + e.getMessage());
        }
    }

    // 简单请求体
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
}
