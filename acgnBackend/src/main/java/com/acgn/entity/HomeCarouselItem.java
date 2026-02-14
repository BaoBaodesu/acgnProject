package com.acgn.entity;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.time.LocalDateTime;
import lombok.Data;

@Data
@TableName("home_carousel_item")
public class HomeCarouselItem {
    @TableId(type = IdType.ASSIGN_ID)
    private Long id;

    private Long configId;

    private Integer imageType;

    private String customImageUrl;

    private Long contentId;

    private Integer contentType;

    private Long episodeId;

    private Long chapterId;

    private String title;

    private String subtitle;

    private String badgeText;

    private String badgeColor;

    private Integer linkType;

    private String linkTarget;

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
