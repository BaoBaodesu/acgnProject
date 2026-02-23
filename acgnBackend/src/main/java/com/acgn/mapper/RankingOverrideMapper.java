package com.acgn.mapper;

import com.acgn.entity.RankingOverride;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import java.time.LocalDateTime;
import java.util.List;
import org.apache.ibatis.annotations.Param;

public interface RankingOverrideMapper extends BaseMapper<RankingOverride> {

    List<RankingOverride> selectActive(@Param("contentType") String contentType,
                                       @Param("rankType") String rankType,
                                       @Param("now") LocalDateTime now);
}
