package com.xunwei.benefits.modules.product.mapper;

import com.xunwei.benefits.common.vo.ChannelSkuVo;
import com.xunwei.benefits.common.vo.SkuItemVo;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface SkuMapper {

    ChannelSkuVo selectChannelSku(@Param("channelItem") String channelItem,
                                  @Param("channelId") Long channelId);

    List<SkuItemVo> selectDeliveryItems(@Param("channelSkuId") Long channelSkuId);
}
