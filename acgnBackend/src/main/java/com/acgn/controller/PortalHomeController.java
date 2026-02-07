package com.acgn.controller;

import com.acgn.common.Result;
import com.acgn.service.portal.HomePageConfigService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/portal/home")
@RequiredArgsConstructor
public class PortalHomeController {

    private final HomePageConfigService homePageConfigService;

    @GetMapping
    public Result portalHome() {
        return Result.success(homePageConfigService.getHomeDataForUser());
    }
}
