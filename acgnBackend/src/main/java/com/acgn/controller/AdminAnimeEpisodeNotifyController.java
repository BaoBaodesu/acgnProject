package com.acgn.controller;

import com.acgn.entity.VideoEpisode;
import com.acgn.service.anime.AnimeService;
import com.acgn.service.notify.AnimeUpdateNotifyService;
import com.acgn.service.video.VideoEpisodeService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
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

    /** 绠＄悊绔垹闄ょ暘鍓э細浠呮牎楠岀鐞嗗憳 Token锛屼笉璧扮敤鎴风 LoginUserProvider銆?*/
    @DeleteMapping("/{id:\\d+}")
    @PreAuthorize("hasAnyRole('ADMIN', 'SUPER_ADMIN')")
    public boolean delete(@PathVariable Long id) {
        return animeService.removeAll(id);
    }

    @PutMapping("/{id:\\d+}/shelf")
    @PreAuthorize("hasAnyRole('ADMIN', 'SUPER_ADMIN')")
    public Boolean updateShelf(@PathVariable Long id, @RequestBody ShelfPayload payload) {
        if (payload == null || payload.getOnline() == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Missing online parameter");
        }
        boolean updated = animeService.updateShelfStatus(id, payload.getOnline());
        if (!updated) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Anime not found");
        }
        return true;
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
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Episode not found");
        }
        animeUpdateNotifyService.onEpisodePublished(episode, force);
        return true;
    }

    @lombok.Data
    public static class ShelfPayload {
        private Boolean online;
    }
}


