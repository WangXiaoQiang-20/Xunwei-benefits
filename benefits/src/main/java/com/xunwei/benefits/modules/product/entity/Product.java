package com.xunwei.benefits.modules.product.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.util.Date;

/**
 * 产品。
 * <p>
 * 表：products
 */
@Data
@TableName("products")
public class Product {

    @TableId(type = IdType.AUTO)
    private Integer id;

    private String name;

    private String sku;

    private Integer channelId;

    private BigDecimal listPrice;

    private BigDecimal costPrice;

    private Integer settlementType;

    private String supplierSku;

    private String description;

    private Integer status;

    private Date createdAt;

    private Date updatedAt;

    private BigDecimal settlementPrice;

    private Integer hasDel;

    /** 1 点播，2 包月 */
    private Integer productType;

    private String usageInstructions;
}
