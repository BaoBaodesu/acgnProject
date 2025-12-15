package com.acgn.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("favorite_item")
public class FavoriteItem {

    @TableId(type = IdType.ASSIGN_ID)
    private Long id;

    @TableField("favorite_id")
    private Long favoriteId;

    @TableField("target_type")
    private Integer targetType;

    @TableField("target_id")
    private Long targetId;

    @TableField("created_at")
    private LocalDateTime createdAt;

    @TableField("is_removed")
    private Integer isRemoved;
}
