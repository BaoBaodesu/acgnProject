package com.acgn.service.notify;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.io.IOException;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Component
public class NotifyRealtimeHub {

    private static final long TIMEOUT_MS = 30L * 60L * 1000L;

    private final ObjectMapper objectMapper = new ObjectMapper();
    private final Map<Long, SseEmitter> emitterMap = new ConcurrentHashMap<Long, SseEmitter>();

    public SseEmitter subscribe(Long uid) {
        SseEmitter emitter = new SseEmitter(TIMEOUT_MS);
        emitterMap.put(uid, emitter);
        emitter.onCompletion(() -> emitterMap.remove(uid));
        emitter.onTimeout(() -> emitterMap.remove(uid));
        emitter.onError(ex -> emitterMap.remove(uid));
        publish(uid, "CONNECTED", 0);
        return emitter;
    }

    public void publish(Long uid, String type, int unreadDelta) {
        SseEmitter emitter = emitterMap.get(uid);
        if (emitter == null) {
            return;
        }
        try {
            String payload = objectMapper.writeValueAsString(new EventPayload(type, unreadDelta));
            emitter.send(SseEmitter.event().name("notify").data(payload));
        } catch (IOException ex) {
            emitter.complete();
            emitterMap.remove(uid);
        }
    }

    public static class EventPayload {
        private final String type;
        private final int unreadDelta;

        public EventPayload(String type, int unreadDelta) {
            this.type = type;
            this.unreadDelta = unreadDelta;
        }

        public String getType() {
            return type;
        }

        public int getUnreadDelta() {
            return unreadDelta;
        }
    }
}
