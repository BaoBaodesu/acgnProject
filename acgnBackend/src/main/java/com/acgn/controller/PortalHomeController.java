package com.acgn.controller;

import com.acgn.common.Result;
import com.acgn.service.portal.HomePageConfigService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;

@RestController
@RequestMapping("/portal/home")
@RequiredArgsConstructor
public class PortalHomeController {

    private final HomePageConfigService homePageConfigService;

    @GetMapping
    public Result portalHome(
            @RequestParam(required = false, defaultValue = "2") Integer animeMin,
            @RequestParam(required = false, defaultValue = "2") Integer comicMin,
            @RequestParam(required = false, defaultValue = "2") Integer novelMin,
            @RequestParam(required = false, defaultValue = "2") Integer gameMin,
            @RequestParam(required = false) String excludeRecommendIds,
            @RequestParam(required = false) Long recommendNonce) {
        Map<String, Integer> typeMinimums = new HashMap<>();
        typeMinimums.put("anime", animeMin != null ? animeMin : 2);
        typeMinimums.put("comic", comicMin != null ? comicMin : 2);
        typeMinimums.put("novel", novelMin != null ? novelMin : 2);
        typeMinimums.put("game", gameMin != null ? gameMin : 2);
        return Result.success(homePageConfigService.getHomeDataForUser(typeMinimums, parseIds(excludeRecommendIds), recommendNonce));
    }

    private Set<Long> parseIds(String idsText) {
        if (idsText == null || idsText.trim().isEmpty()) {
            return Collections.emptySet();
        }
        String[] parts = idsText.split(",");
        Set<Long> ids = new LinkedHashSet<>();
        for (String part : parts) {
            if (part == null) {
                continue;
            }
            String value = part.trim();
            if (value.isEmpty()) {
                continue;
            }
            try {
                ids.add(Long.parseLong(value));
            } catch (NumberFormatException ignore) {
                // Ignore invalid value in query string.
            }
        }
        return ids;
    }
}
