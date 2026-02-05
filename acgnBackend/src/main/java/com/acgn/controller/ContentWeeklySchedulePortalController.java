package com.acgn.controller;

import com.acgn.common.ContentType;
import com.acgn.common.CustomResponse;
import com.acgn.dto.schedule.WeeklyScheduleView;
import com.acgn.service.schedule.ContentWeeklyScheduleService;
import lombok.RequiredArgsConstructor;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/portal/weekly-schedule")
@RequiredArgsConstructor
public class ContentWeeklySchedulePortalController {

    private final ContentWeeklyScheduleService scheduleService;

    @GetMapping
    public CustomResponse<List<WeeklyScheduleView>> list(@RequestParam(required = false) Integer contentType,
                                                         @RequestParam(required = false) String type) {
        Integer resolved = resolveContentType(contentType, type);
        if (resolved == null) {
            return CustomResponse.error("缺少或非法的内容类型");
        }
        return CustomResponse.success(scheduleService.listActiveByContentType(resolved));
    }

    private Integer resolveContentType(Integer contentType, String type) {
        if (contentType != null) {
            return contentType;
        }
        if (!StringUtils.hasText(type)) {
            return null;
        }
        String normalized = type.trim().toLowerCase();
        switch (normalized) {
            case "anime":
                return ContentType.ANIME.getCode();
            case "comic":
                return ContentType.COMIC.getCode();
            case "novel":
                return ContentType.NOVEL.getCode();
            default:
                return null;
        }
    }
}
