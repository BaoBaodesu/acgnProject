package com.acgn.vo.common;

import java.util.Collections;
import java.util.List;
import lombok.Data;

@Data
public class PageResponse<T> {

    private List<T> records;
    private long total;
    private long page;
    private long size;

    public static <T> PageResponse<T> of(List<T> records, long total, long page, long size) {
        PageResponse<T> resp = new PageResponse<>();
        resp.setRecords(records == null ? Collections.emptyList() : records);
        resp.setTotal(total);
        resp.setPage(page);
        resp.setSize(size);
        return resp;
    }
}
