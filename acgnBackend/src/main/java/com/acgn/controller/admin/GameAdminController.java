package com.acgn.controller.admin;

import com.acgn.common.Result;
import com.acgn.dto.HomeConfigDTO;
import com.acgn.dto.game.GameAdminDetailVO;
import com.acgn.dto.game.GameAdminFormDTO;
import com.acgn.dto.game.GameAdminQuery;
import com.acgn.dto.game.GameAdminVO;
import com.acgn.dto.game.GameBannerItemVO;
import com.acgn.dto.game.GamePlatformVO;
import com.acgn.service.impl.game.GamePlatformCatalog;
import com.acgn.service.game.GameAdminService;
import com.acgn.service.portal.HomePageConfigService;
import com.baomidou.mybatisplus.core.metadata.IPage;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import lombok.Getter;
import lombok.RequiredArgsConstructor;
import lombok.Setter;
import org.springframework.security.access.prepost.PreAuthorize;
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
@PreAuthorize("hasAuthority('PERM_CONTENT_WRITE')")
public class GameAdminController {

    private final GameAdminService gameAdminService;
    private final HomePageConfigService homePageConfigService;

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

    @GetMapping("/banner-list")
    public Result<List<GameBannerItemVO>> listBannerGames() {
        return Result.success(gameAdminService.listBannerGamesForAdmin());
    }

    @PatchMapping("/{id:\\d+}/clear-banner")
    public Result<Void> clearBanner(@PathVariable Long id) {
        gameAdminService.clearBanner(id);
        return Result.success(null);
    }

    @GetMapping("/home-config")
    public Result<Map<String, Object>> getGameHomeConfig() {
        HomeConfigDTO dto = homePageConfigService.getDraftConfig();
        Object payload = dto != null ? dto.getPayload() : null;
        if (payload instanceof Map) {
            Object gameHome = ((Map<?, ?>) payload).get("gameHome");
            if (gameHome instanceof Map) {
                return Result.success(normalizeGameHomeConfig((Map<String, Object>) gameHome));
            }
        }
        return Result.success(defaultGameHomeConfig());
    }

    @PostMapping("/home-config")
    @SuppressWarnings("unchecked")
    public Result<Map<String, Object>> saveGameHomeConfig(@RequestBody Map<String, Object> body) {
        HomeConfigDTO dto = homePageConfigService.getDraftConfig();
        Object payloadObj = dto != null ? dto.getPayload() : null;
        Map<String, Object> payload = payloadObj instanceof Map
                ? new HashMap<>((Map<String, Object>) payloadObj)
                : new HashMap<>();
        payload.put("gameHome", body);
        if (dto == null) {
            dto = homePageConfigService.initConfig();
        }
        dto.setPayload(payload);
        homePageConfigService.saveDraft(dto);
        return Result.success(normalizeGameHomeConfig(body));
    }

    private static Map<String, Object> defaultGameHomeConfig() {
        Map<String, Object> config = new HashMap<>();
        config.put("bannerList", listOf(defaultItem()));
        config.put("hotGames", listOf(defaultItem()));
        config.put("newGames", listOf(defaultItem()));
        config.put("newsList", listOf(defaultItem()));
        return config;
    }

    private static List<Map<String, Object>> listOf(Map<String, Object> item) {
        List<Map<String, Object>> list = new ArrayList<>();
        list.add(new HashMap<>(item));
        return list;
    }

    private static Map<String, Object> defaultItem() {
        Map<String, Object> item = new HashMap<>();
        item.put("refId", "");
        item.put("weight", 0);
        item.put("display", true);
        return item;
    }

    private static Map<String, Object> normalizeGameHomeConfig(Map<String, Object> map) {
        if (map == null) {
            return defaultGameHomeConfig();
        }
        Map<String, Object> out = new HashMap<>();
        out.put("bannerList", asList(map.get("bannerList")));
        out.put("hotGames", asList(map.get("hotGames")));
        out.put("newGames", asList(map.get("newGames")));
        out.put("newsList", asList(map.get("newsList")));
        return out;
    }

    @SuppressWarnings("unchecked")
    private static List<Map<String, Object>> asList(Object value) {
        if (value instanceof List) {
            List<?> list = (List<?>) value;
            List<Map<String, Object>> result = new ArrayList<>();
            for (Object o : list) {
                if (o instanceof Map) {
                    result.add((Map<String, Object>) o);
                }
            }
            return result.isEmpty() ? listOf(defaultItem()) : result;
        }
        return listOf(defaultItem());
    }

    @Getter
    @Setter
    public static class StatusUpdateRequest {
        private Integer status;
    }
}
