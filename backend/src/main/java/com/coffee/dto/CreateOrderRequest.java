package com.coffee.dto;

import lombok.Data;
import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotNull;

@Data
public class CreateOrderRequest {

    @NotBlank(message = "咖啡类型不能为空")
    private String coffeeType;

    @NotNull(message = "加冰选项不能为空")
    private Boolean iced;

    @NotNull(message = "少糖选项不能为空")
    private Boolean lessSugar;

    private String remark;
}
