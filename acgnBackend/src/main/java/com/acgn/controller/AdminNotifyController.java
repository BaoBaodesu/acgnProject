package com.acgn.controller;

import com.acgn.common.Result;
import com.acgn.entity.notify.NotifyEvent;
import com.acgn.service.notify.SystemAnnounceService;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequestMapping("/admin/notify")
@RequiredArgsConstructor
public class AdminNotifyController {

    private final SystemAnnounceService systemAnnounceService;

    @PostMapping("/announce")
    @PreAuthorize("hasAuthority('PERM_NOTIFY_PUBLISH')")
    public Result<Void> publish(@RequestBody Map<String, Object> body) {
        String title = body == null ? null : (String) body.get("title");
        String content = body == null ? null : (String) body.get("content");
        Integer level = body != null && body.get("level") != null
                ? Integer.valueOf(body.get("level").toString()) : 0;
        systemAnnounceService.publishAnnounce(title, content, level);
        return Result.success("ok");
    }

    @GetMapping("/list")
    @PreAuthorize("hasAuthority('PERM_NOTIFY_PUBLISH')")
    public Result<Page<NotifyEvent>> list(@RequestParam(defaultValue = "1") int pageNum,
                                          @RequestParam(defaultValue = "20") int pageSize) {
        return Result.success(systemAnnounceService.listAnnounce(pageNum, pageSize));
    }
}
