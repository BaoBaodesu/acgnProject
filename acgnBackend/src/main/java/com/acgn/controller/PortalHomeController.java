package com.acgn.controller;

import com.acgn.common.CustomResponse;
import com.acgn.dto.HomePageConfigDTO;
import com.acgn.service.portal.HomePageConfigService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
public class PortalHomeController {

    private final HomePageConfigService homePageConfigService;

    @GetMapping("/portal/home")
    public CustomResponse<HomePageConfigDTO> portalHome() {
        return CustomResponse.success(homePageConfigService.getPortalConfig());
    }
}
