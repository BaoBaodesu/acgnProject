package com.acgn.entity.game;

import com.baomidou.mybatisplus.annotation.IdType;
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

    private String logoUrl;

    private String description;

    private Integer sortOrder;

    private Boolean enabled;
}
