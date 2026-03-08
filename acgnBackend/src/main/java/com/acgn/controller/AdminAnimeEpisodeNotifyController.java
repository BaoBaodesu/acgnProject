package com.acgn.controller;

import com.acgn.entity.VideoEpisode;
import com.acgn.service.anime.AnimeService;
import com.acgn.service.notify.AnimeUpdateNotifyService;
import com.acgn.service.video.VideoEpisodeService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequiredArgsConstructor
@RequestMapping("/admin/anime")
public class AdminAnimeEpisodeNotifyController {

    private final AnimeService animeService;
    private final VideoEpisodeService videoEpisodeService;
    private final AnimeUpdateNotifyService animeUpdateNotifyService;

    /** 管理端删除番剧：仅校验管理员 Token，不走用户端 LoginUserProvider。 */
    @DeleteMapping("/{id:\\d+}")
    @PreAuthorize("hasAnyRole('ADMIN', 'SUPER_ADMIN')")
    public boolean delete(@PathVariable Long id) {
        return animeService.removeAll(id);
    }

    @PostMapping("/{animeId:\\d+}/episodes/{epNo:\\d+}/notify")
    @PreAuthorize("hasAuthority('PERM_NOTIFY_PUBLISH')")
    public Boolean notifyFollowUsers(@PathVariable Long animeId,
                                     @PathVariable Integer epNo,
                                     @RequestParam(value = "force", defaultValue = "true") boolean force) {
        VideoEpisode episode = videoEpisodeService.lambdaQuery()
                .eq(VideoEpisode::getContentId, animeId)
                .eq(VideoEpisode::getEpNo, epNo)
                .orderByDesc(VideoEpisode::getUpdateTime)
                .last("limit 1")
                .one();
        if (episode == null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "分集不存在");
        }
        animeUpdateNotifyService.onEpisodePublished(episode, force);
        return true;
    }
}
