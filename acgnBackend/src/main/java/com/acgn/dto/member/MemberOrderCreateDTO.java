package com.acgn.dto.member;

import javax.validation.constraints.Min;
import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotNull;
import javax.validation.constraints.Size;
import lombok.Data;

@Data
public class MemberOrderCreateDTO {

    @NotNull(message = "套餐ID不能为空")
    @Min(value = 1, message = "套餐ID不合法")
    private Long planId;

    @NotBlank(message = "支付渠道不能为空")
    @Size(max = 16, message = "支付渠道不合法")
    private String channel;
}

