package com.acgn.dto;

import lombok.Data;

import java.util.ArrayList;
import java.util.List;

/**
 * 新番季度配置
 */
@Data
public class NewAnimeSeason {

    /** 季度唯一标识 */
    private String id;

    /** 季度标题 */
    private String title;

    /** 季度描述 */
    private String description;

    /** 季节标签：winter/spring/summer/autumn */
    private String seasonKey;

    /** 本季度条目 */
    private List<NewAnimeItem> list = new ArrayList<>();
}
