package com.acgn.controller;

import com.acgn.common.CustomResponse;
import com.acgn.dto.NewAnimeConfig;
import com.acgn.service.NewAnimeConfigService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class NewAnimeController {

    private final NewAnimeConfigService newAnimeConfigService;

    public NewAnimeController(NewAnimeConfigService newAnimeConfigService) {
        this.newAnimeConfigService = newAnimeConfigService;
    }

    @GetMapping("/portal/new-anime")
    public CustomResponse<NewAnimeConfig> getPortalConfig() {
        return CustomResponse.success(newAnimeConfigService.getConfig());
    }

    @GetMapping("/admin/new-anime")
    public CustomResponse<NewAnimeConfig> getAdminConfig() {
        return CustomResponse.success(newAnimeConfigService.getConfig());
    }

    @PutMapping("/admin/new-anime")
    public CustomResponse<NewAnimeConfig> saveConfig(@RequestBody NewAnimeConfig config) {
        return CustomResponse.success("保存成功", newAnimeConfigService.saveConfig(config));
    }
}
