package com.acgn.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import lombok.Data;

@Data
@TableName("ranking_snapshot")
public class RankingSnapshot {

    @TableId(type = IdType.AUTO)
    private Long id;

    private String contentType;

    private String rankType;

    private Long contentId;

    private Integer rankPosition;

    private BigDecimal hotScore;

    private String scoreDetail;

    private Long snapshotVersion;

    private LocalDate calcDate;

    private LocalDateTime createdAt;

    @TableField(exist = false)
    private String title;

    @TableField(exist = false)
    private String coverUrl;

    @TableField(exist = false)
    private Boolean manualPinned;

    @TableField(exist = false)
    private String overrideType;
}
