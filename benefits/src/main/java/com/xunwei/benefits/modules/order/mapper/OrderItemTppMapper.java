package com.xunwei.benefits.modules.order.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.xunwei.benefits.modules.order.entity.OrderItemTpp;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface OrderItemTppMapper extends BaseMapper<OrderItemTpp> {

    /**
     * 按子订单号查询券码明细。
     */
    List<OrderItemTpp> selectBySubOutTradeSn(@Param("subOutTradeSn") String subOutTradeSn);
}
