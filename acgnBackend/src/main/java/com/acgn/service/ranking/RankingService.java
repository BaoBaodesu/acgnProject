package com.acgn.service.ranking;

import com.acgn.entity.RankingOverride;
import com.acgn.entity.RankingSnapshot;
import java.util.List;
import java.util.Map;

public interface RankingService {

    void generateSnapshot(String contentType, String rankType, long version);

    void cleanOldSnapshots(int daysAgo);

    List<RankingSnapshot> getRanking(String contentType, String rankType, int page, int size);

    Map<String, List<RankingSnapshot>> getRankingForHome();

    List<RankingSnapshot> adminGetRanking(String contentType, String rankType, int page, int size);

    List<Long> listHistoryVersions(String contentType, String rankType, int page, int size);

    List<RankingSnapshot> getSnapshotByVersion(String contentType, String rankType, Long version);

    /**
     * 基于当前时间窗口实时计算榜单，而不是依赖已生成的快照。
     */
    List<RankingSnapshot> getRealtimeRanking(String contentType, String rankType, int limit);

    void addOverride(RankingOverride override);

    void updateOverride(RankingOverride override);

    void deleteOverride(Long id);

    List<RankingOverride> listActiveOverrides(String contentType, String rankType);

    void manualRecalc(String contentType, String rankType);
}
