package com.acgn.dto.ranking;

public class RankingQuery {
    private String type = "all"; // all | anime | comic | novel | music
    private String period = "7d"; // 24h | 7d | 30d | 180d
    private String metric = "score"; // score | view | like | collect | comment | share
    private Integer limit = 100;

    // Getter & Setter
    public String getType() { return type; }
    public void setType(String type) { this.type = type; }

    public String getPeriod() { return period; }
    public void setPeriod(String period) { this.period = period; }

    public String getMetric() { return metric; }
    public void setMetric(String metric) { this.metric = metric; }

    public Integer getLimit() { return limit; }
    public void setLimit(Integer limit) { this.limit = limit; }
}