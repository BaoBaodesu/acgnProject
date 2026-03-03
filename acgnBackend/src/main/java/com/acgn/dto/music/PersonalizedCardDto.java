package com.acgn.dto.music;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 专属精选推荐单张卡片，用于 GET /music/recommend/personalized。
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class PersonalizedCardDto {

    /** 卡片唯一标识，如 daily_mix, fav_artist_collection */
    private String id;

    /** 类型：daily, artist_collection, similar_mix, new_releases */
    private String type;

    private String title;
    private String subtitle;
    private String description;

    /** 主封面 URL（单图） */
    private String coverUrl;

    /** 落地类型：playlist / album / artist / mix */
    private String targetType;

    /** 单个落地 ID（艺人/专辑/歌单） */
    private Long targetId;

    /** 多个落地 ID（如新碟 Top-4） */
    private List<Long> targetIds;

    /** mix 类型时的曲目 ID 列表（content_id 字符串，避免前端大整数精度丢失） */
    private List<String> trackIds;

    /** 右上角标签，如「每日更新」「为你推荐」 */
    private String badge;

    private LocalDateTime updatedAt;
}
