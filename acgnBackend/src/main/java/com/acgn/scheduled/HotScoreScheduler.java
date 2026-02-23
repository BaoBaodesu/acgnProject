package com.acgn.scheduled;

import com.acgn.service.ranking.RankingService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Slf4j
@Component
public class HotScoreScheduler {

    private static final String[] CONTENT_TYPES = {"anime", "comic", "novel", "game", "music"};

    @Autowired
    private RankingService rankingService;

    @Scheduled(cron = "0 0 1 * * *")
    public void generateDailySnapshot() {
        long version = System.currentTimeMillis();
        log.info("[Ranking] 开始生成日榜快照 version={}", version);
        for (String type : CONTENT_TYPES) {
            try {
                rankingService.generateSnapshot(type, "daily", version);
            } catch (Exception e) {
                log.error("[Ranking] generateDailySnapshot type={} error", type, e);
            }
        }
        log.info("[Ranking] 日榜快照生成完成");
    }

    @Scheduled(cron = "0 0 2 * * MON")
    public void generateWeeklySnapshot() {
        long version = System.currentTimeMillis();
        log.info("[Ranking] 开始生成周榜快照 version={}", version);
        for (String type : CONTENT_TYPES) {
            try {
                rankingService.generateSnapshot(type, "weekly", version);
            } catch (Exception e) {
                log.error("[Ranking] generateWeeklySnapshot type={} error", type, e);
            }
        }
        log.info("[Ranking] 周榜快照生成完成");
    }

    @Scheduled(cron = "0 30 3 * * *")
    public void cleanOldSnapshots() {
        try {
            rankingService.cleanOldSnapshots(60);
        } catch (Exception e) {
            log.error("[Ranking] cleanOldSnapshots error", e);
        }
    }
}
