package com.acgn.service.impl.portal;

import com.acgn.entity.PortalConfig;
import com.acgn.mapper.PortalConfigMapper;
import com.acgn.service.portal.PortalConfigService;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import java.time.LocalDateTime;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

@Service
@RequiredArgsConstructor
public class PortalConfigServiceImpl extends ServiceImpl<PortalConfigMapper, PortalConfig> implements PortalConfigService {

    @Override
    public Optional<String> getConfigValue(String key) {
        if (!StringUtils.hasText(key)) {
            return Optional.empty();
        }
        PortalConfig config = this.getById(key);
        return Optional.ofNullable(config).map(PortalConfig::getConfigValue);
    }

    @Override
    public void saveConfig(String key, String value) {
        if (!StringUtils.hasText(key)) {
            return;
        }
        PortalConfig entity = new PortalConfig();
        entity.setConfigKey(key);
        entity.setConfigValue(value);
        entity.setUpdateTime(LocalDateTime.now());
        this.saveOrUpdate(entity);
    }
}
