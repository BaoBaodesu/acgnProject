package com.acgn.controller;

import com.acgn.common.CustomResponse;
import com.acgn.common.LoginUserProvider;
import com.acgn.dto.history.HistoryPageDTO;
import com.acgn.dto.history.HistoryRecordTestRequest;
import com.acgn.service.history.HistoryService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.Collections;
import java.util.Map;

@RestController
@RequestMapping("/history")
@RequiredArgsConstructor
public class HistoryController {

    private final HistoryService historyService;
    private final LoginUserProvider loginUserProvider;

    @GetMapping
    public CustomResponse<HistoryPageDTO> list(@RequestParam(defaultValue = "all") String type,
                                               @RequestParam(required = false) String keyword,
                                               @RequestParam(defaultValue = "1") int page,
                                               @RequestParam(defaultValue = "20") int size,
                                               @RequestParam(defaultValue = "false") boolean includeSubscribe) {
        Long userId = loginUserProvider.getCurrentUserId();
        HistoryPageDTO dto = historyService.getUserHistory(userId, type, keyword, page, size, includeSubscribe);
        return CustomResponse.success(dto);
    }

    @DeleteMapping("/clear")
    public CustomResponse<Void> clear() {
        Long userId = loginUserProvider.getCurrentUserId();
        historyService.clearHistory(userId);
        return CustomResponse.success();
    }

    @DeleteMapping("/{contentId}")
    public CustomResponse<Void> remove(@PathVariable Long contentId, @RequestParam Integer contentType) {
        Long userId = loginUserProvider.getCurrentUserId();
        historyService.removeHistoryItem(userId, contentId, contentType);
        return CustomResponse.success();
    }

    @GetMapping("/status")
    public CustomResponse<Map<String, Boolean>> status() {
        Long userId = loginUserProvider.getCurrentUserId();
        boolean paused = historyService.isPaused(userId);
        return CustomResponse.success(Collections.singletonMap("paused", paused));
    }

    @PostMapping("/pause")
    public CustomResponse<Void> pause() {
        Long userId = loginUserProvider.getCurrentUserId();
        historyService.setPaused(userId, true);
        return CustomResponse.success();
    }

    @PostMapping("/resume")
    public CustomResponse<Void> resume() {
        Long userId = loginUserProvider.getCurrentUserId();
        historyService.setPaused(userId, false);
        return CustomResponse.success();
    }

    @PostMapping("/record")
    public CustomResponse<Void> record(@RequestBody HistoryRecordTestRequest request) {
        Long userId = loginUserProvider.getCurrentUserId();
        long progressValue = request.getProgressValue() == null ? 0L : request.getProgressValue();
        historyService.recordView(userId, request.getContentId(), request.getContentType(),
                progressValue, request.getExtra());
        return CustomResponse.success();
    }
}
