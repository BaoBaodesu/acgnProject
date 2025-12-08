package com.acgn.service.impl.game;

import com.acgn.dto.game.GamePatchModQuery;
import com.acgn.dto.game.GamePatchModVO;
import com.acgn.dto.IdNameVO;
import com.acgn.dto.PageResult;
import com.acgn.mapper.GamePatchModMapper;
import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.stream.Collectors;

import com.acgn.service.game.GamePatchModService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class GamePatchModServiceImpl implements GamePatchModService {

    private final GamePatchModMapper gamePatchModMapper;

    @Override
    public PageResult<GamePatchModVO> pagePatchMods(GamePatchModQuery query) {
        List<GamePatchModVO> list = samplePatchMods();
        int page = query.getPage() == null ? 1 : query.getPage();
        int pageSize = query.getPageSize() == null ? 10 : query.getPageSize();
        int from = Math.max((page - 1) * pageSize, 0);
        int to = Math.min(from + pageSize, list.size());
        List<GamePatchModVO> items = from >= list.size() ? Collections.emptyList() : list.subList(from, to);
        return new PageResult<GamePatchModVO>()
                .setTotal(list.size())
                .setPage(page)
                .setPageSize(pageSize)
                .setItems(items);
    }

    @Override
    public List<GamePatchModVO> listGamePatchMods(Long gameId) {
        return samplePatchMods().stream().limit(3).collect(Collectors.toList());
    }

    private List<GamePatchModVO> samplePatchMods() {
        IdNameVO game = new IdNameVO().setId(1L).setName("光之旅人");
        return Arrays.asList(
                new GamePatchModVO()
                        .setId(1L)
                        .setTitle("v1.1 官方补丁")
                        .setDescription("修复已知问题并优化性能")
                        .setType("official_patch")
                        .setVersion("1.1")
                        .setPlatform("pc")
                        .setUpdatedAt(LocalDateTime.now().minusDays(2))
                        .setDownloadUrl("https://example.com/patch1.zip")
                        .setAssociatedGame(game),
                new GamePatchModVO()
                        .setId(2L)
                        .setTitle("高清材质MOD")
                        .setDescription("替换游戏材质，提升画质")
                        .setType("mod")
                        .setVersion("2.0")
                        .setPlatform("pc")
                        .setUpdatedAt(LocalDateTime.now().minusDays(5))
                        .setDownloadUrl("https://example.com/mod2.zip")
                        .setAssociatedGame(game)
        );
    }
}
