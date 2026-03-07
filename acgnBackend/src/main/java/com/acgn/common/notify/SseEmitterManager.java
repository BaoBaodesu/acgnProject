package com.acgn.common.notify;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.io.IOException;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArraySet;

@Component
public class SseEmitterManager {

    private static final Logger log = LoggerFactory.getLogger(SseEmitterManager.class);

    private final Map<Long, Set<SseEmitter>> emitters = new ConcurrentHashMap<Long, Set<SseEmitter>>();

    public SseEmitter connect(Long uid) {
        SseEmitter emitter = new SseEmitter(30 * 60 * 1000L);
        emitters.compute(uid, (k, set) -> {
            Set<SseEmitter> s = set != null ? set : new CopyOnWriteArraySet<SseEmitter>();
            s.add(emitter);
            return s;
        });
        emitter.onCompletion(() -> removeEmitter(uid, emitter));
        emitter.onTimeout(() -> removeEmitter(uid, emitter));
        emitter.onError(e -> removeEmitter(uid, emitter));
        return emitter;
    }

    private void removeEmitter(Long uid, SseEmitter emitter) {
        emitters.computeIfPresent(uid, (k, set) -> {
            set.remove(emitter);
            return set.isEmpty() ? null : set;
        });
    }

    public void pushUnread(Long uid, int unreadCount) {
        Set<SseEmitter> set = emitters.get(uid);
        if (set == null || set.isEmpty()) {
            return;
        }
        String data = "{\"unreadCount\":" + unreadCount + "}";
        for (SseEmitter emitter : set) {
            try {
                emitter.send(SseEmitter.event().name("unread").data(data));
            } catch (IOException | IllegalStateException e) {
                // Client may close tab or reconnect; treat as normal disconnect cleanup.
                log.debug("SSE push failed uid={}, removing emitter", uid);
                try {
                    emitter.complete();
                } catch (Exception ignore) {
                    // No-op
                }
                removeEmitter(uid, emitter);
            }
        }
    }

    public boolean isOnline(Long uid) {
        Set<SseEmitter> set = emitters.get(uid);
        return set != null && !set.isEmpty();
    }
}
