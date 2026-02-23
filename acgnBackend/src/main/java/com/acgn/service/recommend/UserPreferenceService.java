package com.acgn.service.recommend;

import java.util.Map;

public interface UserPreferenceService {

    void rebuildPreference(Long userId, String contentType);

    Map<Long, Double> getPreferenceMap(Long userId, String contentType);

    int countDistinctActions(Long userId, String contentType);

    void batchRebuildActive();
}
