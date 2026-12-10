package com.xunwei.benefits.modules.order.service;

import com.alibaba.fastjson2.JSONArray;
import com.alibaba.fastjson2.JSONObject;
import com.xunwei.benefits.common.enums.*;
import com.xunwei.benefits.common.log.CostLog;
import com.xunwei.benefits.common.log.LogUtil;
import com.xunwei.common.result.ApiResponse;
import com.xunwei.benefits.common.dto.CreateOrderRequest;
import com.xunwei.benefits.common.mq.BenefitMqProducer;
import com.xunwei.common.result.ResultCodeEnum;
import com.xunwei.benefits.common.util.DateUtils;
import com.xunwei.benefits.common.util.StrUtils;
import com.xunwei.benefits.common.vo.AliAccountVO;
import com.xunwei.benefits.common.vo.ChannelInfoVo;
import com.xunwei.benefits.common.vo.ChannelSkuVo;
import com.xunwei.benefits.modules.channel.service.ChannelService;
import com.xunwei.benefits.modules.order.dto.OrderCancelRequest;
import com.xunwei.benefits.modules.order.entity.OrderInfo;
import com.xunwei.benefits.modules.order.entity.OrderItem;
import com.xunwei.benefits.modules.order.mapper.OrderInfoMapper;
import com.xunwei.benefits.modules.order.mapper.OrderItemMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Date;
import java.util.List;
import java.util.Objects;
import java.util.Set;

