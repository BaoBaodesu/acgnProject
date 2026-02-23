package com.acgn.mapper.notify;

import com.acgn.entity.notify.UserNotifyInbox;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface UserNotifyInboxMapper {

    int insert(UserNotifyInbox inbox);

    int batchInsert(@Param("list") List<UserNotifyInbox> list);

    List<UserNotifyInbox> selectByUidAndCategory(
            @Param("uid") Long uid,
            @Param("category") Integer category,
            @Param("offset") int offset,
            @Param("limit") int limit
    );

    int countUnreadByUid(@Param("uid") Long uid);

    int countByUidAndCategory(@Param("uid") Long uid, @Param("category") Integer category);

    int markRead(@Param("uid") Long uid, @Param("ids") List<Long> ids);

    int markAllRead(@Param("uid") Long uid, @Param("category") Integer category);

    int countGlobalAnnounceNotInInbox(@Param("uid") Long uid, @Param("userCreateTime") java.util.Date userCreateTime);

    java.util.List<com.acgn.entity.notify.NotifyEvent> selectGlobalAnnounceNotInInbox(@Param("uid") Long uid, @Param("userCreateTime") java.util.Date userCreateTime);

    int updateInboxTitleByNotifyId(@Param("notifyId") Long notifyId, @Param("uid") Long uid);
}
