package com.acgn.service.portal;

import com.acgn.dto.home.HomePreviewResponse;
import com.acgn.dto.home.HomeSectionConfig;
import java.util.Map;

public interface AdminHomeConfigService {

    Map<String, HomeSectionConfig> getAllConfigs();

    HomeSectionConfig getConfig(String key);

    void saveConfig(String key, HomeSectionConfig config);

    HomePreviewResponse preview();
}
