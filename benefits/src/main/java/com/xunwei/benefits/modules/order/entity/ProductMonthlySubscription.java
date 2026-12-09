package com.xunwei.benefits.modules.order.entity;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.experimental.Accessors;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 包月产品订阅记录。
 * <p>
 * 表：product_monthly_subscription
 */
@Data
@Accessors(chain = true)
@TableName("product_monthly_subscription")
public class ProductMonthlySubscription implements Serializable {

    private static final long serialVersionUID = 1L;

    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    private String mobile;

    /** 产品编码，如吉林包月 TPP0009 */
    private String goodsId;

    private LocalDateTime firstOrderTime;

    private LocalDateTime lastOrderTime;

    /** 连续下单月数 */
    private Integer continuousMonths;

    /** 1 新用户，2 续费老用户 */
    private Integer userType;

    /** 1 有效，0 无效 */
    private Integer status;

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createTime;

    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updateTime;
}
