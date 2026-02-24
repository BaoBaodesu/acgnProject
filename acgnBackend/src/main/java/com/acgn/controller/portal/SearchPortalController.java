package com.acgn.controller.portal;

import com.acgn.common.Result;
import com.acgn.service.search.SearchResultVO;
import com.acgn.service.search.SearchService;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/search")
@RequiredArgsConstructor
public class SearchPortalController {

    private final SearchService searchService;

    @GetMapping
    public Result<List<SearchResultVO>> search(@RequestParam String keyword,
                                               @RequestParam(required = false) String contentType,
                                               @RequestParam(defaultValue = "1") int page,
                                               @RequestParam(defaultValue = "20") int size) {
        return Result.success(searchService.search(keyword, contentType, page, Math.min(size, 50)));
    }

    @GetMapping("/suggest")
    public Result<List<String>> suggest(@RequestParam String keyword) {
        return Result.success(searchService.suggest(keyword));
    }
}
