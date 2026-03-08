package com.acgn.service.recommend;

import java.math.BigDecimal;
import java.util.List;
import lombok.Data;

@Data
public class RecommendItemVO {

    private Long contentId;

    private String contentType;

    private String title;

    private String coverUrl;

    /** 游戏简介（仅 game 类型时有值） */
    private String descrBrief;

    private Double finalScore;

    private BigDecimal hotScore;

    /**
     * 新内容新鲜度分，用于在热度快照之外给近期新增内容一个可控曝光入口。
     */
    private Double freshnessScore;

    private String reasonText;

    private String badgeText;

    private List<String> tags;

    private Boolean manualPinned;

    private Boolean boosted;

    /**
     * 槽位类型：main / explore
     */
    private String slotType;

    /**
     * 推荐策略标识：如 hot、personalized、explore_random 等
     */
    private String strategyId;

    private String sourceType;
}
