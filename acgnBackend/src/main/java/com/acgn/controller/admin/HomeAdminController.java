package com.acgn.controller.admin;

import com.acgn.common.Result;
import com.acgn.dto.HomeConfigDTO;
import com.acgn.service.portal.HomePageConfigService;
import javax.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/admin/home")
@RequiredArgsConstructor
@Validated
@PreAuthorize("hasAuthority('PERM_CONTENT_WRITE')")
public class HomeAdminController {

    private final HomePageConfigService homePageConfigService;

    @GetMapping("/config")
    public Result getConfig() {
        return Result.success(homePageConfigService.getDraftConfig());
    }

    @PostMapping("/config/init")
    @PreAuthorize("hasAuthority('PERM_SYSTEM_CONFIG_INIT')")
    public Result initConfig() {
        return Result.success(homePageConfigService.initConfig());
    }

    @PutMapping("/config")
    public Result saveDraft(@RequestBody @Valid HomeConfigDTO dto) {
        return Result.success(homePageConfigService.saveDraft(dto));
    }

    @PostMapping("/publish")
    @PreAuthorize("hasAuthority('PERM_SYSTEM_CONFIG_PUBLISH')")
    public Result publishConfig(@RequestBody @Valid HomeConfigDTO dto) {
        return Result.success(homePageConfigService.publishConfig(dto));
    }

    @GetMapping("/content/search")
    public Result searchContent(
            @RequestParam(required = false) Integer type,
            @RequestParam(required = false) String keyword,
            @RequestParam(defaultValue = "1") Integer page,
            @RequestParam(defaultValue = "10") Integer pageSize) {
        return homePageConfigService.searchContent(type, keyword, page, pageSize);
    }

    @GetMapping("/config/history")
    public Result getConfigHistory(
            @RequestParam(defaultValue = "1") Integer page,
            @RequestParam(defaultValue = "10") Integer pageSize) {
        return homePageConfigService.getConfigHistory(page, pageSize);
    }

    @PostMapping("/config/rollback/{historyId}")
    @PreAuthorize("hasAuthority('PERM_SYSTEM_CONFIG_ROLLBACK')")
    public Result rollbackToVersion(@PathVariable Long historyId) {
        return Result.success(homePageConfigService.rollbackToHistory(historyId));
    }

    @PostMapping("/cache/refresh/{sectionKey}")
    @PreAuthorize("hasAuthority('PERM_SYSTEM_CACHE_REFRESH')")
    public Result refreshSectionCache(@PathVariable String sectionKey) {
        homePageConfigService.refreshSectionCache(sectionKey);
        return Result.success("缓存已刷新");
    }

    @PostMapping("/cache/refresh-all")
    @PreAuthorize("hasAuthority('PERM_SYSTEM_CACHE_REFRESH_ALL')")
    public Result refreshAllCache() {
        homePageConfigService.refreshAllCache();
        return Result.success("全部缓存已刷新");
    }

    @PostMapping("/section/{sectionKey}/item/{contentId}/toggle")
    public Result toggleSectionItem(
            @PathVariable String sectionKey,
            @PathVariable Long contentId,
            @RequestParam Long configId,
            @RequestParam Integer enabled) {
        homePageConfigService.toggleSectionItemEnabled(configId, sectionKey, contentId, enabled);
        return Result.success("状态已更新");
    }
}
