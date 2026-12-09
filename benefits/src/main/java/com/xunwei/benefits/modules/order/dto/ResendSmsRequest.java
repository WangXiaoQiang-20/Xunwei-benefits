package com.xunwei.benefits.modules.order.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class ResendSmsRequest {
    @NotBlank(message = "outTradeSn 不能为空")
    private String outTradeSn;
}