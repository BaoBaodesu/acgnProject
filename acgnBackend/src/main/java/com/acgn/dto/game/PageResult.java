package com.acgn.dto.game;

import java.util.Collections;
import java.util.List;
import lombok.Data;
import lombok.experimental.Accessors;

@Data
@Accessors(chain = true)
public class PageResult<T> {

    private long total;

    private int page;

    private int pageSize;

    private List<T> items;

    public static <T> PageResult<T> empty(int page, int pageSize) {
        return new PageResult<T>()
                .setTotal(0)
                .setPage(page)
                .setPageSize(pageSize)
                .setItems(Collections.emptyList());
    }
}
