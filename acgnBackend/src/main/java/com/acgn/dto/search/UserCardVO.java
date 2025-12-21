package com.acgn.dto.search;

import lombok.Data;
import lombok.experimental.Accessors;

@Data
@Accessors(chain = true)
public class UserCardVO {

    private Integer uid;

    private String nickname;

    private String avatar;

    private String username;

    private String intro;
}
