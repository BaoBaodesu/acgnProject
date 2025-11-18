package com.acgn.dto;

import lombok.Data;

import java.util.ArrayList;
import java.util.List;

/**
 * 新番配置根对象
 */
@Data
public class NewAnimeConfig {

    /** 页面展示标题 */
    private String title;

    /** 当前激活的季度 ID */
    private String activeSeasonId;

    /** 季度列表 */
    private List<NewAnimeSeason> seasons = new ArrayList<>();

    /** 兜底列表（可选） */
    private List<NewAnimeItem> fallbackList = new ArrayList<>();
}
