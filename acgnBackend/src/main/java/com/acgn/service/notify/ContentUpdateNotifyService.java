package com.acgn.service.notify;

import java.util.Map;

public interface ContentUpdateNotifyService {

    void notifyContentUpdated(Integer contentType,
                              Long contentId,
                              String updateKey,
                              String updateTitle,
                              String route,
                              Map<String, Object> extraPayload,
                              boolean force);
}