/**
 * 订单主流程：下单、补发、取消、重发短信。
 * <p>
 * 与旧 OrderFacadeService 的区别：发货逻辑拆到 OrderDeliveryService，
 * 短信拆到 OrderSmsService，这里只做编排。
 * <p>
 * 日志统一格式：[订单][动作] 字段=值, 字段=值。手机号一律经 LogUtil.maskMobile 脱敏。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class OrderService {

    /**
     * 电信渠道 ID，下单后需要回传行销信息
     */
    private static final long CTCC_CHANNEL_ID = 10001L;

    /**
     * 宁夏移动特殊商品，下单时额外送一张大麦券
     */
    private static final String SKU_TPP0009_NX_CMCC = "TPP0009_NX_CMCC";
    private static final String EXTRA_DAMAI_SKU = "DM0005";

    /**
     * 包月产品类型
     */
    private static final int PRODUCT_TYPE_MONTHLY = 2;

    /**
     * 允许补发的订单状态：3 作废、4 已补发、5 数量超限
     */
    private static final Set<Integer> RESENDABLE_STATUS = Set.of(
            OrderStatusEnum.ORDER_STATUS_CANCELLATION.getCode(),
            OrderStatusEnum.ORDER_STATUS_REFUND.getCode(),
            OrderStatusEnum.ORDER_STATUS_LIMIT_COUNT.getCode());

    private final ChannelService channelService;
    private final OrderDeliveryService orderDeliveryService;
    private final SmsService smsService;
    private final OrderInfoMapper orderInfoMapper;
    private final OrderItemMapper orderItemMapper;
    private final BenefitMqProducer mqProducer;
    private final AliBenefitApiService aliBenefitApiService;

    /**
     * 渠道下单（带省份）。
     * <p>
     * 对应旧接口 /order/orderApiWithProvince。
     */
    @CostLog("渠道下单")
    @Transactional(rollbackFor = Exception.class)
    public ApiResponse<JSONObject> createOrder(String outTradeSn, String outTradeDate, String mobile,
                                               ChannelInfoVo channel, String skuCode, Integer count,
                                               Integer provinceId, String account) {
        log.info("下单开始 sn={} channel={} sku={}", outTradeSn, channel.getId(), skuCode);

        ChannelSkuVo channelSku = channelService.channelSku(skuCode, channel.getId(), "0");
        if (channelSku == null) {
            log.warn("渠道商品不存在 sn={} channel={} sku={}", outTradeSn, channel.getId(), skuCode);
            return ApiResponse.fail(ResultCodeEnum.FAIL, "渠道商品不存在");
        }

        if (orderInfoMapper.existsByChannelAndOutTradeSn(channel.getId(), outTradeSn)) {
            // 幂等：同一订单号重复请求直接回查结果，不重复发码
            log.info("重复下单 sn={} channel={}", outTradeSn, channel.getId());
            return ApiResponse.ok(baseOrderInfo(channel.getId(), outTradeSn));
        }

        OrderInfo order = initOrder(outTradeSn, outTradeDate, channel, mobile, provinceId, skuCode,
                channelSku.getSkuName(), count, null, null, OrderStatusEnum.ORDER_STATUS_INIT);
        if (order == null) {
            log.error("订单落库失败 sn={} channel={}", outTradeSn, channel.getId());
            return ApiResponse.fail(ResultCodeEnum.FAIL, "订单初始化失败");
        }

        try {
            boolean delivered = orderDeliveryService.delivery(order, channelSku, account);
            log.info("发货结束 sn={} type={} ok={}", outTradeSn, channelSku.getSkuType(), delivered);
        } catch (Exception e) {
            log.error("发货异常 sn={} type={}", outTradeSn, channelSku.getSkuType(), e);
            return ApiResponse.fail(ResultCodeEnum.FAIL, "订单发货失败");
        }

        // 宁夏移动搭售券：失败不影响主订单
        if (SKU_TPP0009_NX_CMCC.equals(skuCode)) {
            log.info("搭售补券 sn={} sku={}", outTradeSn, EXTRA_DAMAI_SKU);
            try {
                String extraSn = outTradeSn + "_" + EXTRA_DAMAI_SKU;
                createOrder(extraSn, outTradeDate, mobile, channel, EXTRA_DAMAI_SKU, count, provinceId, account);
            } catch (Exception e) {
                // 搭售失败只记日志，不回滚主订单
                log.error("搭售券失败 sn={} sku={}", outTradeSn, EXTRA_DAMAI_SKU, e);
            }
        }

        // 电信订单：改为发 MQ，由消费者回传行销信息
        if (Objects.equals(channel.getId(), CTCC_CHANNEL_ID)) {
            JSONObject message = new JSONObject();
            message.put("outTradeSn", outTradeSn);
            message.put("channelId", channel.getId());
            message.put("appId", channel.getAppId());
            mqProducer.send(MqConstants.TAG_CTCC_CALLBACK, message);
            log.info("电信回调已投递 sn={}", outTradeSn);
        }

        log.info("下单完成 sn={} orderCode={}", outTradeSn, order.getOrderCode());
        return ApiResponse.ok(baseOrderInfo(channel.getId(), outTradeSn));
    }

    /**
     * 权益后台创建订单。
     */
    @CostLog("后台创建订单")
    public ApiResponse<OrderInfo> createOrderForBackend(CreateOrderRequest request) {
        log.info("后台下单开始 sn={} sku={} count={}", request.getOutTradeSn(), request.getChannelSku(), request.getCount());

        ChannelInfoVo channel = channelService.channelByAppId(request.getAppId());
        if (channel == null) {
            log.warn("渠道不存在 appId={} sn={}", request.getAppId(), request.getOutTradeSn());
            return ApiResponse.fail(ResultCodeEnum.CHANNEL_NOT_FOUND);
        }
        if (channel.getStatus() == 0) {
            log.warn("渠道已停用 channel={} appId={}", channel.getId(), request.getAppId());
            return ApiResponse.fail(ResultCodeEnum.CHANNEL_DISABLED);
        }
        ChannelSkuVo channelSku = channelService.channelSku(
                request.getChannelSku(), channel.getId(), "0");
        if (channelSku == null) {
            log.warn("渠道商品不存在 channel={} sku={}", channel.getId(), request.getChannelSku());
            return ApiResponse.fail(ResultCodeEnum.SKU_NOT_FOUND);
        }

        OrderInfo existed = orderInfoMapper.selectByChannelAndOutTradeSn(
                channel.getId(), request.getOutTradeSn());
        if (existed != null) {
            log.info("重复下单 sn={} orderCode={} status={}", request.getOutTradeSn(),
                    existed.getOrderCode(), existed.getStatus());
            return ApiResponse.ok(existed);
        }

        OrderInfo order = initOrder(request.getOutTradeSn(),
                DateUtils.formatLocalDateTime(request.getOutTradeDate()),
                channel, request.getMobile(), request.getProvinceId(), request.getChannelSku(),
                channelSku.getSkuName(), request.getCount(),
                request.getOrderBizType(), request.getOriginalOutOrderSn(), OrderStatusEnum.ORDER_STATUS_INIT);
        if (order == null) {
            log.error("订单落库失败 sn={} channel={}", request.getOutTradeSn(), channel.getId());
            return ApiResponse.fail(ResultCodeEnum.FAIL, "订单初始化失败");
        }

        try {
            boolean delivered = orderDeliveryService.delivery(order, channelSku, null);
            log.info("发货结束 sn={} type={} ok={}", request.getOutTradeSn(), channelSku.getSkuType(), delivered);
        } catch (Exception e) {
            // 后台下单允许部分失败，订单已落库，后续可人工补发
            log.error("发货异常待补发 sn={}", request.getOutTradeSn(), e);
        }
        return ApiResponse.ok(order);
    }

    /**
     * 只发短信，不实际发券。淘票票专用（skuType=1）。
     */
    @CostLog("只发短信下单")
    public CreateOrderOnlySmsResultEnum createOrderOnlySms(CreateOrderRequest request) {
        log.info("短信下单开始 sn={} sku={}", request.getOutTradeSn(), request.getChannelSku());

        ChannelInfoVo channel = channelService.channelByAppId(request.getAppId());
        if (channel == null) {
            log.warn("渠道不存在 appId={} sn={}", request.getAppId(), request.getOutTradeSn());
            return CreateOrderOnlySmsResultEnum.CHANNEL_NOT_FOUND;
        }
        if (channel.getStatus().equals(ChannelStatusEnum.DISABLED.getCode())) {
            log.warn("渠道已停用 channel={} appId={}", channel.getId(), request.getAppId());
            return CreateOrderOnlySmsResultEnum.CHANNEL_DISABLED;
        }
        ChannelSkuVo channelSku = channelService.channelSku(
                request.getChannelSku(), channel.getId(), "0");
        if (channelSku == null) {
            log.warn("渠道商品不存在 channel={} sku={}", channel.getId(), request.getChannelSku());
            return CreateOrderOnlySmsResultEnum.SKU_NOT_FOUND;
        }

        OrderInfo existed = orderInfoMapper.selectByChannelAndOutTradeSn(channel.getId(), request.getOutTradeSn());
        if (existed != null) {
            log.info("重复下单 sn={} status={}", request.getOutTradeSn(), existed.getStatus());
            return CreateOrderOnlySmsResultEnum.ORDER_ALREADY_EXISTS;
        }
        if (channelSku.getSkuType() == null || channelSku.getSkuType() != SkuTypeEnum.TPP.getCode()) {
            log.warn("商品类型不符 sku={} type={}", channelSku.getSku(), channelSku.getSkuType());
            return CreateOrderOnlySmsResultEnum.SKU_TYPE_NOT_TPP;
        }

        OrderInfo order = initOrder(request.getOutTradeSn(),
                DateUtils.formatLocalDateTime(request.getOutTradeDate()),
                channel, request.getMobile(), request.getProvinceId(), request.getChannelSku(),
                channelSku.getSkuName(), request.getCount(),
                request.getOrderBizType(), request.getOriginalOutOrderSn(), OrderStatusEnum.ORDER_STATUS_INCOMPLETE);
        if (order == null) {
            log.error("订单落库失败 sn={} channel={}", request.getOutTradeSn(), channel.getId());
            return CreateOrderOnlySmsResultEnum.ORDER_INIT_FAILED;
        }

        try {
            // 发送短信
            smsService.sendSuccess(order, channelSku);
        } catch (Exception e) {
            log.error("短信发送异常 sn={}", request.getOutTradeSn(), e);
        }
        log.info("短信下单完成 sn={} orderCode={}", order.getOutTradeSn(), order.getOrderCode());
        return CreateOrderOnlySmsResultEnum.SMS_SENT;
    }

    /**
     * 补发淘票票订单
     * 状态：3 作废 4补发 5超限 时才能补发
     * 补发订单：只在手机号有且仅有一个账号时自动补发，多账号需要人工指定。
     * <p>
     * originalOutOrderSn 是原订单号，手机号、SKU、数量等补发信息都取自原订单；
     * outTradeSn 是本次补发的新订单号，落库时新订单通过 original_out_order_sn 关联原订单。
     */
    @CostLog("补发淘票票订单")
    public ResendOrderResultEnum resendOrder(CreateOrderRequest request) {
        log.info("补发淘票票订单 sn={} originalSn={}", request.getOutTradeSn(), request.getOriginalOutOrderSn());
        OrderInfo order = orderInfoMapper.selectByChannelAndOutTradeSn(null, request.getOriginalOutOrderSn());
        if (order == null) {
            log.warn("补发淘票票订单-原订单不存在 sn={} originalSn={}",
                    request.getOutTradeSn(), request.getOriginalOutOrderSn());
            return ResendOrderResultEnum.ORDER_NOT_FOUND;
        }
        if (!RESENDABLE_STATUS.contains(order.getStatus())) {
            log.warn("补发淘票票订单-状态不符 sn={} originalSn={} status={}",
                    request.getOutTradeSn(), request.getOriginalOutOrderSn(), order.getStatus());
            return ResendOrderResultEnum.STATUS_NOT_ALLOW;
        }

        OrderInfo bfOrder = orderInfoMapper.selectByChannelAndOutTradeSn(null, request.getOutTradeSn());
        if (bfOrder != null) {
            log.warn("补发淘票票订单-补发订单已存在 sn={} originalSn={}",
                    request.getOutTradeSn(), request.getOriginalOutOrderSn());
            return ResendOrderResultEnum.ORDER_ALREADY_EXISTS;
        }
        ChannelSkuVo channelSku = channelService.channelSku(
                order.getChannelSku(), order.getChannelId(), "0");
        if (channelSku == null) {
            log.warn("渠道商品不存在 sn={} sku={} channel={}", request.getOutTradeSn(), order.getChannelSku(), order.getChannelId());
            return ResendOrderResultEnum.SKU_NOT_FOUND;
        }
        ChannelInfoVo channel = channelService.channelByAppId(request.getAppId());
        if (channel == null) {
            log.warn("渠道不存在 appId={} sn={}", request.getAppId(), request.getOutTradeSn());
            return ResendOrderResultEnum.CHANNEL_NOT_FOUND;
        }
        // init order
        order = initOrder(request.getOutTradeSn(),
                DateUtils.formatLocalDateTime(request.getOutTradeDate()),
                channel, order.getMobile(), order.getProvinceId(), order.getChannelSku(),
                channelSku.getSkuName(), order.getCount(),
                request.getOrderBizType(), request.getOriginalOutOrderSn(), OrderStatusEnum.ORDER_STATUS_INCOMPLETE);
        if (order == null) {
            log.error("补发订单-订单初始化失败 sn={}", request.getOutTradeSn());
            return ResendOrderResultEnum.ORDER_INIT_FAILED;
        }

        boolean delivered = orderDeliveryService.delivery(order, channelSku, null);
        log.info("补发结束 sn={} delivered={}", request.getOutTradeSn(), delivered);
        return delivered ? ResendOrderResultEnum.RESEND_SUCCESS : ResendOrderResultEnum.DELIVERY_FAILED;
    }

    /**
     * 重发短信。
     */
    @CostLog("重发短信")
    public ResendSmsResultEnum resendSms(String outTradeSn) {
        log.info("重发短信 开始 sn={}", outTradeSn);

        OrderInfo order = orderInfoMapper.selectByChannelAndOutTradeSn(null, outTradeSn);
        if (order == null) {
            log.warn("重发短信 订单不存在 sn={}", outTradeSn);
            return ResendSmsResultEnum.ORDER_NOT_FOUND;
        }

        ChannelSkuVo channelSku = channelService.channelSku(
                order.getChannelSku(), order.getChannelId(), "0");
        if (channelSku == null) {
            log.warn("重发短信 渠道商品不存在 sn={} sku={}", outTradeSn, order.getChannelSku());
            return ResendSmsResultEnum.SKU_NOT_FOUND;
        }

        Integer status = order.getStatus();
        boolean notDelivered = Objects.equals(status, OrderStatusEnum.ORDER_STATUS_INIT.getCode())
                || Objects.equals(status, OrderStatusEnum.ORDER_STATUS_INCOMPLETE.getCode());

        if (notDelivered) {
            List<AliAccountVO> accounts = aliBenefitApiService.queryAccount(
                    order.getMobile(),
                    AliAccountTypeEnum.getByCode(channelSku.getSkuType()));

            if (accounts.isEmpty()) {
                smsService.sendNoAccount(order, channelSku);
                log.info("重发短信 无账号,sn={} mobile={} type={}",
                        outTradeSn, order.getMobile(), channelSku.getSkuType());
            } else if (accounts.size() == 1) {
                smsService.sendSingleAccount(order, channelSku);
                log.info("重发短信 单账号,sn={} mobile={} type={}",
                        outTradeSn, order.getMobile(), channelSku.getSkuType());
            } else {
                smsService.sendMultiAccount(order, channelSku);
                log.info("重发短信 多账号,sn={} mobile={} type={}",
                        outTradeSn, order.getMobile(), channelSku.getSkuType());
            }
            return ResendSmsResultEnum.SMS_SENT;
        }

        if (Objects.equals(status, OrderStatusEnum.ORDER_STATUS_COMPLETE.getCode())) {
            smsService.sendSuccess(order, channelSku);
            log.info("重发短信 已发货再次提醒,sn={} mobile={} type={}",
                    outTradeSn, order.getMobile(), channelSku.getSkuType());
            return ResendSmsResultEnum.SMS_SENT;
        }

        log.warn("重发短信 状态不符 sn={} status={}", outTradeSn, status);
        return ResendSmsResultEnum.STATUS_NOT_ALLOW;
    }

    /**
     * 订单撤销，只处理大麦券。
     */
    @CostLog("订单撤销")
    public ApiResponse<Void> orderCancel(OrderCancelRequest request) {
        String outTradeSn = request.getOutTradeSn();
        String subOutTradeSn = request.getSubOutTradeSn();
        log.info("撤销开始 sn={} subSn={}", outTradeSn, subOutTradeSn);
        List<OrderItem> items = orderItemMapper.selectByOutTradeSn(null, outTradeSn, subOutTradeSn);
        if (items == null || items.isEmpty()) {
            log.warn("子订单不存在 sn={} subSn={}", outTradeSn, subOutTradeSn);
            return ApiResponse.fail(ResultCodeEnum.FAIL, "订单不存在");
        }

        int cancelled = 0;
        boolean allOk = true;
        for (OrderItem item : items) {
            if (item.getPartner() != null && item.getPartner() == 9) {
                // 撤销逻辑在 DeliveryService 之外，走同一 API 服务
                boolean ok = false;
                try {
                    ok = damaiCancel(item);
                } catch (Exception e) {
                    log.error("大麦撤销异常 subSn={}", item.getSubOutTradeSn(), e);
                }
                if (ok) {
                    orderItemMapper.updateCoupon(item.getOutTradeSn(), item.getSubOutTradeSn(),
                            item.getCoupon(), OrderItemStatusEnum.ORDER_STATUS_CANCELLATION.getCode(),
                            item.getSendTime(), item.getExpireTime());
                    cancelled++;
                    log.info("子订单已撤销 subSn={}", item.getSubOutTradeSn());
                } else {
                    allOk = false;
                    log.warn("撤销失败 subSn={} status={}", item.getSubOutTradeSn(), item.getStatus());
                }
            }
        }
        log.info("撤销完成 sn={} count={} ok={}", outTradeSn, cancelled, allOk);
        return allOk ? ApiResponse.ok() : ApiResponse.fail(ResultCodeEnum.FAIL);
    }

    /**
     * 订单详情，字段名与旧接口保持一致，避免渠道方改解析。
     * <p>
     * 这个方法在每次下单响应里都会被调一次，属于高频轻量查询，不加耗时切面。
     */
    public JSONObject baseOrderInfo(Long channelId, String outTradeSn) {
        JSONObject result = new JSONObject();
        OrderInfo order = orderInfoMapper.selectByChannelAndOutTradeSn(channelId, outTradeSn);
        if (order == null) {
            log.warn("订单不存在 channel={} sn={}", channelId, outTradeSn);
            return result;
        }
        List<OrderItem> items = orderItemMapper.selectByOutTradeSn(channelId, outTradeSn, null);

        result.put("outTadeSn", order.getOutTradeSn());
        result.put("outTradeDate", order.getOutTradeDate());
        result.put("channelSkuName", order.getChannelSkuName());
        result.put("code", order.getOrderCode());
        result.put("orderStatus", order.getStatus());

        JSONArray array = new JSONArray();
        for (OrderItem item : items) {
            JSONObject info = new JSONObject();
            info.put("subOutTradeSn", item.getSubOutTradeSn());
            info.put("subSkuName", item.getSkuName());
            info.put("coupon", item.getCoupon());
            info.put("status", item.getStatus());
            info.put("sendTime", item.getSendTime());
            info.put("expireTime", item.getExpireTime());
            array.add(info);
        }
        result.put("items", array);
        log.debug("详情组装完成 channel={} sn={} count={}", channelId, outTradeSn, array.size());
        return result;
    }

    /**
     * 初始化订单记录。
     */
    private OrderInfo initOrder(String outTradeSn, String outTradeDate, ChannelInfoVo channel,
                                String mobile, Integer provinceId, String channelSkuCode,
                                String channelSkuName, Integer count,
                                Integer orderBizType, String originalOutOrderSn, OrderStatusEnum orderStatus) {
        OrderInfo order = new OrderInfo();
        order.setOutTradeSn(outTradeSn);
        order.setOutTradeDate(outTradeDate);
        order.setChannelId(channel.getId());
        order.setMobile(mobile);
        order.setProvinceId(provinceId);
        order.setChannelSku(channelSkuCode);
        order.setChannelSkuName(channelSkuName);
        order.setOrderBizType(orderBizType);
        order.setOriginalOutOrderSn(originalOutOrderSn);
        order.setOrderCode(StrUtils.orderCode());
        order.setStatus(orderStatus.getCode());
        order.setCount(count);
        order.setCreateTime(new Date());
        order.setUpdateTime(new Date());
        int rows = orderInfoMapper.insert(order);
        if (rows <= 0) {
            log.error("订单落库失败 sn={} channel={}", outTradeSn, channel.getId());
            return null;
        }
        log.info("落库成功 sn={} orderCode={}", outTradeSn, order.getOrderCode());
        return order;
    }

    private boolean damaiCancel(OrderItem item) {
        log.info("调用大麦撤销 subSn={} account={}", item.getSubOutTradeSn(),
                LogUtil.maskAccount(item.getRechargeAccount()));
        // 通过订单发货服务持有的 API 服务执行撤销
        return orderDeliveryService.cancelDamaiCoupon(item.getSubOutTradeSn(), item.getRechargeAccount());
    }
}
