package com.acgn.dto.ranking;

import java.time.LocalDateTime;
import java.util.List;

public class RankingResponseDTO {
    private String type;
    private String period;
    private String metric;
    private LocalDateTime generatedAt;
    private List<RankingItemDTO> items;

    // Getter & Setter（省略）
    public String getType() { return type; }
    public void setType(String type) { this.type = type; }

    public String getPeriod() { return period; }
    public void setPeriod(String period) { this.period = period; }

    public String getMetric() { return metric; }
    public void setMetric(String metric) { this.metric = metric; }

    public LocalDateTime getGeneratedAt() { return generatedAt; }
    public void setGeneratedAt(LocalDateTime generatedAt) { this.generatedAt = generatedAt; }

    public List<RankingItemDTO> getItems() { return items; }
    public void setItems(List<RankingItemDTO> items) { this.items = items; }
}