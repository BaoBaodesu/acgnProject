package com.acgn.service.search;

import com.acgn.dto.PageResult;
import com.acgn.dto.search.ContentCardVO;
import com.acgn.dto.search.SearchRequest;
import com.acgn.dto.search.UserCardVO;
import java.util.Collections;
import java.util.List;

public interface SearchService {

    com.acgn.dto.search.SearchResultVO searchAll(SearchRequest req);

    PageResult<ContentCardVO> searchContent(SearchRequest req);

    PageResult<UserCardVO> searchUser(SearchRequest req);

    List<String> suggestKeyword(String q);

    default List<SearchResultVO> search(String keyword, String contentType, int page, int size) {
        return Collections.emptyList();
    }

    default List<String> suggest(String keyword) {
        return Collections.emptyList();
    }
}
