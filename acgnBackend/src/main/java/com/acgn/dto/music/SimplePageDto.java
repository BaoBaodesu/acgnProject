package com.acgn.dto.music;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SimplePageDto<T> {
    private long total;
    private long page;
    private long size;
    private List<T> records;
}
