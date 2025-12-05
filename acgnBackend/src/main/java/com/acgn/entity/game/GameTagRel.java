package com.acgn.entity.game;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.experimental.Accessors;

@Data
@Accessors(chain = true)
@TableName("game_tag_rel")
public class GameTagRel {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long gameId;

    private Long tagId;
}
