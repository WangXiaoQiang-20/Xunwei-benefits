package com.xunwei.benefits.modules.order.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.xunwei.benefits.modules.order.entity.ProductMonthlySubscription;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

@Mapper
public interface ProductMonthlySubscriptionMapper extends BaseMapper<ProductMonthlySubscription> {

    /**
     * 按手机号 + 产品编码查订阅记录。
     */
    ProductMonthlySubscription selectByMobileAndGoodsId(@Param("mobile") String mobile,
                                                        @Param("goodsId") String goodsId);

    /**
     * 续费：累加连续月数并刷新最后下单时间。
     */
    int renewSubscription(@Param("id") Long id,
                          @Param("continuousMonths") Integer continuousMonths);
}
