package com.xunwei.benefits.modules.product.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.xunwei.benefits.modules.product.entity.ThirdPartyProductPool;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

@Mapper
public interface ThirdPartyProductPoolMapper extends BaseMapper<ThirdPartyProductPool> {

    /**
     * 按渠道 + SKU 查启用的产品池。
     */
    ThirdPartyProductPool selectEnabled(@Param("channelId") Long channelId,
                                        @Param("skuCode") String skuCode);

    /**
     * 原子扣减库存：remaining_stock >= quantity 才会成功，返回 0 表示库存不足。
     * <p>
     * 必须保留这条 SQL 的原子性，不能用「先查再减」替代，否则并发下会超卖。
     */
    int deductStock(@Param("id") Long id, @Param("quantity") Integer quantity);
}
