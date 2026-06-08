package com.coffee.dto;

import lombok.Data;
import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotNull;
import javax.validation.constraints.Size;

@Data
public class CreateOrderRequest {

    @NotBlank(message = "咖啡类型不能为空")
    private String coffeeType;

    @NotNull(message = "加冰选项不能为空")
    private Boolean iced;

    @NotNull(message = "少糖选项不能为空")
    private Boolean lessSugar;

    @Size(max = 200, message = "备注长度不能超过200个字符")
    private String remark;
}
