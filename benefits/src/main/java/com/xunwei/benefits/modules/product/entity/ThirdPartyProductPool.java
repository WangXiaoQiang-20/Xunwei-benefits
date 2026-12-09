package com.xunwei.benefits.modules.product.entity;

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
 * 第三方产品池，管理第三方渠道专属库存。
 * <p>
 * 表：third_party_product_pool
 */
@Data
@Accessors(chain = true)
@TableName("third_party_product_pool")
public class ThirdPartyProductPool implements Serializable {

    private static final long serialVersionUID = 1L;

    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    private Long channelId;

    private String skuCode;

    private String skuName;

    private Integer totalStock;

    private Integer usedStock;

    private Integer remainingStock;

    /** 1 启用，0 禁用 */
    private Integer status;

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createTime;

    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updateTime;
}
