package com.acgn.dto.search;

import lombok.Data;

@Data
public class SearchRequest {

    private String q;

    /**
     * 0=全部 1=番剧 2=漫画 3=小说 4=游戏 5=音乐 6=用户
     */
    private Integer type;

    private Integer page = 1;

    private Integer size = 20;

    private String sort;

    private String timeRange;
}
