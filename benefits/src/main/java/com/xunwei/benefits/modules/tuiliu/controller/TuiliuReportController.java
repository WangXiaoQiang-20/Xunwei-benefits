package com.xunwei.benefits.modules.tuiliu.controller;

import com.alibaba.fastjson2.JSON;
import com.xunwei.benefits.common.dto.TuiliuReportRequest;
import com.xunwei.common.result.tuiliu.TuiliuReportResponse;
import com.xunwei.common.result.tuiliu.TuiliuErrorCodeEnum;
import com.xunwei.benefits.common.log.LogUtil;
import com.xunwei.benefits.common.util.TuiliuSignUtil;
import com.xunwei.benefits.modules.tuiliu.entity.TuiliuChannel;
import com.xunwei.benefits.modules.tuiliu.service.TuiliuChannelService;
import com.xunwei.benefits.modules.tuiliu.service.TuiliuReportService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 推流获客上报。
 * <p>
 * 只保留 orderCallback 一个接口（旧服务的 /tuiliu/report、/tuiliu/callbackByDate 已废弃）。
 * 验签必须用原始报文：反序列化再序列化会改变字段顺序和空格，签名必然对不上。
 */
@Slf4j
@RestController
@RequestMapping("/tuiliu")
@RequiredArgsConstructor
public class TuiliuReportController {

    private final TuiliuReportService reportService;
    private final TuiliuChannelService channelService;

    @PostMapping("/order/callback")
    public TuiliuReportResponse orderCallback(@RequestBody String rawBody,
                                              @RequestHeader("X-App-Id") String appId,
                                              @RequestHeader("X-Sign") String sign) {
        // 原始报文里含上报手机号，只打长度不打内容；验签失败时也只在 DEBUG 输出
        log.info("推流上报请求 appId={} len={}", appId, rawBody == null ? 0 : rawBody.length());
        log.debug("推流原始报文 appId={} sign={} body={}", appId, sign, LogUtil.brief(rawBody, 1000));

        TuiliuReportResponse response;
        try {
            if (!StringUtils.hasText(rawBody)) {
                log.warn("请求体为空 appId={}", appId);
                return TuiliuReportResponse.fail(TuiliuErrorCodeEnum.PARAM_INVALID);
            }

            TuiliuChannel channel = channelService.getByAppId(appId);
            if (channel == null) {
                log.warn("渠道不存在 appId={}", appId);
                return TuiliuReportResponse.fail(TuiliuErrorCodeEnum.CHANNEL_NOT_FOUND);
            }
            String appSecret = channel.getAppSecret();
            if (!StringUtils.hasText(appSecret)) {
                log.error("渠道未配置密钥 appId={} channel={}", appId, channel.getId());
                return TuiliuReportResponse.fail(TuiliuErrorCodeEnum.CHANNEL_NOT_FOUND);
            }

            if (!TuiliuSignUtil.verifySign(rawBody, appSecret, sign)) {
                log.warn("验签失败 appId={} channel={}", appId, channel.getId());
                return TuiliuReportResponse.fail(TuiliuErrorCodeEnum.SIGN_VERIFY_FAIL);
            }

            List<TuiliuReportRequest> requests;
            try {
                requests = JSON.parseArray(rawBody, TuiliuReportRequest.class);
            } catch (Exception e) {
                log.error("报文解析失败 appId={} body={}", appId, LogUtil.brief(rawBody, 500), e);
                return TuiliuReportResponse.fail(TuiliuErrorCodeEnum.PARAM_INVALID);
            }

            response = reportService.orderCallback(requests, channel);
            log.info("推流上报返回 appId={} code={} msg={}", appId, response.getCode(), response.getMessage());
            return response;
        } catch (Exception e) {
            log.error("推流上报异常 appId={} len={}", appId, rawBody == null ? 0 : rawBody.length(), e);
            return TuiliuReportResponse.fail(TuiliuErrorCodeEnum.SYSTEM_ERROR);
        }
    }
}
