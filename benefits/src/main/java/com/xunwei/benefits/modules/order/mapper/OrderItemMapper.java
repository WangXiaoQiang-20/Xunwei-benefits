package com.xunwei.benefits.modules.order.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.xunwei.benefits.modules.order.entity.OrderItem;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 子订单 Mapper。
 */
@Mapper
public interface OrderItemMapper extends BaseMapper<OrderItem> {

    /**
     * 按主订单号查子订单，subOutTradeSn 可选。
     */
    List<OrderItem> selectByOutTradeSn(@Param("channelId") Long channelId,
                                       @Param("outTradeSn") String outTradeSn,
                                       @Param("subOutTradeSn") String subOutTradeSn);

    /**
     * 按子订单号查询单条。
     */
    OrderItem selectBySubOutTradeSn(@Param("subOutTradeSn") String subOutTradeSn);

    /**
     * 券码写入，同时把状态改成已发码并记录发放时间。
     */
    int updateCoupon(@Param("outTradeSn") String outTradeSn,
                     @Param("subOutTradeSn") String subOutTradeSn,
                     @Param("coupon") String coupon,
                     @Param("status") Integer status,
                     @Param("sendTime") String sendTime,
                     @Param("expireTime") String expireTime);

    /**
     * 核销回调用：按外部业务 ID + 券码定位子订单并更新状态。
     */
    int updateStatusByOutBizId(@Param("outBizId") String outBizId,
                               @Param("voucherId") String voucherId,
                               @Param("status") Integer status);
}
