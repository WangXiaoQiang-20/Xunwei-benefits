package com.xunwei.common.result.tuiliu;

import lombok.Data;

/**
 * 推流上报响应。
 * <p>
 * 对外协议，与统一返回体 {@code ApiResponse} 不通用：code 是 Integer、提示字段叫 message、没有 data。
 * 这是与推流公司的书面约定，改动需先与对方同步。
 */
@Data
public class TuiliuReportResponse {

    private Integer code;

    private String message;

    public TuiliuReportResponse() {
    }

    public TuiliuReportResponse(Integer code, String message) {
        this.code = code;
        this.message = message;
    }

    public static TuiliuReportResponse success() {
        return new TuiliuReportResponse(TuiliuErrorCodeEnum.SUCCESS.getCode(),
                TuiliuErrorCodeEnum.SUCCESS.getMessage());
    }

    public static TuiliuReportResponse fail(TuiliuErrorCodeEnum errorCodeEnum) {
        return new TuiliuReportResponse(errorCodeEnum.getCode(), errorCodeEnum.getMessage());
    }

    /**
     * 沿用约定码、只替换提示语（如具体到某个字段校验失败）。
     */
    public static TuiliuReportResponse fail(TuiliuErrorCodeEnum errorCodeEnum, String message) {
        return new TuiliuReportResponse(errorCodeEnum.getCode(), message);
    }
}
