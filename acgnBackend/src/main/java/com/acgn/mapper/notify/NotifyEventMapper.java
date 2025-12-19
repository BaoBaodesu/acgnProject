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
}
