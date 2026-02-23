package com.acgn.service.notify.impl;

import com.acgn.common.enums.BizType;
import com.acgn.entity.notify.NotifyEvent;
import com.acgn.mapper.notify.NotifyEventMapper;
import com.acgn.service.notify.SystemAnnounceService;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@RequiredArgsConstructor
public class SystemAnnounceServiceImpl implements SystemAnnounceService {

    private final NotifyEventMapper notifyEventMapper;

    @Override
    public void publishAnnounce(String title, String content, Integer level) {
        NotifyEvent event = new NotifyEvent();
        event.setBizType(BizType.SYSTEM_ANNOUNCE);
        event.setTargetType(4);
        event.setTargetId(0L);
        event.setTitle(title);
        event.setContent(content);
        event.setLevel(level == null ? 0 : level);
        event.setAggregateCount(1);
        event.setPayload("{\"scope\":\"ALL\"}");
        notifyEventMapper.insert(event);
    }

    @Override
    public Page<NotifyEvent> listAnnounce(int pageNum, int pageSize) {
        int current = Math.max(pageNum, 1);
        int size = Math.max(pageSize, 1);
        int offset = (current - 1) * size;
        List<NotifyEvent> records = notifyEventMapper.selectAnnouncePage(offset, size);
        long total = notifyEventMapper.countAnnounce();
        Page<NotifyEvent> page = new Page<NotifyEvent>(current, size);
        page.setRecords(records);
        page.setTotal(total);
        return page;
    }
}
