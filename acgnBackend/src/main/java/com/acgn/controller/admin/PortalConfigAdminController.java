package com.acgn.controller.admin;

import com.acgn.common.CustomResponse;
import com.acgn.service.portal.PortalConfigService;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.Optional;
import lombok.Data;
import lombok.RequiredArgsConstructor;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/admin/portal/config")
@RequiredArgsConstructor
public class PortalConfigAdminController {

    private final PortalConfigService portalConfigService;
    private final ObjectMapper objectMapper;

    @GetMapping("/get")
    public CustomResponse<ConfigResponse> get(@RequestParam("key") String key) {
        Optional<String> value = portalConfigService.getConfigValue(key);
        ConfigResponse response = new ConfigResponse();
        response.setKey(key);
        response.setValue(value.orElse(""));
        return CustomResponse.success(response);
    }

    @PostMapping("/save")
    public CustomResponse<Void> save(@RequestBody SaveRequest request) {
        if (!StringUtils.hasText(request.getKey())) {
            return CustomResponse.error("配置 key 不能为空");
        }
        String payload = serializeValue(request.getValue());
        portalConfigService.saveConfig(request.getKey(), payload);
        return CustomResponse.success();
    }

    private String serializeValue(Object value) {
        if (value == null) {
            return "";
        }
        if (value instanceof String) {
            return (String) value;
        }
        try {
            return objectMapper.writeValueAsString(value);
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("配置序列化失败", e);
        }
    }

    @Data
    public static class SaveRequest {
        private String key;
        private Object value;
    }

    @Data
    public static class ConfigResponse {
        private String key;
        private String value;
    }
}
