package com.acgn.service.search;

import com.acgn.dto.PageResult;
import com.acgn.dto.search.ContentCardVO;
import com.acgn.dto.search.SearchRequest;
import com.acgn.dto.search.SearchResultVO;
import com.acgn.dto.search.UserCardVO;
import java.util.List;

public interface SearchService {

    SearchResultVO searchAll(SearchRequest req);

    PageResult<ContentCardVO> searchContent(SearchRequest req);

    PageResult<UserCardVO> searchUser(SearchRequest req);

    List<String> suggestKeyword(String q);
}
