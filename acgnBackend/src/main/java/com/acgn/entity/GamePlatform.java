package com.acgn.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.experimental.Accessors;

@Data
@Accessors(chain = true)
@TableName("game_platform")
public class GamePlatform {

    @TableId(type = IdType.AUTO)
    private Long id;

    private String code;

    private String name;

    @TableField(exist = false)
    private String logoUrl;

    @TableField(exist = false)
    private String description;

    @TableField(exist = false)
    private Integer sortOrder;

    @TableField(exist = false)
    private Boolean enabled;
}
