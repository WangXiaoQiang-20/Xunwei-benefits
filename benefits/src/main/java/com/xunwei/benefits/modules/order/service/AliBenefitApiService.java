package com.xunwei.benefits.modules.order.service;

import com.alibaba.fastjson2.JSONArray;
import com.alibaba.fastjson2.JSONObject;
import com.taobao.api.DefaultTaobaoClient;
import com.taobao.api.TaobaoClient;
import com.taobao.api.request.FilmAccountPhoneQueryRequest;
import com.taobao.api.request.FilmLotteryPerformanceInvalidRequest;
import com.taobao.api.request.FilmLotteryPerformanceRequest;
import com.taobao.api.response.FilmAccountPhoneQueryResponse;
import com.taobao.api.response.FilmLotteryPerformanceInvalidResponse;
import com.taobao.api.response.FilmLotteryPerformanceResponse;
import com.xunwei.benefits.common.enums.AliAccountTypeEnum;
import com.xunwei.benefits.common.enums.SkuTypeEnum;
import com.xunwei.benefits.common.log.CostLog;
import com.xunwei.benefits.common.log.LogUtil;
import com.xunwei.benefits.common.vo.AliAccountVO;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.util.ArrayList;
import java.util.List;

@Slf4j
@Service
public class AliBenefitApiService {

    private static final String DEFAULT_GATEWAY = "http://gw.api.taobao.com/router/rest";

    /** 淘票票/大麦开放平台业务成功码 */
    private static final String SUCCESS_CODE = "0";

    @Value("${ali.api.appKey:35063822}")
    private String aliApiKey;

    @Value("${ali.api.appSecret:}")
    private String aliAppSecret;

    @Value("${ali.api.gateway:}")
    private String aliGateway;

    /**
     * 按手机号查阿里侧账号。未配置、调用失败、异常一律返回空列表且不抛异常，
     * 由发货流程按「无账号」处理，不能让下游因查账号失败而中断下单。
     */
    @CostLog(value = "阿里查账号", slowThreshold = 1000)
    public List<AliAccountVO> queryAccount(String mobile, AliAccountTypeEnum accountType) {
        boolean damai = accountType == AliAccountTypeEnum.DAMAI;
        String type = typeName(damai);
        if (!isConfigured()) {
            log.warn("查账号未配置 type={} mobile={}", type, LogUtil.maskMobile(mobile));
            return List.of();
        }
        try {
            FilmAccountPhoneQueryRequest request = new FilmAccountPhoneQueryRequest();
            request.setPhone(mobile);
            if (damai) {
                request.setSite("damai");
            }
            FilmAccountPhoneQueryResponse response = newClient(gateway()).execute(request);
            log.debug("查账号报文 type={} body={}", type, response.getBody());

            FilmAccountPhoneQueryResponse.ResultListModel result = response.getResult();
            if (result == null || !SUCCESS_CODE.equals(result.getReturnCode())) {
                log.warn("查账号失败 type={} code={} msg={} body={}", type,
                        result == null ? "result为空" : result.getReturnCode(),
                        result == null ? "" : result.getReturnMessage(),
                        LogUtil.briefBody(response.getBody()));
                return List.of();
            }
            List<AliAccountVO> accounts = toAccounts(result.getAccountList(), damai, mobile);
            log.info("查账号完成 type={} mobile={} count={}", type, LogUtil.maskMobile(mobile), accounts.size());
            return accounts;
        } catch (Exception e) {
            log.error("查账号异常 type={} mobile={}", type, LogUtil.maskMobile(mobile), e);
            return List.of();
        }
    }

    /**
     * 大麦昵称为空回落掩码手机号，淘票票不下发 isNewUser（保持 VO 为 null，序列化时省略字段）。
     */
    private List<AliAccountVO> toAccounts(List<FilmAccountPhoneQueryResponse.Model> list,
                                          boolean damai, String mobile) {
        if (list == null || list.isEmpty()) {
            return List.of();
        }
        List<AliAccountVO> accounts = new ArrayList<>(list.size());
        for (FilmAccountPhoneQueryResponse.Model model : list) {
            AliAccountVO account = new AliAccountVO();
            account.setRechargeAccount(model.getMixUserId());
            String nick = model.getUserNick();
            if (damai && !StringUtils.hasText(nick)) {
                nick = LogUtil.maskMobile(mobile);
            }
            account.setRechargeAccountName(nick);
            if (damai) {
                account.setIsNewUser(Boolean.TRUE.equals(model.getIsNewUser()));
            }
            accounts.add(account);
        }
        return accounts;
    }

