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

    private Double finalScore;

    private BigDecimal hotScore;

    private String reasonText;

    private String badgeText;

    private List<String> tags;

    private Boolean manualPinned;

    private Boolean boosted;
}
