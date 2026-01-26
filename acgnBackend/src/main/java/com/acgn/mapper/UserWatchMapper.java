package com.acgn.mapper;

import com.acgn.dto.history.HistoryRecordRaw;
import com.acgn.entity.UserWatchEvent;
import com.acgn.entity.UserWatchState;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface UserWatchMapper {
    int insertEvent(UserWatchEvent event);

    int upsertState(UserWatchState state);

    List<HistoryRecordRaw> selectHistoryPage(
            @Param("uid") Long uid,
            @Param("contentType") Integer contentType,
            @Param("keyword") String keyword,
            @Param("offset") Integer offset,
            @Param("size") Integer size
    );

    long countHistory(
            @Param("uid") Long uid,
            @Param("contentType") Integer contentType,
            @Param("keyword") String keyword
    );

    int deleteStateOne(
            @Param("uid") Long uid,
            @Param("contentType") Integer contentType,
            @Param("contentId") Long contentId,
            @Param("unitType") Integer unitType,
            @Param("unitId") Long unitId
    );

    int clearState(
            @Param("uid") Long uid,
            @Param("contentType") Integer contentType
    );
}
