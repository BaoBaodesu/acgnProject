package com.acgn.entity.game;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.experimental.Accessors;

@Data
@Accessors(chain = true)
@TableName("game_tag")
public class GameTag {

    @TableId(type = IdType.AUTO)
    private Long id;

    private String name;

    private String slug;

    private String type;

    private String description;

    private Integer sortOrder;

    private Boolean enabled;
}
