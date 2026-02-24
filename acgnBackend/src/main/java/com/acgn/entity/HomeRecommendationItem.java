package com.acgn.entity;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import lombok.Data;

@Data
@TableName("home_recommendation_item")
public class HomeRecommendationItem {
    @TableId(type = IdType.ASSIGN_ID)
    private Long id;

    private String sectionKey;

    private Long configId;

    private Long contentId;

    private Integer contentType;

    private String customTitle;

    private String customCoverUrl;

    private String reasonText;

    private String tags;

    private String badgeText;

    private Integer isPinned;

    @TableField(exist = false)
    private BigDecimal boostFactor;

    private Integer sortOrder;

    private Integer enabled;

    private LocalDateTime startTime;

    private LocalDateTime endTime;

    private Integer clickCount;

    private Integer exposureCount;

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createdAt;

    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updatedAt;
}
