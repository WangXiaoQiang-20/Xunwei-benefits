package com.xunwei.benefits.modules.benefit.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.xunwei.benefits.modules.benefit.entity.AliBenefitCallback;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface AliBenefitCallbackMapper extends BaseMapper<AliBenefitCallback> {

    /**
     * 按外部业务 ID 查回调记录，用于幂等判断。
     */
    List<AliBenefitCallback> selectByOutBizId(@Param("outBizId") String outBizId);
}
