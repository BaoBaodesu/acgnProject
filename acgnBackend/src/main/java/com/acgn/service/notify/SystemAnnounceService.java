package com.acgn.service.notify;

import com.acgn.entity.notify.NotifyEvent;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;

public interface SystemAnnounceService {
    void publishAnnounce(String title, String content, Integer level);

    Page<NotifyEvent> listAnnounce(int pageNum, int pageSize);
}
