package com.xunwei.common.result;

import lombok.Data;

import java.io.Serializable;

/**
 * 统一接口返回体。
 * <p>
 * 字段名保持 code / msg / data 三段式，与渠道方和后台前端已有解析方式一致；
 * code 一律取自 {@link ResultCodeEnum#getCode()}，不再使用 HTTP 状态码语义。
 */
@Data
public class ApiResponse<T> implements Serializable {

    private String code;

    private String msg;

    private T data;

    public ApiResponse() {
    }

    private ApiResponse(String code, String msg, T data) {
        this.code = code;
        this.msg = msg;
        this.data = data;
    }

    public static <T> ApiResponse<T> ok() {
        return new ApiResponse<>(ResultCodeEnum.SUCCESS.getCode(), ResultCodeEnum.SUCCESS.getMsg(), null);
    }

    public static <T> ApiResponse<T> ok(T data) {
        return of(ResultCodeEnum.SUCCESS, ResultCodeEnum.SUCCESS.getMsg(), data);
    }

    /**
     * 提示语与枚举默认值不一致时使用，code 仍由枚举决定。
     */
    public static <T> ApiResponse<T> of(ResultCodeEnum resultCode, String msg, T data) {
        return new ApiResponse<>(resultCode.getCode(), msg, data);
    }

    public static <T> ApiResponse<T> fail(ResultCodeEnum resultCode) {
        return new ApiResponse<>(resultCode.getCode(), resultCode.getMsg(), null);
    }

    public static <T> ApiResponse<T> fail(ResultCodeEnum resultCode, String msg) {
        return new ApiResponse<>(resultCode.getCode(), msg, null);
    }

    /**
     * 透传上游已有的 code（如业务异常携带的码），
     * 避免为反向查枚举而维护 code 到枚举的映射。
     */
    public static <T> ApiResponse<T> fail(String code, String msg) {
        return new ApiResponse<>(code, msg, null);
    }
}
