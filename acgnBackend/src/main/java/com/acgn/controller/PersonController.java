package com.acgn.controller;

import com.acgn.common.CustomResponse;
import com.acgn.dto.PageResult;
import com.acgn.dto.music.ArtistDto;
import com.acgn.mapper.PersonMapper;
import java.util.Collections;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/person")
@RequiredArgsConstructor
public class PersonController {

    private final PersonMapper personMapper;

    @GetMapping("/search")
    public CustomResponse<PageResult<ArtistDto>> search(
            @RequestParam(value = "keyword", required = false) String keyword,
            @RequestParam(value = "pageNo", defaultValue = "1") int pageNo,
            @RequestParam(value = "pageSize", defaultValue = "20") int pageSize) {
        int limit = Math.max(1, pageSize);
        List<ArtistDto> items = personMapper.search(keyword, limit);
        long total = items == null ? 0 : items.size();
        return CustomResponse.success(new PageResult<ArtistDto>()
                .setPage(pageNo)
                .setPageSize(pageSize)
                .setTotal(total)
                .setItems(items == null ? Collections.emptyList() : items));
    }
}
