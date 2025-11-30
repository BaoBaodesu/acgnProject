package com.acgn.dto.music;

import lombok.Data;

import java.util.List;

@Data
public class IdListRequest {
    private List<Long> ids;
}
