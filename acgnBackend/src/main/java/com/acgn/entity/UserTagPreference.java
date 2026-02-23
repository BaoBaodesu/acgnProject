package com.acgn.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import lombok.Data;

@Data
@TableName("user_tag_preference")
public class UserTagPreference {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long userId;

    private String contentType;

    private Long tagId;

    private String tagName;

    private BigDecimal score;

    private LocalDateTime updatedAt;
}
