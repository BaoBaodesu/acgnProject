package com.acgn.scheduled;

import com.acgn.service.recommend.UserPreferenceService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Slf4j
@Component
public class UserPreferenceScheduler {

    @Autowired
    private UserPreferenceService userPreferenceService;

    @Scheduled(cron = "0 0 2 * * *")
    public void rebuildAll() {
        log.info("[PrefScheduler] 开始全量重建用户偏好向量");
        try {
            userPreferenceService.batchRebuildActive();
        } catch (Exception e) {
            log.error("[PrefScheduler] 全量重建失败", e);
        }
        log.info("[PrefScheduler] 全量重建完成");
    }
}
