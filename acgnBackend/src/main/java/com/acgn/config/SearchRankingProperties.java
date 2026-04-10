package com.acgn.config;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

/**
 * 搜索排序相关的权重配置。
 *
 * 默认值保持与历史常量一致，支持在 application.yml 中按环境/场景进行调优：
 *
 * search:
 *   ranking:
 *     mixRelevance: 0.65
 *     mixHot: 0.25
 *     mixFresh: 0.10
 *     bm25:
 *       k1: 1.5
 *       b: 0.75
 */
@Getter
@Setter
@Component
@ConfigurationProperties(prefix = "search.ranking")
public class SearchRankingProperties {

    /**
     * BM25 相关参数。
     */
    private Bm25 bm25 = new Bm25();

    /**
     * 标题/描述/标签等字段的基础权重。
     */
    private Weights weights = new Weights();

    /**
     * 相关性/热度/新鲜度混合排序权重。
     * 可以通过不同场景覆盖（如 portal/admin）来区分端侧策略。
     */
    private Mix mix = new Mix();

    /**
     * 搜索卡片（searchContent/searchAll）统一评分模型权重。
     */
    private CardScore cardScore = new CardScore();

    /**
     * 召回与模糊搜索相关参数。
     */
    private Recall recall = new Recall();

    @Getter
    @Setter
    public static class Bm25 {
        /**
         * BM25 K1 参数。
         */
        private double k1 = 1.5;

        /**
         * BM25 B 参数。
         */
        private double b = 0.75;
    }

    @Getter
    @Setter
    public static class Weights {
        private double mainTitle = 4.0;
        private double titleCn = 3.5;
        private double desc = 1.0;
        private double tag = 3.0;
        private double creator = 2.5;
        private double category = 1.5;

        private double bonusExact = 10.0;
        private double bonusPrefix = 5.0;
        private double bonusContains = 2.0;
        private double bonusTagHit = 3.0;
    }

    @Getter
    @Setter
    public static class Mix {
        /**
         * 默认场景下 finalScore 的相关性权重。
         */
        private double relevance = 0.65;

        /**
         * 默认场景下 finalScore 的热度权重。
         */
        private double hot = 0.25;

        /**
         * 默认场景下 finalScore 的新鲜度权重。
         */
        private double fresh = 0.10;
    }

    @Getter
    @Setter
    public static class Recall {
        /**
         * 单类型最大召回数量。
         */
        private int recallLimit = 50;

        /**
         * 触发拼音/编辑距离模糊召回的最小候选数量。
         */
        private int fuzzyTriggerThreshold = 3;

        /**
         * 编辑距离允许的最大距离。
         */
        private int maxEditDistance = 2;

        /**
         * 拼音/编辑距离候选 SQL 的最大拉取数量，避免在大表上全表扫描。
         */
        private int fuzzyMaxCandidates = 1000;

        /**
         * 参与编辑距离计算的最长关键字长度，再长则直接跳过以避免 O(n^2) 开销。
         */
        private int maxEditKeywordLength = 20;
    }

    @Getter
    @Setter
    public static class CardScore {
        /**
         * 相关性中标题字段权重（最高）。
         */
        private double title = 4.0;

        /**
         * 相关性中作者/创作者字段权重（次高）。
         */
        private double creator = 2.5;

        /**
         * 相关性中标签字段权重（次高）。
         */
        private double tag = 2.0;

        /**
         * 最终分中热度项权重。
         */
        private double hot = 0.25;

        /**
         * 最终分中新鲜度项权重。
         */
        private double fresh = 0.10;
    }
}
