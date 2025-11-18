package com.acgn.service.portal;

import com.acgn.entity.PortalConfig;
import com.baomidou.mybatisplus.extension.service.IService;
import java.util.Optional;

public interface PortalConfigService extends IService<PortalConfig> {

    Optional<String> getConfigValue(String key);

    void saveConfig(String key, String value);
}
