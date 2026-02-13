package com.acgn.controller.admin;

import com.acgn.common.CustomResponse;
import com.acgn.dto.game.news.GameNewsAdminQueryRequest;
import com.acgn.dto.game.news.GameNewsAdminSaveRequest;
import com.acgn.service.game.GameNewsAdminService;
import com.acgn.vo.common.PageResponse;
import com.acgn.vo.game.news.GameNewsAdminDetailVO;
import com.acgn.vo.game.news.GameNewsAdminListItemVO;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/admin/game/news")
@RequiredArgsConstructor
public class GameNewsAdminController {

    private final GameNewsAdminService gameNewsAdminService;

    @GetMapping
    public CustomResponse<PageResponse<GameNewsAdminListItemVO>> page(GameNewsAdminQueryRequest req) {
        return CustomResponse.success(gameNewsAdminService.page(req));
    }

    @GetMapping("/{id:\\d+}")
    public CustomResponse<GameNewsAdminDetailVO> detail(@PathVariable Long id) {
        return CustomResponse.success(gameNewsAdminService.detail(id));
    }

    @PostMapping
    public CustomResponse<Long> create(@RequestBody GameNewsAdminSaveRequest req) {
        return CustomResponse.success(gameNewsAdminService.create(req));
    }

    @PutMapping("/{id:\\d+}")
    public CustomResponse<Void> update(@PathVariable Long id, @RequestBody GameNewsAdminSaveRequest req) {
        req.setId(id);
        gameNewsAdminService.update(req);
        return CustomResponse.success();
    }

    @PutMapping("/{id:\\d+}/status")
    public CustomResponse<Void> updateStatus(@PathVariable Long id, @RequestParam Integer status) {
        gameNewsAdminService.updateStatus(id, status);
        return CustomResponse.success();
    }

    @DeleteMapping("/{id:\\d+}")
    public CustomResponse<Void> remove(@PathVariable Long id) {
        gameNewsAdminService.remove(id);
        return CustomResponse.success();
    }
}
