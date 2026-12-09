package com.xunwei.benefits.common.exception;

import com.xunwei.common.result.ApiResponse;
import com.xunwei.common.result.ResultCodeEnum;
import jakarta.servlet.http.HttpServletRequest;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.validation.BindException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

/**
 * 全局异常处理。
 * <p>
 * 统一返回 ApiResponse 结构，保证调用方拿到的永远是 code/msg/data 三段式。
 * <p>
 * 日志规范：[异常][分类]，带上 path 和异常类型，便于按路径统计错误率。
 */
@Slf4j
@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(BizException.class)
    public ApiResponse<Void> handleBiz(BizException e, HttpServletRequest request) {
        log.warn("业务异常 path={} code={} msg={}", request.getRequestURI(), e.getCode(), e.getMessage());
        return ApiResponse.fail(e.getCode(), e.getMessage());
    }

    @ExceptionHandler({MethodArgumentNotValidException.class, BindException.class,
            MissingServletRequestParameterException.class, HttpMessageNotReadableException.class})
    public ApiResponse<Void> handleParam(Exception e, HttpServletRequest request) {
        log.warn("参数异常 path={} type={} msg={}",
                request.getRequestURI(), e.getClass().getSimpleName(), e.getMessage());
        return ApiResponse.fail(ResultCodeEnum.PARAMS_ERROR, "参数错误: " + e.getMessage());
    }

    @ExceptionHandler(Exception.class)
    public ApiResponse<Void> handleOther(Exception e, HttpServletRequest request) {
        // 未捕获异常一律 ERROR 并带完整堆栈，是排查线上问题的第一入口
        log.error("未捕获异常 path={}", request.getRequestURI(), e);
        return ApiResponse.fail(ResultCodeEnum.SYS_ERROR);
    }
}
