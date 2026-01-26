package com.acgn.service.history;

import com.acgn.dto.history.HistoryPageDTO;

import java.util.Map;

public interface HistoryService {

    HistoryPageDTO getUserHistory(Long userId, String type, String keyword, int page, int size, boolean includeSubscribe);

    void clearHistory(Long userId);

    void removeHistoryItem(Long userId, Long contentId, Integer contentType);

    boolean isPaused(Long userId);

    void setPaused(Long userId, boolean paused);

    void recordView(Long userId, Long contentId, Integer contentType, long progressValue, Map<String, Object> extra);
}
