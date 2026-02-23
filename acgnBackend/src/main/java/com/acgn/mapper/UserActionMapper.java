package com.acgn.mapper;

import com.acgn.dto.history.HistoryRecordRaw;
import com.acgn.entity.UserAction;
import com.acgn.entity.UserWatchEvent;
import com.acgn.entity.UserWatchState;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface UserActionMapper extends BaseMapper<UserAction> {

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

    int insertWatchEvent(UserWatchEvent event);

    int upsertWatchState(UserWatchState state);

    int deleteWatchStateOne(
            @Param("uid") Long uid,
            @Param("contentType") Integer contentType,
            @Param("contentId") Long contentId,
            @Param("unitType") Integer unitType,
            @Param("unitId") Long unitId
    );

    int clearWatchState(
            @Param("uid") Long uid,
            @Param("contentType") Integer contentType
    );

    int softDeleteWatchEventByState(
            @Param("uid") Long uid,
            @Param("contentType") Integer contentType,
            @Param("contentId") Long contentId,
            @Param("unitType") Integer unitType,
            @Param("unitId") Long unitId
    );

    int softDeleteWatchEventAll(
            @Param("uid") Long uid,
            @Param("contentType") Integer contentType
    );

    List<Long> selectRecentContentIds(@Param("userId") Long userId, @Param("limit") int limit);

    UserAction selectOneByUidAndContent(
            @Param("uid") long uid,
            @Param("contentId") long contentId,
            @Param("contentType") int contentType,
            @Param("action") int action
    );

    List<UserAction> listByUidAndContentActions(
            @Param("uid") long uid,
            @Param("contentId") long contentId,
            @Param("contentType") int contentType,
            @Param("actions") List<Integer> actions
    );

    List<UserAction> listByUidAndActions(
            @Param("uid") long uid,
            @Param("contentId") long contentId,
            @Param("contentType") int contentType,
            @Param("actions") List<Integer> actions
    );

    UserAction selectOneByUidAndContentWithEpisode(
            @Param("uid") long uid,
            @Param("contentId") long contentId,
            @Param("contentType") int contentType,
            @Param("action") int action,
            @Param("episodeId") long episodeId
    );

    int deleteOnce(
            @Param("uid") Long uid,
            @Param("contentId") Long contentId,
            @Param("contentType") Integer contentType,
            @Param("action") Integer action
    );

    int insertIgnoreOnce(UserAction ua);

    int upsertOnce(UserAction ua);

    List<Long> selectSubscriberUids(@Param("contentType") Integer contentType,
                                    @Param("contentId") Long contentId,
                                    @Param("action") Integer action);

    List<Long> selectUidsBySubscribe(@Param("contentId") Long contentId, @Param("contentType") Integer contentType);
}
