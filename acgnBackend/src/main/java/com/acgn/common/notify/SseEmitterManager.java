package com.acgn.common.notify;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.io.IOException;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Component
public class SseEmitterManager {

    private static final Logger log = LoggerFactory.getLogger(SseEmitterManager.class);

    private final Map<Long, SseEmitter> emitters = new ConcurrentHashMap<Long, SseEmitter>();

    public SseEmitter connect(Long uid) {
        SseEmitter emitter = new SseEmitter(30 * 60 * 1000L);
        emitters.put(uid, emitter);
        emitter.onCompletion(() -> emitters.remove(uid));
        emitter.onTimeout(() -> emitters.remove(uid));
        emitter.onError(e -> emitters.remove(uid));
        return emitter;
    }

    public void pushUnread(Long uid, int unreadCount) {
        SseEmitter emitter = emitters.get(uid);
        if (emitter == null) {
            return;
        }
        try {
            emitter.send(SseEmitter.event().name("unread").data("{\"unreadCount\":" + unreadCount + "}"));
        } catch (IOException e) {
            log.warn("SSE push failed uid={}, removing emitter", uid);
            emitters.remove(uid);
        }
    }

    public boolean isOnline(Long uid) {
        return emitters.containsKey(uid);
    }
}
