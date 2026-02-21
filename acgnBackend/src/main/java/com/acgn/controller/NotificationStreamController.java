package com.acgn.controller;

import com.acgn.common.LoginUserProvider;
import com.acgn.service.notify.NotifyRealtimeHub;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.io.IOException;

@RestController
@RequestMapping("/notify")
@RequiredArgsConstructor
public class NotificationStreamController {

    private final LoginUserProvider loginUserProvider;
    private final NotifyRealtimeHub notifyRealtimeHub;

    @GetMapping("/stream")
    public SseEmitter stream() {
        Long uid = loginUserProvider.getCurrentUserIdOrNullFromHeaderOrQuery("token");
        if (uid == null) {
            SseEmitter emitter = new SseEmitter(0L);
            try {
                emitter.send(SseEmitter.event().name("error").data("UNAUTHORIZED"));
            } catch (IOException ignore) {
                // Ignore write failure on unauthorized stream bootstrap.
            } finally {
                emitter.complete();
            }
            return emitter;
        }
        return notifyRealtimeHub.subscribe(uid);
    }
}
