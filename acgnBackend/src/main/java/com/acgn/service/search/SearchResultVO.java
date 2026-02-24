package com.acgn.service.search;

import java.math.BigDecimal;
import java.util.List;
import lombok.Data;

@Data
public class SearchResultVO {

    private Long contentId;
    private String contentType;
    private String title;
    private String coverUrl;
    private String subTitle;
    private String summary;
    private String statusLabel;
    private List<String> tags;
    private BigDecimal hotScore;
    private List<String> matchedFields;
    private String suggestKeyword;
    private Boolean fuzzyMatched;
    private transient Double finalScore;
    private transient Double relevanceScore;
}
