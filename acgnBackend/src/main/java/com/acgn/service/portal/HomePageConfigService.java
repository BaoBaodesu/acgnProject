package com.acgn.service.portal;

import com.acgn.dto.HomePageConfigDTO;
import com.acgn.dto.HomePageContentSummary;
import com.acgn.dto.PageResult;
import java.util.Map;

public interface HomePageConfigService {

    HomePageConfigDTO getDraftConfig();

    HomePageConfigDTO initConfig();

    HomePageConfigDTO saveDraft(Map<String, Object> payload);

    HomePageConfigDTO publish(Map<String, Object> payload);

    HomePageConfigDTO getPortalConfig();

    PageResult<HomePageContentSummary> searchContent(Integer type, String keyword, int page, int pageSize);
}
