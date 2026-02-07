package com.acgn.service.portal;

import com.acgn.common.Result;
import com.acgn.dto.HomeConfigDTO;

public interface HomePageConfigService {

    HomeConfigDTO getPortalConfig();

    HomeConfigDTO getDraftConfig();

    HomeConfigDTO initConfig();

    HomeConfigDTO saveDraft(HomeConfigDTO dto);

    HomeConfigDTO publishConfig(HomeConfigDTO dto);

    Result searchContent(Integer type, String keyword, Integer page, Integer pageSize);

    Result getConfigHistory(Integer page, Integer pageSize);

    HomeConfigDTO rollbackToHistory(Long historyId);

    void refreshSectionCache(String sectionKey);

    void refreshAllCache();

    HomeConfigDTO getHomeDataForUser();
}
