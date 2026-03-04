package com.acgn.controller.admin;

import com.acgn.dto.game.GameAdminDetailVO;
import com.acgn.dto.game.GameAdminFormDTO;
import com.acgn.dto.game.GameAdminQuery;
import com.acgn.dto.game.GameAdminVO;
import com.acgn.dto.game.GamePlatformVO;
import com.acgn.service.impl.game.GamePlatformCatalog;
import com.acgn.service.game.GameAdminService;
import com.baomidou.mybatisplus.core.metadata.IPage;
import java.util.List;
import lombok.Getter;
import lombok.RequiredArgsConstructor;
import lombok.Setter;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/admin/game")
@RequiredArgsConstructor
public class GameAdminController {

    private final GameAdminService gameAdminService;

    @GetMapping("/list")
    public IPage<GameAdminVO> list(GameAdminQuery query) {
        return gameAdminService.pageGames(query);
    }

    @GetMapping("/platform/list")
    public List<GamePlatformVO> listPlatforms() {
        return GamePlatformCatalog.all();
    }

    @GetMapping("/{id:\\d+}")
    public GameAdminDetailVO detail(@PathVariable Long id) {
        return gameAdminService.getDetail(id);
    }

    @PostMapping
    public Long create(@RequestBody GameAdminFormDTO form) {
        return gameAdminService.createGame(form);
    }

    @PutMapping("/{id:\\d+}")
    public void update(@PathVariable Long id, @RequestBody GameAdminFormDTO form) {
        form.setId(id);
        gameAdminService.updateGame(form);
    }

    @PatchMapping("/{id:\\d+}/status")
    public void updateStatus(@PathVariable Long id, @RequestBody StatusUpdateRequest req) {
        gameAdminService.updateStatus(id, req.getStatus());
    }

    @DeleteMapping("/{id:\\d+}")
    public void delete(@PathVariable Long id) {
        gameAdminService.deleteGame(id);
    }

    @Getter
    @Setter
    public static class StatusUpdateRequest {
        private Integer status;
    }
}
