package com.acgn.modules.game.admin.vo;

import lombok.Data;

import java.util.Date;

@Data
public class PlatformBindVO {
    private String platformCode;
    private String platformName;
    private Date releaseDate;
    private String edition;
    private String storeUrl;
}
