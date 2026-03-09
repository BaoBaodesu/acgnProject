package com.acgn.dto.member;

import javax.validation.constraints.Max;
import javax.validation.constraints.Min;
import lombok.Data;

@Data
public class MemberMyOrderQueryDTO {

    @Min(value = 1, message = "page must be >= 1")
    private Long page = 1L;

    @Min(value = 1, message = "size must be >= 1")
    @Max(value = 100, message = "size must be <= 100")
    private Long size = 10L;

    @Min(value = 0, message = "payStatus invalid")
    @Max(value = 3, message = "payStatus invalid")
    private Integer payStatus;
}

