package com.xunwei.benefits.modules.tuiliu.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.xunwei.benefits.modules.tuiliu.entity.TuiliuChannel;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

@Mapper
public interface TuiliuChannelMapper extends BaseMapper<TuiliuChannel> {

    /**
     * 按 appId 查启用的推流公司。
     */
    TuiliuChannel selectByAppId(@Param("appId") String appId);
}
