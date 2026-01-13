package com.acgn.controller.admin;

import com.acgn.common.CustomResponse;
import com.acgn.dto.home.HomePreviewResponse;
import com.acgn.dto.home.HomeSectionConfig;
import com.acgn.service.portal.AdminHomeConfigService;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/admin/home")
@RequiredArgsConstructor
public class AdminHomeConfigController {

    private final AdminHomeConfigService adminHomeConfigService;

    @GetMapping("/config")
    public CustomResponse<Map<String, HomeSectionConfig>> getAllConfigs() {
        return CustomResponse.success(adminHomeConfigService.getAllConfigs());
    }

    @GetMapping("/config/{key}")
    public CustomResponse<HomeSectionConfig> getConfig(@PathVariable("key") String key) {
        return CustomResponse.success(adminHomeConfigService.getConfig(key));
    }

    @PutMapping("/config/{key}")
    public CustomResponse<Void> saveConfig(@PathVariable("key") String key,
                                           @RequestBody HomeSectionConfig config) {
        adminHomeConfigService.saveConfig(key, config);
        return CustomResponse.success();
    }

    @PostMapping("/preview")
    public CustomResponse<HomePreviewResponse> preview() {
        return CustomResponse.success(adminHomeConfigService.preview());
    }
}
