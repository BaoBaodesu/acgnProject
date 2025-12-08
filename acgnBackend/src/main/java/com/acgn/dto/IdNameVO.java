package com.acgn.dto;

import lombok.Data;
import lombok.experimental.Accessors;

@Data
@Accessors(chain = true)
public class IdNameVO {

    private Long id;

    private String name;
}
