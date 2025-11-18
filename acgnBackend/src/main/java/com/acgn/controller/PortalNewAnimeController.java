package com.acgn.controller;

import com.acgn.service.portal.PortalNewAnimeService;
import lombok.RequiredArgsConstructor;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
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

    @GetMapping("/admin/new-anime")
    public PortalNewAnimeService.AdminNewAnimeResponse adminConfig() {
        return newAnimeService.getAdminResponse();
    }

    @PutMapping("/admin/new-anime")
    public PortalNewAnimeService.AdminNewAnimeResponse saveSeason(@Validated @RequestBody PortalNewAnimeService.SaveSeasonRequest request) {
        return newAnimeService.saveSeason(request);
    }
}
