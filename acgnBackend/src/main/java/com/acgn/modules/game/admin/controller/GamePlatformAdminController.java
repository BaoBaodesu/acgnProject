package com.acgn.modules.game.admin.controller;

import com.acgn.common.CustomResponse;
import com.acgn.dto.game.PageResult;
import com.acgn.modules.game.admin.entity.GamePlatform;
import com.acgn.modules.game.admin.service.GamePlatformAdminService;
import com.acgn.modules.game.admin.vo.GamePlatformOptionVO;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/admin/game/platform")
@RequiredArgsConstructor
@PreAuthorize("hasRole('ADMIN')")
@Validated
public class GamePlatformAdminController {

    private final GamePlatformAdminService platformAdminService;

    @GetMapping("/options")
    public CustomResponse<List<GamePlatformOptionVO>> options() {
        return CustomResponse.success(platformAdminService.listAllEnabled());
    }

    @GetMapping("/page")
    public CustomResponse<PageResult<GamePlatform>> page(
            @RequestParam(required = false) String keyword,
            @RequestParam(defaultValue = "1") Integer pageNo,
            @RequestParam(defaultValue = "20") Integer pageSize
    ) {
        return CustomResponse.success(platformAdminService.pagePlatform(keyword, pageNo, pageSize));
    }

    @PostMapping
    public CustomResponse<Void> create(@RequestBody GamePlatform platform) {
        platformAdminService.createPlatform(platform);
        return CustomResponse.success();
    }

    @PutMapping("/{id}")
    public CustomResponse<Void> update(@PathVariable Long id, @RequestBody GamePlatform platform) {
        platform.setId(id);
        platformAdminService.updatePlatform(platform);
        return CustomResponse.success();
    }

    @PatchMapping("/{id}/enabled")
    public CustomResponse<Void> updateEnabled(@PathVariable Long id, @RequestParam Boolean enabled) {
        platformAdminService.updateEnabled(id, enabled);
        return CustomResponse.success();
    }

    @DeleteMapping("/{id}")
    public CustomResponse<Void> delete(@PathVariable Long id) {
        platformAdminService.deleteLogic(id);
        return CustomResponse.success();
    }
}
