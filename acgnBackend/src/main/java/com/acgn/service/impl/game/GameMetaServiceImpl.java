package com.acgn.service.impl.game;

import com.acgn.dto.game.GameBriefVO;
import com.acgn.dto.game.GameTagVO;
import com.acgn.dto.game.PlatformDetailVO;
import com.acgn.dto.game.SimplePlatformVO;
import com.acgn.service.game.GameMetaService;
import java.time.LocalDate;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class GameMetaServiceImpl implements GameMetaService {

    @Override
    public List<SimplePlatformVO> listPlatforms() {
        return Arrays.asList(
                new SimplePlatformVO().setCode("pc").setName("PC").setLogoUrl("https://example.com/logo/pc.png"),
                new SimplePlatformVO().setCode("ps5").setName("PS5").setLogoUrl("https://example.com/logo/ps5.png"),
                new SimplePlatformVO().setCode("switch").setName("Switch").setLogoUrl("https://example.com/logo/switch.png")
        );
    }

    @Override
    public List<GameTagVO> listTags() {
        return Arrays.asList(
                new GameTagVO().setId(1L).setName("RPG").setSlug("rpg").setType("genre").setDescription("角色扮演"),
                new GameTagVO().setId(2L).setName("冒险").setSlug("adventure").setType("genre").setDescription("冒险探索"),
                new GameTagVO().setId(3L).setName("独立").setSlug("indie").setType("label").setDescription("独立游戏")
        );
    }

    @Override
    public PlatformDetailVO getPlatformDetail(String code) {
        SimplePlatformVO platform = listPlatforms().stream()
                .filter(p -> p.getCode().equalsIgnoreCase(code))
                .findFirst()
                .orElse(new SimplePlatformVO().setCode(code).setName(code.toUpperCase()));
        GameBriefVO sampleGame = new GameBriefVO()
                .setId(100L)
                .setTitle("平台热门游戏")
                .setCoverUrl("https://example.com/covers/platform.jpg")
                .setReleaseDate(LocalDate.now().minusDays(30))
                .setDescrBrief("该平台的热门作品")
                .setPlatforms(Collections.singletonList(platform));
        return new PlatformDetailVO()
                .setCode(platform.getCode())
                .setName(platform.getName())
                .setLogoUrl(platform.getLogoUrl())
                .setDescription("平台详情介绍，包含硬件特点与独占内容。")
                .setEnabled(Boolean.TRUE)
                .setFeaturedGames(Collections.singletonList(sampleGame));
    }
}
