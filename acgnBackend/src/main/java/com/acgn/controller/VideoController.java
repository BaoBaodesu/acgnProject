// controller/VideoController.java
package com.acgn.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.acgn.entity.Video;
import com.acgn.entity.VideoEpisode;
import com.acgn.entity.VideoMedia;
import com.acgn.service.video.VideoService;
import com.baomidou.mybatisplus.extension.service.IService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/video")
@RequiredArgsConstructor
public class VideoController {

    private final VideoService videoService;
    private final IService<VideoEpisode> episodeService; // 直接用通用 IService
    private final IService<VideoMedia> mediaService;

    @PostMapping
    public Long create(@RequestBody CreateVideoReq req) {
        Video v = req.toVideo();
        return videoService.createWithContent(v, req.getTitle(), req.getCoverUrl(), req.getStatus(), req.getRegion());
    }

    @PutMapping("/{id}")
    public boolean update(@PathVariable Long id, @RequestBody UpdateVideoReq req) {
        Video v = req.toVideo(); v.setId(id);
        return videoService.updateWithContent(v, req.getTitle(), req.getCoverUrl(), req.getStatus(), req.getRegion());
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

    // 简单请求体
    @lombok.Data
    public static class CreateVideoReq {
        private String title; private String coverUrl; private Integer status; private String region;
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
