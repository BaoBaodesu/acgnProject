package com.acgn.modules.game.admin.vo;

import java.util.Date;
import lombok.Data;

@Data
public class PlatformBindVO {

    private String platformCode;

    private String platformName;

    private Date releaseDate;

    private String edition;

    private String storeUrl;
}
