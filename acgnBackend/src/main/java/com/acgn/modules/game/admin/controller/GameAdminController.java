package com.acgn.modules.game.admin.controller;

import com.acgn.common.CustomResponse;
import com.acgn.dto.game.PageResult;
import com.acgn.modules.game.admin.dto.GameAdminQueryDTO;
import com.acgn.modules.game.admin.dto.GameAdminSaveDTO;
import com.acgn.modules.game.admin.service.GameAdminService;
import com.acgn.modules.game.admin.vo.GameAdminDetailVO;
import com.acgn.modules.game.admin.vo.GameAdminListVO;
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

@RestController
@RequestMapping("/api/admin/game")
@RequiredArgsConstructor
@PreAuthorize("hasRole('ADMIN')")
@Validated
public class GameAdminController {

    private final GameAdminService gameAdminService;

    @GetMapping("/list")
    public CustomResponse<PageResult<GameAdminListVO>> pageGames(GameAdminQueryDTO queryDTO) {
        return CustomResponse.success(gameAdminService.pageGames(queryDTO));
    }

    @GetMapping("/{id}")
    public CustomResponse<GameAdminDetailVO> detail(@PathVariable Long id) {
        return CustomResponse.success(gameAdminService.getDetail(id));
    }

    @PostMapping
    public CustomResponse<Long> create(@RequestBody GameAdminSaveDTO dto) {
        Long id = gameAdminService.createGame(dto);
        return CustomResponse.success(id);
    }

    @PutMapping("/{id}")
    public CustomResponse<Void> update(@PathVariable Long id, @RequestBody GameAdminSaveDTO dto) {
        dto.setId(id);
        gameAdminService.updateGame(dto);
        return CustomResponse.success();
    }

    @PatchMapping("/{id}/status")
    public CustomResponse<Void> updateStatus(@PathVariable Long id, @RequestParam Integer status) {
        gameAdminService.updateStatus(id, status);
        return CustomResponse.success();
    }

    @DeleteMapping("/{id}")
    public CustomResponse<Void> delete(@PathVariable Long id) {
        gameAdminService.deleteLogic(id);
        return CustomResponse.success();
    }
}
