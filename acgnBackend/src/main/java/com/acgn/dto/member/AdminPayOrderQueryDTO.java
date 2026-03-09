package com.acgn.dto.member;

import javax.validation.constraints.Max;
import javax.validation.constraints.Min;
import lombok.Data;

@Data
public class AdminPayOrderQueryDTO {

    @Min(value = 1, message = "page must be >= 1")
    private Long page = 1L;

    @Min(value = 1, message = "size must be >= 1")
    @Max(value = 200, message = "size must be <= 200")
    private Long size = 20L;

    private String orderNo;

    @Min(value = 1, message = "uid must be >= 1")
    private Long uid;

    @Min(value = 0, message = "payStatus invalid")
    @Max(value = 3, message = "payStatus invalid")
    private Integer payStatus;

    private String payChannel;

    private String bizType;
}

