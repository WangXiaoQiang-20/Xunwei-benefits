package com.xunwei.benefits.modules.order.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.xunwei.benefits.modules.order.entity.TppDeliveryAbnormalOrder;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface TppDeliveryAbnormalOrderMapper extends BaseMapper<TppDeliveryAbnormalOrder> {

    /**
     * 查询待人工处理的发货异常记录。
     */
    List<TppDeliveryAbnormalOrder> selectPending(@Param("limit") Integer limit);
}
