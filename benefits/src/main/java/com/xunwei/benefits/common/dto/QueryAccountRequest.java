package com.xunwei.benefits.common.dto;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

/**
 * 账户查询请求（淘票票 / 大麦共用）。
 * <p>
 * 合并原因：两个接口入参完全一致，只有走哪个下游不同，
 * 用 accountType 区分，避免维护两份一模一样的 DTO 和两段重复代码。
 */
@Data
public class QueryAccountRequest {

    /** 手机号，支持明文或 AES 加密 */
    @NotNull(message = "手机号不能为空")
    private String mobile;

    /** 账号类型：1=淘票票，2=大麦，不传默认 tpp */
    @NotNull(message = "账号类型不能为空")
    private Integer accountType;
}
