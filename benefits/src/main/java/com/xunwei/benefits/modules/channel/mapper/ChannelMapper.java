package com.xunwei.benefits.modules.channel.mapper;

import com.xunwei.benefits.common.vo.ChannelInfoVo;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

@Mapper
public interface ChannelMapper {

    ChannelInfoVo selectByAppId(@Param("appId") String appId);
}
