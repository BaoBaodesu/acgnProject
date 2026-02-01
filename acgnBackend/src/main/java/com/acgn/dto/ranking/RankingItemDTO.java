package com.acgn.dto.ranking;

import java.util.HashMap;
import java.util.Map;

public class RankingItemDTO {
    private Integer rank;
    private Long contentId;
    private String contentType;
    private String title;
    private String coverUrl;
    private String subTitle;
    private Map<String, Long> stat = new HashMap<>();
    private Double score;
    private Integer deltaRank = 0;

    // Getter & Setter（省略，请自行补全）
    public Integer getRank() { return rank; }
    public void setRank(Integer rank) { this.rank = rank; }

    public Long getContentId() { return contentId; }
    public void setContentId(Long contentId) { this.contentId = contentId; }

    public String getContentType() { return contentType; }
    public void setContentType(String contentType) { this.contentType = contentType; }

    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }

    public String getCoverUrl() { return coverUrl; }
    public void setCoverUrl(String coverUrl) { this.coverUrl = coverUrl; }

    public String getSubTitle() { return subTitle; }
    public void setSubTitle(String subTitle) { this.subTitle = subTitle; }

    public Map<String, Long> getStat() { return stat; }
    public void setStat(Map<String, Long> stat) { this.stat = stat; }

    public Double getScore() { return score; }
    public void setScore(Double score) { this.score = score; }

    public Integer getDeltaRank() { return deltaRank; }
    public void setDeltaRank(Integer deltaRank) { this.deltaRank = deltaRank; }
}