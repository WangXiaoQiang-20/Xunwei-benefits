package com.xunwei.benefits.modules.order.service;

import com.alibaba.fastjson2.JSONObject;
import com.xunwei.benefits.common.enums.SkuTypeEnum;
import com.xunwei.benefits.common.enums.SmsSwitchEnum;
import com.xunwei.benefits.common.enums.SmsTemplateEnum;
import com.xunwei.benefits.common.log.LogUtil;
import com.xunwei.benefits.common.properties.SmsTemplateProperties;
import com.xunwei.benefits.common.util.SmsUtils;
import com.xunwei.benefits.common.vo.ChannelSkuVo;
import com.xunwei.benefits.modules.order.entity.OrderInfo;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.util.function.Supplier;


/**
 * 订单短信。
 * <p>
 * 模板编号跟短信平台约定死，统一由 {@link SmsTemplateEnum} 表达语义、在 sms-template 里配号，
 * 代码里不出现裸数字，避免后面接手的人看到 394504 不知道是什么意思。
 * <p>
 * 日志注意：手机号只允许以脱敏形式出现；模板参数里的 mobile 是给短信平台做脱敏展示用的，不是日志字段。
 * <p>
 * 四个入口最终都走 {@link #send}：手机号校验、签名查找、模板号取值、发送只在这里做一次。
 * 模板参数按模板逐个拼，不要合并成一个大而全的 map——多传的字段会被短信平台当成非法参数。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class SmsService {

    private static final String PARAM_MOBILE = "mobile";
    private static final String PARAM_SKU_NAME = "skuName";
    private static final String PARAM_PLATFORM = "platform";
    private static final String PARAM_URL = "url";

    /**
     * 手机号长度下限，短于这个值说明数据是脏的，直接跳过，不推给短信平台
     */
    private static final int MIN_MOBILE_LENGTH = 11;

    private final SmsUtils smsUtils;
    private final ShortLinkService shortLinkService;
    private final SmsTemplateProperties props;

    @Value("${taopiaopiao.server.h5:}")
    private String tppH5Url;

    /**
     * 发货成功：告诉用户券发到了哪个账号。
     */
    public void sendSuccess(OrderInfo order, ChannelSkuVo skuVo) {
        send(order, skuVo, SmsTemplateEnum.SUCCESS, () -> {
            JSONObject param = baseParam(order, skuVo);
            param.put(PARAM_PLATFORM, platformName(skuVo));
            return param;
        });
    }

    /**
     * 无账号：引导用户注册后回站领取，需要带领取链接。
     */
    public void sendNoAccount(OrderInfo order, ChannelSkuVo skuVo) {
        send(order, skuVo, SmsTemplateEnum.NO_ACCOUNT, () -> {
            JSONObject param = baseParam(order, skuVo);
            param.put(PARAM_PLATFORM, platformName(skuVo));
            param.put(PARAM_URL, buildShortLink(skuVo.getSkuName(), order.getOutTradeSn()));
            return param;
        });
    }
    /**
     * 单账号：引导用户去指定链接领取。
     */
    public void sendSingleAccount(OrderInfo order, ChannelSkuVo skuVo) {
        send(order, skuVo, SmsTemplateEnum.SINGLE_ACCOUNT, () -> {
            JSONObject param = baseParam(order, skuVo);
            param.put(PARAM_PLATFORM, platformName(skuVo));
            param.put(PARAM_URL, buildShortLink(skuVo.getSkuName(), order.getOutTradeSn()));
            return param;
        });
    }

    /**
     * 多账号：引导用户去指定链接领取。
     */
    public void sendMultiAccount(OrderInfo order, ChannelSkuVo skuVo) {
        send(order, skuVo, SmsTemplateEnum.MULTI_ACCOUNT, () -> {
            JSONObject param = baseParam(order, skuVo);
            param.put(PARAM_PLATFORM, platformName(skuVo));
            param.put(PARAM_URL, buildShortLink(skuVo.getSkuName(), order.getOutTradeSn()));
            return param;
        });
    }

    /**
     * 券码超限：模板只需要商品名。
     */
    public void sendOverLimit(OrderInfo order, ChannelSkuVo skuVo) {
        send(order, skuVo, SmsTemplateEnum.TPP_OVER_LIMIT, () -> {
            JSONObject param = new JSONObject();
            param.put(PARAM_SKU_NAME, skuVo.getSkuName());
            return param;
        });
    }

    /**
     * 大麦新账号：首次开通的欢迎短信。
     */
    public void sendDamaiNewAccount(OrderInfo order, ChannelSkuVo skuVo) {
        send(order, skuVo, SmsTemplateEnum.DM_NEW_ACCOUNT, () -> baseParam(order, skuVo));
    }

    /**
     * 短信发送统一入口。
     * <p>
     * 参数用 Supplier 延迟拼装：手机号或签名不合法时直接返回，
     * 不去调短链服务，避免为一条发不出去的短信白等一次 HTTP。
     * 短信属于旁路动作，任何异常都只记录，不向上抛，不能把下单/发货流程带崩。
     */
    private void send(OrderInfo order, ChannelSkuVo skuVo, SmsTemplateEnum template,
                      Supplier<JSONObject> paramSupplier) {
        if (skuVo == null || order == null) {
            log.warn("[短信发送] order 或 skuVo 为空，跳过 template={} sn={}", template.getKey(), order.getOutTradeSn());
            return;
        }
        if (skuVo.getSmsSwitch() == null || skuVo.getSmsSwitch().equals(SmsSwitchEnum.NOT_SEND.getCode())) {
            log.warn("[短信发送] 渠道sku短信开关未开，跳过 template={} sn={} channelSku={}",
                    template.getKey(), order.getOutTradeSn(), skuVo.getSku());
            return;
        }
        String mobile = order.getMobile();
        if (!StringUtils.hasText(mobile) || mobile.length() < MIN_MOBILE_LENGTH) {
            log.warn("[短信发送] 手机号格式异常，跳过 template={} sn={} mobile={}",
                    template.getKey(), order.getOutTradeSn(), LogUtil.maskMobile(mobile));
            return;
        }

        SmsTemplateProperties.SignatureConfig cfg = props.getSignatureConfig(skuVo.getSmsSignature());
        if (cfg == null) {
            log.warn("[短信发送] 签名未配置，跳过 channel={} sku={} signature={}",
                    skuVo.getChannelNo(), skuVo.getSku(), skuVo.getSmsSignature());
            return;
        }

        try {
            Integer code = cfg.code(template);
            smsUtils.sendTemplateSms(code, cfg.getName(), mobile, paramSupplier.get());
            log.info("[短信发送] 提交完成 template={} code={} signature={} sn={} mobile={}",
                    template.getKey(), code, cfg.getName(), order.getOutTradeSn(), LogUtil.maskMobile(mobile));
        } catch (Exception e) {
            log.error("[短信发送] 发送异常 template={} sn={} mobile={}",
                    template.getKey(), order.getOutTradeSn(), LogUtil.maskMobile(mobile), e);
        }
    }

    /**
     * 通用模板参数：商品名 + 脱敏手机号。
     * mobile 是给短信平台做脱敏展示的，不是日志字段。
     */
    private JSONObject baseParam(OrderInfo order, ChannelSkuVo skuVo) {
        JSONObject param = new JSONObject();
        param.put(PARAM_SKU_NAME, skuVo.getSkuName());
        param.put(PARAM_MOBILE, LogUtil.maskMobile(order.getMobile()));
        return param;
    }

    /**
     * 渠道平台名称。skuType 可能为空，枚举查不到时返回空串，不能拆箱抛 NPE。
     */
    private String platformName(ChannelSkuVo skuVo) {
        Integer skuType = skuVo.getSkuType();
        if (skuType == null) {
            return "";
        }
        String name = SkuTypeEnum.getNameByCode(skuType);
        return name == null ? "" : name;
    }

    /**
     * 领取短链：长链容易被运营商截断，优先转短链，转换失败降级长链。
     */
    private String buildShortLink(String skuName, String outTradeSn) {
        String baseUrl = tppH5Url == null ? "" : tppH5Url;
        if (!StringUtils.hasText(baseUrl)) {
            // H5 域名没配时拼出来的链接点不开，直接跳过短链服务
            log.warn("[短信][短链] H5 域名未配置，链接不可用 sn={}", outTradeSn);
            return outTradeSn;
        }

        String longUrl = baseUrl + outTradeSn;
        String shortLink = shortLinkService.convert(skuName, longUrl);
        String finalLink = shortLink == null ? longUrl : shortLink;
        log.debug("[短信][短链] 领取链接 sn={} 方式={} link={}", outTradeSn,
                shortLink == null ? "长链降级" : "短链", LogUtil.brief(finalLink, 200));
        return finalLink;
    }
}
