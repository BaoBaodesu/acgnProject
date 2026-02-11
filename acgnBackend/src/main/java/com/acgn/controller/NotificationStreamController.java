package com.acgn.controller;

import com.acgn.common.LoginUserProvider;
import com.acgn.service.notify.NotifyRealtimeHub;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

@RestController
@RequestMapping("/notify")
@RequiredArgsConstructor
public class NotificationStreamController {

    private final LoginUserProvider loginUserProvider;
    private final NotifyRealtimeHub notifyRealtimeHub;

    @GetMapping("/stream")
    public SseEmitter stream() {
        Long uid = loginUserProvider.getCurrentUserId();
        return notifyRealtimeHub.subscribe(uid);
    }
}
