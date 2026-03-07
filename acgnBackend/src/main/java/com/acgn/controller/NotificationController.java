package com.acgn.controller;

import com.acgn.common.CustomResponse;
import com.acgn.common.LoginUserProvider;
import com.acgn.common.notify.SseEmitterManager;
import com.acgn.dto.IdListRequest;
import com.acgn.dto.PageResult;
import com.acgn.service.notify.NotificationService;
import com.acgn.service.notify.dto.NotifyDTO;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.io.IOException;
import java.util.List;

@RestController
@RequestMapping("/notify")
@RequiredArgsConstructor
public class NotificationController {

    private final NotificationService notificationService;
    private final LoginUserProvider loginUserProvider;
    private final SseEmitterManager sseEmitterManager;

    @GetMapping("/unread/count")
    public CustomResponse<Integer> unreadCount() {
        Long uid = loginUserProvider.getCurrentUserId();
        int count = notificationService.countUnread(uid);
        return CustomResponse.success(count);
    }

    @GetMapping("/list")
    public CustomResponse<PageResult<NotifyDTO>> list(
            @RequestParam(value = "category", required = false) Integer category,
            @RequestParam(value = "page", defaultValue = "1") int page,
            @RequestParam(value = "size", defaultValue = "20") int size) {

        Long uid = loginUserProvider.getCurrentUserId();
        List<NotifyDTO> data = notificationService.queryUserNotifications(uid, category, page, size);
        int total = notificationService.countUserNotifications(uid, category);
        PageResult<NotifyDTO> result = new PageResult<NotifyDTO>()
                .setItems(data)
                .setTotal(total)
                .setPage(page)
                .setPageSize(size);
        return CustomResponse.success(result);
    }

    @GetMapping(value = "/sse/subscribe", produces = "text/event-stream;charset=UTF-8")
    public SseEmitter subscribe() {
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
        return sseEmitterManager.connect(uid);
    }

    @PostMapping("/read")
    public CustomResponse<Void> markRead(@RequestBody IdListRequest req) {
        Long uid = loginUserProvider.getCurrentUserId();
        notificationService.markRead(uid, req.getIds());
        return CustomResponse.success();
    }

    @PostMapping("/read/all")
    public CustomResponse<Void> markAllRead(@RequestParam(value = "category", required = false) Integer category) {
        Long uid = loginUserProvider.getCurrentUserId();
        notificationService.markAllRead(uid, category);
        return CustomResponse.success();
    }
}
