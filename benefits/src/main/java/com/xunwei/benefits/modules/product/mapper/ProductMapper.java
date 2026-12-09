package com.xunwei.benefits.modules.product.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.xunwei.benefits.modules.product.entity.Product;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

@Mapper
public interface ProductMapper extends BaseMapper<Product> {

    /**
     * 按 SKU 查产品（只取未删除的）。
     */
    Product selectBySku(@Param("sku") String sku);
}
