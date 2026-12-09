package com.xunwei.benefits.modules.benefit.controller;

import com.alibaba.fastjson2.JSONObject;
import com.xunwei.benefits.common.dto.QueryAccountRequest;
import com.xunwei.benefits.common.enums.AliAccountTypeEnum;
import com.xunwei.benefits.common.log.LogUtil;
import com.xunwei.common.result.ApiResponse;
import com.xunwei.common.result.ResultCodeEnum;
import com.xunwei.common.result.ali.AliNotifyCodeEnum;
import com.xunwei.common.result.ali.AliNotifyResponse;
import com.xunwei.benefits.common.util.SecurityUtil;
import com.xunwei.benefits.common.util.ssl.AESUtil;
import com.xunwei.benefits.common.vo.AliAccountVO;
import com.xunwei.benefits.modules.benefit.service.AliBenefitCallbackService;
import com.xunwei.benefits.modules.order.service.AliBenefitApiService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.regex.Pattern;

/**
 * 阿里权益相关接口。
 * <p>
 * 由旧项目的 ManageController + NotifyController 合并而来：
 * - 账户查询（淘票票 / 大麦）合并成一个方法，用 accountType 区分；
 * - 核销回调从 NotifyController 搬过来，路径保持 /notify/aliquanyi 以兼容线上配置。
 */
@Slf4j
@RestController
@RequestMapping
@RequiredArgsConstructor
public class AliOrderController {

    private static final Pattern MOBILE_PATTERN = Pattern.compile("^1[3-9]\\d{9}$");

    private final AliBenefitApiService aliBenefitApiService;
    private final AliBenefitCallbackService callbackService;

    /**
     * 按手机号查淘宝/大麦账号。
     * <p>
     * 三种入口共用这一个方法：
     * - /ali/order/account 用 accountType 指定类型；
     */
    @PostMapping("/ali/queryAccount")
    public ApiResponse<List<AliAccountVO>> queryAccount(@RequestBody QueryAccountRequest request) {
        if (request == null || request.getMobile() == null || request.getAccountType() == null) {
            return ApiResponse.fail(ResultCodeEnum.PARAMS_ERROR, "参数不能为空");
        }
        String mobile = request.getMobile();

        mobile = decryptMobile(mobile);
        if (!MOBILE_PATTERN.matcher(mobile).matches()) {
            log.warn("手机号格式错误 mobile={}", LogUtil.maskMobile(mobile));
            return ApiResponse.fail(ResultCodeEnum.MOBILE_FORMAT_ERROR);
        }

        List<AliAccountVO> accounts = aliBenefitApiService.queryAccount(mobile, AliAccountTypeEnum.getByCode(request.getAccountType()));
        log.info("账户查询完成 type={} count={}", request.getAccountType(), accounts.size());
        return ApiResponse.ok(accounts);
    }

    /**
     * 阿里权益核销回调。
     * <p>
     * /notify/aliquanyi 是旧路径，阿里侧配置的就是它
     */
    @PostMapping("/notify/aliquanyi")
    public AliNotifyResponse notify(@RequestBody JSONObject param) {
        try {
            return callbackService.handleCallback(param);
        } catch (Exception e) {
            // 兜底异常必须返回约定码，否则阿里侧会一直重推。
            // 券码只打脱敏值，完整报文已由 service 落库到 full_params 可回溯
            log.error("核销回调异常 outBizId={} voucherId={}", param.getString("outBizId"),
                    LogUtil.maskCoupon(param.getString("voucherId")), e);
            return AliNotifyResponse.of(AliNotifyCodeEnum.SYSTEM_ERROR);
        }
    }

    /**
     * 手机号支持 AES 加密传输，解密后符合手机号格式才采用，否则按明文处理。
     */
    private String decryptMobile(String mobile) {
        if (mobile == null) {
            return null;
        }
        try {
            String decrypted = AESUtil.decryptEasy(SecurityUtil.getMobileDecryptKey(), mobile);
            if (decrypted != null && MOBILE_PATTERN.matcher(decrypted).matches()) {
                return decrypted;
            }
        } catch (Exception e) {
            log.debug("手机号解密失败");
        }
        return mobile;
    }
}
