package com.acgn.service.impl.search;

import com.acgn.common.ContentType;
import com.acgn.dto.PageResult;
import com.acgn.dto.search.ContentCardVO;
import com.acgn.dto.search.SearchRequest;
import com.acgn.dto.search.SearchResultVO;
import com.acgn.dto.search.UserCardVO;
import com.acgn.mapper.SearchMapper;
import com.acgn.service.search.SearchService;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

@Service
@RequiredArgsConstructor
public class SearchServiceImpl implements SearchService {

    private static final Map<Integer, Integer> TYPE_TO_CONTENT = new HashMap<>();

    static {
        TYPE_TO_CONTENT.put(1, ContentType.ANIME.getCode());
        TYPE_TO_CONTENT.put(2, ContentType.COMIC.getCode());
        TYPE_TO_CONTENT.put(3, ContentType.NOVEL.getCode());
        TYPE_TO_CONTENT.put(4, ContentType.GAME.getCode());
        TYPE_TO_CONTENT.put(5, ContentType.MUSIC.getCode());
    }

    private final SearchMapper searchMapper;

    @Override
    public SearchResultVO searchAll(SearchRequest req) {
        SearchRequest normalized = normalize(req);
        if (!StringUtils.hasText(normalized.getQ())) {
            SearchResultVO empty = new SearchResultVO();
            empty.setQ("");
            empty.setAnimeList(Collections.emptyList());
            empty.setComicList(Collections.emptyList());
            empty.setNovelList(Collections.emptyList());
            empty.setGameList(Collections.emptyList());
            empty.setMusicList(Collections.emptyList());
            empty.setUserList(Collections.emptyList());
            return empty;
        }

        String keyword = normalized.getQ();
        String sort = defaultSort(normalized.getSort());
        String timeRange = defaultTimeRange(normalized.getTimeRange());

        SearchResultVO vo = new SearchResultVO();
        vo.setQ(keyword);
        vo.setTopResult(firstOrNull(searchMapper.searchContent(keyword, null, sort, timeRange, 0, 1)));
        vo.setAnimeList(fetchContentSlice(keyword, ContentType.ANIME.getCode(), sort, timeRange));
        vo.setComicList(fetchContentSlice(keyword, ContentType.COMIC.getCode(), sort, timeRange));
        vo.setNovelList(fetchContentSlice(keyword, ContentType.NOVEL.getCode(), sort, timeRange));
        vo.setGameList(fetchContentSlice(keyword, ContentType.GAME.getCode(), sort, timeRange));
        vo.setMusicList(fetchContentSlice(keyword, ContentType.MUSIC.getCode(), sort, timeRange));
        vo.setUserList(fetchUserSlice(keyword));
        return vo;
    }

    @Override
    public PageResult<ContentCardVO> searchContent(SearchRequest req) {
        SearchRequest normalized = normalize(req);
        int page = normalized.getPage() == null ? 1 : normalized.getPage();
        int size = normalized.getSize() == null ? 20 : normalized.getSize();
        if (!StringUtils.hasText(normalized.getQ())) {
            return PageResult.empty(page, size);
        }

        Integer contentType = mapContentType(normalized.getType());
        String sort = defaultSort(normalized.getSort());
        String timeRange = defaultTimeRange(normalized.getTimeRange());
        int offset = (page - 1) * size;

        List<ContentCardVO> items = searchMapper.searchContent(normalized.getQ(), contentType, sort, timeRange, offset, size);
        Long total = searchMapper.countContent(normalized.getQ(), contentType, timeRange);
        if (items == null) {
            items = Collections.emptyList();
        }
        if (total == null) {
            total = 0L;
        }
        return new PageResult<ContentCardVO>()
                .setTotal(total)
                .setPage(page)
                .setPageSize(size)
                .setItems(items);
    }

    @Override
    public PageResult<UserCardVO> searchUser(SearchRequest req) {
        SearchRequest normalized = normalize(req);
        int page = normalized.getPage() == null ? 1 : normalized.getPage();
        int size = normalized.getSize() == null ? 20 : normalized.getSize();
        if (!StringUtils.hasText(normalized.getQ())) {
            return PageResult.empty(page, size);
        }
        int offset = (page - 1) * size;
        List<UserCardVO> items = searchMapper.searchUsers(normalized.getQ(), offset, size);
        Long total = searchMapper.countUsers(normalized.getQ());
        if (items == null) {
            items = Collections.emptyList();
        }
        if (total == null) {
            total = 0L;
        }
        return new PageResult<UserCardVO>()
                .setTotal(total)
                .setPage(page)
                .setPageSize(size)
                .setItems(items);
    }

    @Override
    public List<String> suggestKeyword(String q) {
        if (!StringUtils.hasText(q)) {
            return Collections.emptyList();
        }
        List<String> suggestions = searchMapper.suggestKeywords(q.trim(), 10);
        return suggestions == null ? new ArrayList<>() : suggestions;
    }

    private List<ContentCardVO> fetchContentSlice(String keyword, Integer contentType, String sort, String timeRange) {
        List<ContentCardVO> list = searchMapper.searchContent(keyword, contentType, sort, timeRange, 0, 6);
        return list == null ? Collections.emptyList() : list;
    }

    private List<UserCardVO> fetchUserSlice(String keyword) {
        List<UserCardVO> list = searchMapper.searchUsers(keyword, 0, 6);
        return list == null ? Collections.emptyList() : list;
    }

    private SearchRequest normalize(SearchRequest req) {
        SearchRequest normalized = req == null ? new SearchRequest() : req;
        if (StringUtils.hasText(normalized.getQ())) {
            normalized.setQ(normalized.getQ().trim());
        }
        if (normalized.getPage() == null || normalized.getPage() < 1) {
            normalized.setPage(1);
        }
        if (normalized.getSize() == null || normalized.getSize() < 1) {
            normalized.setSize(20);
        } else if (normalized.getSize() > 100) {
            normalized.setSize(100);
        }
        return normalized;
    }

    private Integer mapContentType(Integer type) {
        if (type == null || type == 0) {
            return null;
        }
        return TYPE_TO_CONTENT.get(type);
    }

    private String defaultSort(String sort) {
        if (!StringUtils.hasText(sort)) {
            return "relevance";
        }
        return sort;
    }

    private String defaultTimeRange(String timeRange) {
        if (!StringUtils.hasText(timeRange)) {
            return "all";
        }
        return timeRange;
    }

    private ContentCardVO firstOrNull(List<ContentCardVO> list) {
        if (list == null || list.isEmpty()) {
            return null;
        }
        return list.get(0);
    }
}
