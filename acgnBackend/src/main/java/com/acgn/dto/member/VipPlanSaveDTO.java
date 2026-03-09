package com.acgn.dto.member;

import javax.validation.constraints.Max;
import javax.validation.constraints.Min;
import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotNull;
import javax.validation.constraints.Size;
import lombok.Data;

@Data
public class VipPlanSaveDTO {

    @NotBlank(message = "套餐编码不能为空")
    @Size(max = 32, message = "套餐编码长度不能超过32")
    private String code;

    @NotBlank(message = "套餐名称不能为空")
    @Size(max = 64, message = "套餐名称长度不能超过64")
    private String name;

    @NotNull(message = "有效天数不能为空")
    @Min(value = 1, message = "有效天数必须大于0")
    private Integer durationDays;

    @NotNull(message = "价格不能为空")
    @Min(value = 1, message = "价格必须大于0")
    private Integer priceCent;

    @NotNull(message = "赠送点数不能为空")
    @Min(value = 0, message = "赠送点数不能小于0")
    private Integer bonusPoints;

    @NotNull(message = "状态不能为空")
    @Min(value = 0, message = "状态只能是0或1")
    @Max(value = 1, message = "状态只能是0或1")
    private Integer status;
}

