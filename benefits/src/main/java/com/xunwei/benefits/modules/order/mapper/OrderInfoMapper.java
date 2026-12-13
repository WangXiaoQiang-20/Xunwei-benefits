package com.xunwei.benefits.modules.order.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.xunwei.benefits.modules.order.entity.OrderInfo;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

/**
 * 主订单 Mapper。
 * <p>
 * 单表增删改查可以直接用 BaseMapper，涉及多表关联或复杂条件的统一写在
 * resources/mapper/order/OrderInfoMapper.xml。
 */
@Mapper
public interface OrderInfoMapper extends BaseMapper<OrderInfo> {

    /**
     * 按渠道 + 渠道订单号查订单，channelId 为空则不限渠道。
     */
    OrderInfo selectByChannelAndOutTradeSn(@Param("channelId") Long channelId,
                                           @Param("outTradeSn") String outTradeSn);

    boolean existsByChannelAndOutTradeSn(@Param("channelId") Long channelId,
                                         @Param("outTradeSn") String outTradeSn);

    /**
     * 统计某淘宝/大麦账号在某渠道商品下的有效下单数，用于领券超限校验。
     */
    int countByChannelSkuAndAccount(@Param("channelSku") String channelSku,
                                    @Param("rechargeAccount") String rechargeAccount);

    /**
     * 判断该手机号在该渠道商品下、指定时间区间内是否已有订单。
     */
    boolean existsOrderInTimeRange(@Param("channelSku") String channelSku,
                                   @Param("mobile") String mobile,
                                   @Param("startTime") String startTime,
                                   @Param("endTime") String endTime);

    /**
     * 发码数量 +1。
     */
    int increaseDeliveryNum(@Param("outTradeSn") String outTradeSn,
                            @Param("channelId") Long channelId);

    /**
     * 更新应发码总数。
     */
    int updateItemNum(@Param("outTradeSn") String outTradeSn,
                      @Param("channelId") Long channelId,
                      @Param("itemNum") Integer itemNum);

    /**
     * 更新订单状态。
     */
    int updateStatus(@Param("outTradeSn") String outTradeSn,
                     @Param("channelId") Long channelId,
                     @Param("status") Integer status);
}
