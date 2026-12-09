package com.xunwei.benefits.common.exception;

import com.xunwei.common.result.ResultCodeEnum;
import lombok.Getter;

/**
 * 业务异常。
 * <p>
 * 只用来表达「可预期的失败」（渠道不存在、库存不足、参数不合法），
 * 系统级异常不要用它包装，交给全局处理器兜底打日志。
 * <p>
 * 注意：带 {@code @Transactional(rollbackFor = Exception.class)} 的方法里抛本异常会回滚，
 * 需要保留已落库数据（如订单已创建、仅发货失败）时不要抛，直接返回失败结果。
 */
@Getter
public class BizException extends RuntimeException {

    private final String code;

    public BizException(ResultCodeEnum resultCode) {
        super(resultCode.getMsg());
        this.code = resultCode.getCode();
    }

    public BizException(ResultCodeEnum resultCode, String message) {
        super(message);
        this.code = resultCode.getCode();
    }

    public static BizException of(ResultCodeEnum resultCode) {
        return new BizException(resultCode);
    }

    public static BizException of(ResultCodeEnum resultCode, String message) {
        return new BizException(resultCode, message);
    }
}
