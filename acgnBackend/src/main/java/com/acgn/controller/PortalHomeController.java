package com.acgn.controller;

import com.acgn.common.CustomResponse;
import com.acgn.dto.portal.PortalHomeDTO;
import com.acgn.service.portal.PortalHomeService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
public class PortalHomeController {

    private final PortalHomeService portalHomeService;

    @GetMapping("/portal/home")
    public CustomResponse<PortalHomeDTO> home() {
        return CustomResponse.success(portalHomeService.buildHomeDto());
    }
}