    @CostLog(value = "阿里发券", slowThreshold = 2000)
    public JSONArray issueCoupon(String outTradeSn, String subOutTradeSn, Long channelId,
                                 String spreadId, String account, SkuTypeEnum skuType) {
        boolean damai = skuType == SkuTypeEnum.DAMAI;
        String type = typeName(damai);
        JSONArray coupons = new JSONArray();
        if (!StringUtils.hasText(account) || !StringUtils.hasText(spreadId) || !isConfigured()) {
            log.warn("发券参数不完整 type={} subSn={}", type, subOutTradeSn);
            return coupons;
        }
        try {
            TaobaoClient client = newClient(gateway());
            FilmLotteryPerformanceRequest request = new FilmLotteryPerformanceRequest();
            FilmLotteryPerformanceRequest.LotteryPerformanceTopParam param =
                    new FilmLotteryPerformanceRequest.LotteryPerformanceTopParam();
            param.setMixUserId(account);
            param.setSpreadId(spreadId);
            param.setOutBizId(subOutTradeSn);
            param.setPlatform(8L);
            param.setBizExtInfo(damai ? "{\"sendChannel\":\"mobile_yjf_dm\"}"
                    : "{\"sendChannel\":\"mobile_yjf\"}");
            request.setLotteryPerformanceTopParam(param);

            FilmLotteryPerformanceResponse response = client.execute(request);
            log.debug("发券报文 type={} body={}", type, response.getBody());

            if (!SUCCESS_CODE.equals(response.getReturnCode()) || response.getReturnValue() == null) {
                log.warn("发券失败 type={} subSn={} code={}", type, subOutTradeSn, response.getReturnCode());
                return coupons;
            }
            List<FilmLotteryPerformanceResponse.LotteryPerformanceRewardDTO> rewards =
                    response.getReturnValue().getRewards();
            if (rewards == null) {
                log.warn("发券无奖励 type={} subSn={}", type, subOutTradeSn);
                return coupons;
            }
            for (FilmLotteryPerformanceResponse.LotteryPerformanceRewardDTO reward : rewards) {
                JSONObject info = new JSONObject();
                info.put("outTradeSn", outTradeSn);
                info.put("subOutTradeSn", subOutTradeSn);
                info.put("channelId", channelId);
                info.put("rewardTitle", reward.getRewardTitle());
                info.put("rewardType", reward.getRewardType());
                info.put("rewardCount", reward.getRewardCount());
                info.put("rewardUnit", reward.getRewardUnit());
                info.put("gmtExpire", reward.getGmtExpire());
                info.put("costPrice", reward.getCostPrice());

                List<FilmLotteryPerformanceResponse.RewardInfoDTO> codes = reward.getCodeInfoList();
                if (codes != null && !codes.isEmpty()) {
                    info.put("coupon", codes.get(0).getCode());
                }
                coupons.add(info);
            }
            log.info("发券完成 type={} subSn={} count={}", type, subOutTradeSn, coupons.size());
        } catch (Exception e) {
            log.error("发券异常 type={} subSn={}", type, subOutTradeSn, e);
        }
        return coupons;
    }

    @CostLog(value = "大麦撤券", slowThreshold = 2000)
    public boolean cancelDamaiCoupon(String subOutTradeSn, String account) {
        if (!StringUtils.hasText(subOutTradeSn) || !StringUtils.hasText(account)
                || !isConfigured()) {
            log.warn("撤券参数不完整 subSn={} account={} 已配置={}",
                    subOutTradeSn, LogUtil.maskAccount(account), isConfigured());
            return false;
        }
        try {
            TaobaoClient client = newClient(gateway());
            FilmLotteryPerformanceInvalidRequest request = new FilmLotteryPerformanceInvalidRequest();
            FilmLotteryPerformanceInvalidRequest.PerformanceInvalidTopParam param =
                    new FilmLotteryPerformanceInvalidRequest.PerformanceInvalidTopParam();
            param.setOutBizId(subOutTradeSn);
            param.setMixUserId(account);
            param.setBizExtInfo("{\"sendChannel\":\"mobile_yjf_dm\"}");
            request.setPerformanceInvalidTopParam(param);

            FilmLotteryPerformanceInvalidResponse response = client.execute(request);
            boolean success = SUCCESS_CODE.equals(response.getReturnCode());
            log.info("撤券完成 subSn={} ok={}", subOutTradeSn, success);
            if (!success) {
                log.warn("撤券失败 subSn={} code={}", subOutTradeSn, response.getReturnCode());
            }
            return success;
        } catch (Exception e) {
            log.error("撤券异常 subSn={}", subOutTradeSn, e);
            return false;
        }
    }

    private TaobaoClient newClient(String gateway) {
        return new DefaultTaobaoClient(gateway, aliApiKey, aliAppSecret);
    }

    private String gateway() {
        return StringUtils.hasText(aliGateway) ? aliGateway : DEFAULT_GATEWAY;
    }

    private boolean isConfigured() {
        return StringUtils.hasText(aliAppSecret);
    }

    private String typeName(boolean damai) {
        return damai ? "大麦" : "淘票票";
    }
}
