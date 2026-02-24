package com.acgn.controller;

import com.acgn.common.CustomResponse;
import com.acgn.dto.PageResult;
import com.acgn.dto.search.ContentCardVO;
import com.acgn.dto.search.SearchRequest;
import com.acgn.dto.search.SearchResultVO;
import com.acgn.dto.search.UserCardVO;
import com.acgn.service.search.SearchService;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping({"/search", "/search/legacy"})
@RequiredArgsConstructor
public class SearchController {

    private final SearchService searchService;

    @GetMapping("/all")
    public CustomResponse<SearchResultVO> searchAll(SearchRequest req) {
        return CustomResponse.success(searchService.searchAll(req));
    }

    @GetMapping("/content")
    public CustomResponse<PageResult<ContentCardVO>> searchContent(SearchRequest req) {
        return CustomResponse.success(searchService.searchContent(req));
    }

    @GetMapping("/user")
    public CustomResponse<PageResult<UserCardVO>> searchUser(SearchRequest req) {
        return CustomResponse.success(searchService.searchUser(req));
    }

    @GetMapping("/suggest")
    public CustomResponse<List<String>> suggest(@RequestParam("q") String q) {
        return CustomResponse.success(searchService.suggestKeyword(q));
    }
}
