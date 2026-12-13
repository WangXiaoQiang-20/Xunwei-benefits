package com.xunwei.benefits.modules.tuiliu.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.xunwei.benefits.modules.tuiliu.entity.TuiliuReport;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.Collection;
import java.util.List;

@Mapper
public interface TuiliuReportMapper extends BaseMapper<TuiliuReport> {

    /**
     * 批量查已存在的 (flow_id, phone) 组合，批量上报时用它一次性过滤重复。
     */
    List<TuiliuReport> selectExistingKeys(@Param("channelId") Long channelId,
                                          @Param("flowIds") Collection<String> flowIds,
                                          @Param("phones") Collection<String> phones);
}
