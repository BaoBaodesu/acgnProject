package com.acgn.dto.game;

import lombok.Data;
import lombok.experimental.Accessors;

@Data
@Accessors(chain = true)
public class ExternalLinkVO {

    private String label;

    private String url;

    private String type;
}
