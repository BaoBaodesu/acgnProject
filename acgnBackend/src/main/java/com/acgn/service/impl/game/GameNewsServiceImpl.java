package com.acgn.service.impl.game;

import com.acgn.dto.game.GameNewsDetailVO;
import com.acgn.dto.game.GameNewsItemVO;
import com.acgn.dto.game.GameNewsQuery;
import com.acgn.dto.game.GameNewsSearchQuery;
import com.acgn.dto.IdNameVO;
import com.acgn.dto.PageResult;
import com.acgn.mapper.GameNewsContentMapper;
import com.acgn.mapper.GameNewsMapper;
import java.time.LocalDate;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.stream.Collectors;

import com.acgn.service.game.GameNewsService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class GameNewsServiceImpl implements GameNewsService {

    private final GameNewsMapper gameNewsMapper;
    private final GameNewsContentMapper gameNewsContentMapper;

    @Override
    public PageResult<GameNewsItemVO> pageNews(GameNewsQuery query) {
        List<GameNewsItemVO> list = sampleNews();
        int page = query.getPage() == null ? 1 : query.getPage();
        int pageSize = query.getPageSize() == null ? 10 : query.getPageSize();
        int from = Math.max((page - 1) * pageSize, 0);
        int to = Math.min(from + pageSize, list.size());
        List<GameNewsItemVO> items = from >= list.size() ? Collections.emptyList() : list.subList(from, to);
        return new PageResult<GameNewsItemVO>()
                .setTotal(list.size())
                .setPage(page)
                .setPageSize(pageSize)
                .setItems(items);
    }

    @Override
    public List<GameNewsItemVO> listTopNews(String category) {
        return sampleNews().stream().limit(3).collect(Collectors.toList());
    }

    @Override
    public List<GameNewsItemVO> listHotNews(GameNewsQuery query) {
        return sampleNews().stream().limit(5).collect(Collectors.toList());
    }

    @Override
    public GameNewsDetailVO getNewsDetail(Long id) {
        GameNewsItemVO item = sampleNews().stream()
                .filter(n -> n.getId().equals(id))
                .findFirst()
                .orElse(sampleNews().get(0));
        return new GameNewsDetailVO()
                .setId(item.getId())
                .setTitle(item.getTitle())
                .setSummary(item.getSummary())
                .setCoverUrl(item.getCoverUrl())
                .setCategory(item.getCategory())
                .setSource(item.getSource())
                .setPublishDate(item.getPublishDate())
                .setViewCount(item.getViewCount())
                .setAssociatedGames(item.getAssociatedGames())
                .setContentHtml("<p>这是一段示例新闻内容，展示富文本效果。</p>")
                .setSourceUrl("https://example.com/news/" + id);
    }

    @Override
    public PageResult<GameNewsItemVO> searchNews(GameNewsSearchQuery query) {
        List<GameNewsItemVO> filtered = sampleNews().stream()
                .filter(item -> query.getKeyword() == null
                        || item.getTitle().toLowerCase().contains(query.getKeyword().toLowerCase()))
                .collect(Collectors.toList());
        int page = query.getPage() == null ? 1 : query.getPage();
        int pageSize = query.getPageSize() == null ? 10 : query.getPageSize();
        int from = Math.max((page - 1) * pageSize, 0);
        int to = Math.min(from + pageSize, filtered.size());
        List<GameNewsItemVO> items = from >= filtered.size() ? Collections.emptyList() : filtered.subList(from, to);
        return new PageResult<GameNewsItemVO>()
                .setTotal(filtered.size())
                .setPage(page)
                .setPageSize(pageSize)
                .setItems(items);
    }

    @Override
    public List<GameNewsItemVO> listGameNews(Long gameId) {
        return sampleNews().stream().limit(2).collect(Collectors.toList());
    }

    private List<GameNewsItemVO> sampleNews() {
        List<IdNameVO> games = Arrays.asList(new IdNameVO().setId(1L).setName("光之旅人"));
        return Arrays.asList(
                new GameNewsItemVO()
                        .setId(1L)
                        .setTitle("热门游戏上线")
                        .setSummary("备受期待的游戏正式发售")
                        .setCoverUrl("https://example.com/news/news1.jpg")
                        .setCategory("update")
                        .setSource("官方")
                        .setPublishDate(LocalDate.now().minusDays(1))
                        .setViewCount(1234L)
                        .setAssociatedGames(games),
                new GameNewsItemVO()
                        .setId(2L)
                        .setTitle("版本更新发布")
                        .setSummary("新增多人合作模式")
                        .setCoverUrl("https://example.com/news/news2.jpg")
                        .setCategory("patch")
                        .setSource("社区")
                        .setPublishDate(LocalDate.now().minusDays(3))
                        .setViewCount(800L)
                        .setAssociatedGames(games)
        );
    }
}
