package com.acgn.service.impl.game;

import com.acgn.dto.game.ExternalLinkVO;
import com.acgn.dto.game.GameBriefVO;
import com.acgn.dto.game.GameDetailVO;
import com.acgn.dto.game.GamePlatformGameQuery;
import com.acgn.dto.game.GameSearchQuery;
import com.acgn.dto.game.GameStatsVO;
import com.acgn.dto.game.PageResult;
import com.acgn.dto.game.SimplePlatformVO;
import com.acgn.mapper.game.GameMapper;
import com.acgn.mapper.game.GamePlatformMapper;
import com.acgn.mapper.game.GamePlatformRelMapper;
import com.acgn.mapper.game.GameTagMapper;
import com.acgn.mapper.game.GameTagRelMapper;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.util.CollectionUtils;

@Service
@RequiredArgsConstructor
public class GameQueryServiceImpl implements com.acgn.service.game.GameQueryService {

    private final GameMapper gameMapper;
    private final GamePlatformRelMapper gamePlatformRelMapper;
    private final GamePlatformMapper gamePlatformMapper;
    private final GameTagRelMapper gameTagRelMapper;
    private final GameTagMapper gameTagMapper;

    @Override
    public PageResult<GameBriefVO> searchGames(GameSearchQuery query) {
        List<GameBriefVO> all = sampleGameBriefs();
        List<GameBriefVO> filtered = all.stream()
                .filter(item -> query.getKeyword() == null
                        || item.getTitle().toLowerCase().contains(query.getKeyword().toLowerCase()))
                .collect(Collectors.toList());
        int page = query.getPage() == null ? 1 : query.getPage();
        int pageSize = query.getPageSize() == null ? 10 : query.getPageSize();
        int from = Math.max((page - 1) * pageSize, 0);
        int to = Math.min(from + pageSize, filtered.size());
        List<GameBriefVO> items = from >= filtered.size() ? Collections.emptyList() : filtered.subList(from, to);
        return new PageResult<GameBriefVO>()
                .setTotal(filtered.size())
                .setPage(page)
                .setPageSize(pageSize)
                .setItems(items);
    }

    @Override
    public List<GameBriefVO> listPopularGames(int limit) {
        return sampleGameBriefs().stream().limit(limit).collect(Collectors.toList());
    }

    @Override
    public List<GameBriefVO> listUpcomingGames(int limit) {
        return sampleGameBriefs().stream()
                .filter(item -> item.getReleaseDate().isAfter(LocalDate.now()))
                .limit(limit)
                .collect(Collectors.toList());
    }

    @Override
    public List<GameBriefVO> listRecentGames(int limit) {
        return sampleGameBriefs().stream()
                .sorted((a, b) -> b.getReleaseDate().compareTo(a.getReleaseDate()))
                .limit(limit)
                .collect(Collectors.toList());
    }

    @Override
    public GameDetailVO getGameDetail(Long gameId) {
        GameBriefVO brief = sampleGameBriefs().stream()
                .filter(item -> item.getId().equals(gameId))
                .findFirst()
                .orElseGet(() -> sampleGameBriefs().get(0));
        List<String> supportLang = Arrays.asList("中文", "English", "日本語");
        return new GameDetailVO()
                .setId(brief.getId())
                .setTitle(brief.getTitle())
                .setDescrBrief(brief.getDescrBrief())
                .setCoverUrl(brief.getCoverUrl())
                .setHeroImage("https://example.com/game/hero.jpg")
                .setReleaseDate(brief.getReleaseDate())
                .setDescription("这是一段示例的游戏详细介绍，包含玩法特色与背景故事。")
                .setDeveloper("ACGN Studio")
                .setPublisher("ACGN Publisher")
                .setRegion("全球")
                .setSupportLangList(supportLang)
                .setTags(brief.getTags())
                .setStatus("released")
                .setPlatforms(brief.getPlatforms())
                .setLinks(sampleLinks())
                .setStats(brief.getStats());
    }

    @Override
    public List<GameBriefVO> listPlatformGames(String platformCode, String mode, GamePlatformGameQuery query) {
        List<GameBriefVO> all = sampleGameBriefs();
        List<GameBriefVO> filtered = all.stream()
                .filter(item -> CollectionUtils.isEmpty(item.getPlatforms())
                        || item.getPlatforms().stream().anyMatch(p -> p.getCode().equalsIgnoreCase(platformCode)))
                .collect(Collectors.toList());
        return filtered.stream().limit(query.getPageSize() == null ? 10 : query.getPageSize()).collect(Collectors.toList());
    }

    private List<GameBriefVO> sampleGameBriefs() {
        List<SimplePlatformVO> platforms = Arrays.asList(
                new SimplePlatformVO().setCode("pc").setName("PC").setLogoUrl("https://example.com/logo/pc.png"),
                new SimplePlatformVO().setCode("ps5").setName("PS5").setLogoUrl("https://example.com/logo/ps5.png"));
        GameStatsVO stats = new GameStatsVO().setFavoriteCount(1024L).setViewCount(2048L).setPlayCount(512L);
        List<GameBriefVO> list = new ArrayList<>();
        list.add(new GameBriefVO()
                .setId(1L)
                .setTitle("光之旅人")
                .setCoverUrl("https://example.com/covers/game1.jpg")
                .setReleaseDate(LocalDate.now().minusDays(10))
                .setDescrBrief("一款温柔治愈的冒险游戏")
                .setPlatforms(platforms)
                .setTags(Arrays.asList("冒险", "解谜"))
                .setStats(stats)
                .setFavorite(Boolean.TRUE));
        list.add(new GameBriefVO()
                .setId(2L)
                .setTitle("星际远征")
                .setCoverUrl("https://example.com/covers/game2.jpg")
                .setReleaseDate(LocalDate.now().plusDays(20))
                .setDescrBrief("科幻题材的太空探索")
                .setPlatforms(Collections.singletonList(platforms.get(0)))
                .setTags(Arrays.asList("科幻", "探索"))
                .setStats(new GameStatsVO().setFavoriteCount(300L).setViewCount(800L).setPlayCount(120L))
                .setFavorite(Boolean.FALSE));
        list.add(new GameBriefVO()
                .setId(3L)
                .setTitle("武侠新篇")
                .setCoverUrl("https://example.com/covers/game3.jpg")
                .setReleaseDate(LocalDate.now().minusWeeks(5))
                .setDescrBrief("开放世界武侠动作")
                .setPlatforms(Collections.singletonList(platforms.get(1)))
                .setTags(Arrays.asList("动作", "RPG"))
                .setStats(new GameStatsVO().setFavoriteCount(1500L).setViewCount(3500L).setPlayCount(2500L))
                .setFavorite(Boolean.TRUE));
        return list;
    }

    private List<ExternalLinkVO> sampleLinks() {
        return Arrays.asList(
                new ExternalLinkVO().setLabel("官方网站").setUrl("https://example.com").setType("website"),
                new ExternalLinkVO().setLabel("Steam").setUrl("https://store.steampowered.com").setType("store")
        );
    }
}
