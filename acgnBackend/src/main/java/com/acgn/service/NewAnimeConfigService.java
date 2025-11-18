package com.acgn.service;

import com.acgn.dto.NewAnimeConfig;

public interface NewAnimeConfigService {

    /**
     * 读取配置
     */
    NewAnimeConfig getConfig();

    /**
     * 保存配置
     */
    NewAnimeConfig saveConfig(NewAnimeConfig config);
}
