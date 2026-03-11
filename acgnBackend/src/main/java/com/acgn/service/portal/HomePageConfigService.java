package com.acgn.service.portal;

import com.acgn.common.Result;
import com.acgn.dto.HomeConfigDTO;

import java.util.Set;
import java.util.Map;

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

    /**
     * 单条上架/下架：更新指定 config 的 payload 中对应 section 条目的 enabled，并同步推荐表与缓存，使门户立即生效。
     */
    void toggleSectionItemEnabled(Long configId, String sectionKey, Long contentId, Integer enabled);

    HomeConfigDTO getHomeDataForUser();

    /**
     * 门户首页数据，支持今日推荐每类型最小数量偏好。
     *
     * @param typeMinimums 各类型最小推荐数，key 为 anime/comic/novel/game；null 时使用默认 2,2,2,2
     */
    HomeConfigDTO getHomeDataForUser(Map<String, Integer> typeMinimums);

    HomeConfigDTO getHomeDataForUser(Map<String, Integer> typeMinimums, Set<Long> excludeRecommendIds, Long recommendNonce);
}
