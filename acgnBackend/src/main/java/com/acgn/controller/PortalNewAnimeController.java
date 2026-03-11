package com.acgn.controller;

import com.acgn.service.portal.PortalNewAnimeService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
public class PortalNewAnimeController {

    private final PortalNewAnimeService newAnimeService;

    @GetMapping("/portal/new-anime")
    public PortalNewAnimeService.PortalNewAnimeResponse portalConfig() {
        return newAnimeService.getPortalResponse();
    }

    @GetMapping("/portal/anime-ranking")
    public PortalNewAnimeService.AnimeRankingResponse animeRanking() {
        return newAnimeService.getAnimeRanking();
    }

    @GetMapping("/admin/new-anime")
    @PreAuthorize("hasAuthority('PERM_CONTENT_WRITE')")
    public PortalNewAnimeService.AdminNewAnimeResponse adminConfig() {
        return newAnimeService.getAdminResponse();
    }

    @PutMapping("/admin/new-anime")
    @PreAuthorize("hasAuthority('PERM_CONTENT_WRITE')")
    public PortalNewAnimeService.AdminNewAnimeResponse saveSeason(@Validated @RequestBody PortalNewAnimeService.SaveSeasonRequest request) {
        return newAnimeService.saveSeason(request);
    }

    @PutMapping("/admin/new-anime/active")
    @PreAuthorize("hasAuthority('PERM_CONTENT_WRITE')")
    public PortalNewAnimeService.AdminNewAnimeResponse setActiveSeason(@Validated @RequestBody PortalNewAnimeService.SetActiveSeasonRequest request) {
        return newAnimeService.setActiveSeason(request);
    }

    @DeleteMapping("/admin/new-anime/{seasonId}")
    @PreAuthorize("hasAuthority('PERM_CONTENT_WRITE')")
    public PortalNewAnimeService.AdminNewAnimeResponse deleteSeason(@PathVariable String seasonId) {
        return newAnimeService.deleteSeason(seasonId);
    }
}
