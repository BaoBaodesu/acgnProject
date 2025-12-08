package com.acgn.service.impl.game;

import com.acgn.dto.MyGameItemVO;
import com.acgn.dto.MyGameQuery;
import com.acgn.dto.PageResult;
import com.acgn.dto.SimplePlatformVO;
import com.acgn.mapper.GameLibraryMapper;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import com.acgn.service.game.GameLibraryService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class GameLibraryServiceImpl implements GameLibraryService {

    private final GameLibraryMapper gameLibraryMapper;

    @Override
    public PageResult<MyGameItemVO> pageMyGames(Long userId, MyGameQuery query) {
        List<MyGameItemVO> list = sampleLibrary();
        int page = query.getPage() == null ? 1 : query.getPage();
        int pageSize = query.getPageSize() == null ? 10 : query.getPageSize();
        int from = Math.max((page - 1) * pageSize, 0);
        int to = Math.min(from + pageSize, list.size());
        List<MyGameItemVO> items = from >= list.size() ? Collections.emptyList() : list.subList(from, to);
        return new PageResult<MyGameItemVO>()
                .setTotal(list.size())
                .setPage(page)
                .setPageSize(pageSize)
                .setItems(items);
    }

    @Override
    public void updateGameStatus(Long userId, Long gameId, String status) {
        // TODO: 持久化用户游戏状态
    }

    @Override
    public void toggleFavorite(Long userId, Long gameId, boolean favorite) {
        // TODO: 更新收藏状态
    }

    @Override
    public void removeFromLibrary(Long userId, Long gameId) {
        // TODO: 从游戏库中移除记录
    }

    private List<MyGameItemVO> sampleLibrary() {
        List<SimplePlatformVO> platforms = Arrays.asList(
                new SimplePlatformVO().setCode("pc").setName("PC").setLogoUrl("https://example.com/logo/pc.png"),
                new SimplePlatformVO().setCode("ps5").setName("PS5").setLogoUrl("https://example.com/logo/ps5.png"));
        return Arrays.asList(
                new MyGameItemVO()
                        .setId(1L)
                        .setTitle("光之旅人")
                        .setCoverUrl("https://example.com/covers/game1.jpg")
                        .setReleaseDate(LocalDate.now().minusDays(10))
                        .setPlatforms(platforms)
                        .setUserStatus("playing")
                        .setLastPlayed(LocalDateTime.now().minusDays(1))
                        .setAddedDate(LocalDateTime.now().minusWeeks(1))
                        .setIsFavorited(Boolean.TRUE),
                new MyGameItemVO()
                        .setId(2L)
                        .setTitle("星际远征")
                        .setCoverUrl("https://example.com/covers/game2.jpg")
                        .setReleaseDate(LocalDate.now().plusDays(20))
                        .setPlatforms(Collections.singletonList(platforms.get(0)))
                        .setUserStatus("not_started")
                        .setLastPlayed(LocalDateTime.now().minusDays(5))
                        .setAddedDate(LocalDateTime.now().minusDays(2))
                        .setIsFavorited(Boolean.FALSE)
        );
    }
}
