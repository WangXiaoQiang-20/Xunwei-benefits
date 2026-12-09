package com.xunwei.benefits.modules.order.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.xunwei.benefits.modules.order.entity.TppSpeadInfo;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface TppSpeadInfoMapper extends BaseMapper<TppSpeadInfo> {

    /**
     * 按 SKU 取可用活动配置：库存必须大于 1（留一个安全余量）。
     */
    TppSpeadInfo selectAvailableBySku(@Param("skuSn") String skuSn);

    /**
     * 扣减活动库存，返回影响行数，0 表示库存不足。
     */
    int deductStock(@Param("id") Long id);
}
