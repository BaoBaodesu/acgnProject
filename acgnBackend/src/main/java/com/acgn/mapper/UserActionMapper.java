package com.acgn.mapper;

import com.acgn.dto.history.HistoryRecordRaw;
import com.acgn.entity.UserAction;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface UserActionMapper extends BaseMapper<UserAction> {

    List<HistoryRecordRaw> selectHistoryPage(
            @Param("userId") Long userId,
            @Param("contentType") Integer contentType,
            @Param("keyword") String keyword,
            @Param("actions") List<Integer> actions,
            @Param("offset") int offset,
            @Param("size") int size
    );

    long countHistory(
            @Param("userId") Long userId,
            @Param("contentType") Integer contentType,
            @Param("keyword") String keyword,
            @Param("actions") List<Integer> actions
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
}
