package com.acgn.controller.admin;

import com.acgn.common.CustomResponse;
import com.acgn.dto.HomePageConfigDTO;
import com.acgn.dto.PageResult;
import com.acgn.dto.HomePageContentSummary;
import com.acgn.service.portal.HomePageConfigService;
import java.util.HashMap;
import java.util.Map;
import javax.validation.Valid;
import javax.validation.constraints.Min;
import lombok.Data;
import lombok.RequiredArgsConstructor;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/admin/home")
@RequiredArgsConstructor
@Validated
public class HomeAdminController {

    private final HomePageConfigService homePageConfigService;

    @GetMapping("/config")
    public CustomResponse<HomePageConfigDTO> getConfig() {
        HomePageConfigDTO config = homePageConfigService.initConfig();
        if (config == null) {
            config = new HomePageConfigDTO();
            config.setPayload(new HashMap<>());
        }
        return CustomResponse.success(config);
    }

    @PostMapping("/config/init")
    public CustomResponse<HomePageConfigDTO> initConfig() {
        return CustomResponse.success(homePageConfigService.initConfig());
    }

    @PutMapping("/config")
    public CustomResponse<HomePageConfigDTO> saveDraft(@Valid @RequestBody SaveConfigRequest request) {
        return CustomResponse.success(homePageConfigService.saveDraft(request.getPayload()));
    }

    @PostMapping("/publish")
    public CustomResponse<HomePageConfigDTO> publish(@Valid @RequestBody SaveConfigRequest request) {
        return CustomResponse.success(homePageConfigService.publish(request.getPayload()));
    }

    @GetMapping("/content/search")
    public CustomResponse<PageResult<HomePageContentSummary>> searchContent(
            @RequestParam(required = false) Integer type,
            @RequestParam(required = false) String keyword,
            @RequestParam(defaultValue = "1") @Min(1) int page,
            @RequestParam(defaultValue = "10") @Min(1) int pageSize
    ) {
        return CustomResponse.success(homePageConfigService.searchContent(type, keyword, page, pageSize));
    }

    @Data
    public static class SaveConfigRequest {
        private Map<String, Object> payload;
    }
}
