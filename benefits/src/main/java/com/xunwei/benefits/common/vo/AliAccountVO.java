package com.xunwei.benefits.common.vo;

import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.Data;

/**
 * @Author: wxq
 * @Date: 2026/12/4 16:04
 * @Description: 阿里账号查询返回，字段名与阿里侧报文保持一致
 */
@Data
public class AliAccountVO {
    // 充值账号
    private String rechargeAccount;
    // 充值账号名称
    private String rechargeAccountName;
    // 大麦新用户标记，淘票票无此字段
    @JsonInclude(JsonInclude.Include.NON_NULL)
    private Boolean isNewUser;
}
