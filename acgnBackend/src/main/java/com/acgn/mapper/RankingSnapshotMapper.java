package com.acgn.mapper;

import com.acgn.entity.RankingSnapshot;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import java.util.List;
import org.apache.ibatis.annotations.Param;

public interface RankingSnapshotMapper extends BaseMapper<RankingSnapshot> {

    Long selectLatestVersion(@Param("contentType") String contentType,
                             @Param("rankType") String rankType);

    List<RankingSnapshot> selectByVersion(@Param("contentType") String contentType,
                                          @Param("rankType") String rankType,
                                          @Param("version") Long version,
                                          @Param("limit") int limit);

    int batchInsert(@Param("list") List<RankingSnapshot> list);

    int deleteOldSnapshots(@Param("daysAgo") int daysAgo);

    List<Long> selectHistoryVersions(@Param("contentType") String contentType,
                                     @Param("rankType") String rankType,
                                     @Param("offset") int offset,
                                     @Param("limit") int limit);
}
