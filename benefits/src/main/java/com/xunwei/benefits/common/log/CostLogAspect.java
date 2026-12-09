package com.xunwei.benefits.common.log;

import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.aspectj.lang.reflect.MethodSignature;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.lang.reflect.Method;

/**
 * {@link CostLog} 切面。
 * <p>
 * 只统计耗时，不做参数、返回值的序列化：一方面避免敏感信息落日志，
 * 另一方面 JSON 序列化大对象本身开销不小，会污染被测量的耗时。
 */
@Aspect
@Component
public class CostLogAspect {

    private static final String TAG = "[耗时]";

    private static final Logger LOG = LoggerFactory.getLogger(CostLogAspect.class);

    @Around("@annotation(com.xunwei.benefits.common.log.CostLog)")
    public Object around(ProceedingJoinPoint joinPoint) throws Throwable {
        MethodSignature signature = (MethodSignature) joinPoint.getSignature();
        Method method = signature.getMethod();
        CostLog costLog = method.getAnnotation(CostLog.class);

        String target = signature.getDeclaringType().getSimpleName() + "#" + method.getName();
        long start = System.currentTimeMillis();
        try {
            Object result = joinPoint.proceed();
            long cost = System.currentTimeMillis() - start;
            if (cost >= costLog.slowThreshold()) {
                // 慢方法单独打 WARN，方便直接按级别捞出来做性能排查
                LOG.warn("{} {} 业务={} 结果=成功但耗时偏高 耗时={}ms 阈值={}ms",
                        TAG, target, costLog.value(), cost, costLog.slowThreshold());
            } else {
                LOG.info("{} {} 业务={} 结果=成功 耗时={}ms", TAG, target, costLog.value(), cost);
            }
            return result;
        } catch (Throwable e) {
            long cost = System.currentTimeMillis() - start;
            LOG.error("{} {} 业务={} 结果=异常 耗时={}ms 异常={}: {}",
                    TAG, target, costLog.value(), cost, e.getClass().getSimpleName(), e.getMessage());
            // 原样抛出，交给 GlobalExceptionHandler 或上层事务处理，切面不吞异常
            throw e;
        }
    }
}
