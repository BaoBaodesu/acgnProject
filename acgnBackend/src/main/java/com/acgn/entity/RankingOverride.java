package com.acgn.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.time.LocalDateTime;
import lombok.Data;

@Data
@TableName("ranking_override")
public class RankingOverride {

    @TableId(type = IdType.AUTO)
    private Long id;

    private String contentType;

    private String rankType;

    private Long contentId;

    private String overrideType;

    private Integer targetPosition;

    private String reason;

    private Long operatorId;

    private LocalDateTime effectiveStart;

    private LocalDateTime effectiveEnd;

    private LocalDateTime createdAt;

    private LocalDateTime updatedAt;
}
