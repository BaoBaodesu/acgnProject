package com.acgn.mapper.notify;

import com.acgn.entity.notify.NotifyEvent;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface NotifyEventMapper {
    int insert(NotifyEvent event);

    NotifyEvent selectById(@Param("id") Long id);

    List<NotifyEvent> selectByIds(@Param("ids") List<Long> ids);

    NotifyEvent selectLatestByDedupKey(@Param("dedupKey") String dedupKey);

    NotifyEvent selectRecentByBizActorTarget(@Param("bizType") String bizType,
                                             @Param("actorUid") Long actorUid,
                                             @Param("targetType") Integer targetType,
                                             @Param("targetId") Long targetId,
                                             @Param("seconds") int seconds);

    int upsertByDedupKey(NotifyEvent event);

    NotifyEvent selectByDedupKey(@Param("dedupKey") String dedupKey);

    java.util.List<NotifyEvent> selectAnnouncePage(@Param("offset") int offset, @Param("limit") int limit);

    long countAnnounce();
}
