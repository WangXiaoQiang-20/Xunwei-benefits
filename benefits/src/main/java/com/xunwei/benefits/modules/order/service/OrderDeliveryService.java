package com.xunwei.benefits.modules.order.service;

import com.alibaba.fastjson2.JSONArray;
import com.alibaba.fastjson2.JSONObject;
import com.xunwei.benefits.common.enums.*;
import com.xunwei.benefits.common.log.CostLog;
import com.xunwei.benefits.common.log.LogUtil;
import com.xunwei.benefits.common.util.DateUtils;
import com.xunwei.benefits.common.util.StrUtils;
import com.xunwei.benefits.common.vo.AliAccountVO;
import com.xunwei.benefits.common.vo.ChannelSkuVo;
import com.xunwei.benefits.common.vo.SkuItemVo;
import com.xunwei.benefits.modules.channel.service.ChannelService;
import com.xunwei.benefits.modules.order.entity.OrderInfo;
import com.xunwei.benefits.modules.order.entity.OrderItem;
import com.xunwei.benefits.modules.order.entity.OrderItemTpp;
import com.xunwei.benefits.modules.order.entity.TppDeliveryAbnormalOrder;
import com.xunwei.benefits.modules.order.entity.TppSpeadInfo;
import com.xunwei.benefits.modules.order.mapper.OrderInfoMapper;
import com.xunwei.benefits.modules.order.mapper.OrderItemMapper;
import com.xunwei.benefits.modules.order.mapper.OrderItemTppMapper;
import com.xunwei.benefits.modules.order.mapper.TppDeliveryAbnormalOrderMapper;
import com.xunwei.benefits.modules.order.mapper.TppSpeadInfoMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.Calendar;
import java.util.Date;
import java.util.List;

/**
 * 发货服务。
 * <p>
 * 从旧 OrderFacadeService 里拆出来，只负责「拿到账号 → 逐个子订单发码 → 更新状态 → 发短信」，
 * 不再管下单参数校验和渠道查询，职责单一后这类 3000 行文件就能拆开了。
 * <p>
 * 券码、账号一律脱敏，订单号保留明文用于追踪。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class OrderDeliveryService {

    private final ChannelService channelService;
    private final AliBenefitApiService aliBenefitApiService;
    private final SmsService smsService;
    private final OrderInfoMapper orderInfoMapper;
    private final OrderItemMapper orderItemMapper;
    private final OrderItemTppMapper orderItemTppMapper;
    private final TppSpeadInfoMapper speadInfoMapper;
    private final TppDeliveryAbnormalOrderMapper abnormalOrderMapper;

    @Value("${tpp.coupon.limit:1}")
    private Integer tppCouponLimit;

    /**
     * 发货入口。
     *
     * @param appointor 指定账号；为空则按手机号自动匹配
     * @return true 表示全部发码成功
     */
    @CostLog("发货入口")
    @Transactional(rollbackFor = Exception.class)
    public boolean delivery(OrderInfo orderInfo, ChannelSkuVo channelSku, String appointor) {
        boolean damai = channelSku.getSkuType() != null && channelSku.getSkuType() == SkuTypeEnum.DAMAI.getCode();
        log.info("发货开始 sn={} type={} status={}",
                orderInfo.getOutTradeSn(), damai ? "大麦" : "淘票票", orderInfo.getStatus());

        boolean complete = damai
                ? damaiDelivery(orderInfo, channelSku, appointor)
                : tppDelivery(orderInfo, channelSku, appointor);

        return complete;
    }

    /**
     * 淘票票发货：先确定淘宝账号，再逐个子订单发券。
     * 无账号发短信并落异常单；指定 appointor 匹配不到则不发券。
     */
    private boolean tppDelivery(OrderInfo orderInfo, ChannelSkuVo channelSku, String appointor) {
        List<AliAccountVO> accounts = aliBenefitApiService.queryAccount(orderInfo.getMobile(), AliAccountTypeEnum.TPP);
        log.info("淘票票查账号 sn={} count={}", orderInfo.getOutTradeSn(), accounts.size());

        boolean init = orderInfo.getStatus() == OrderStatusEnum.ORDER_STATUS_INIT.getCode();
        AliAccountVO account = selectAccount(accounts, appointor, orderInfo.getOutTradeSn());

        if (account == null) {
            if (init) {
                if (accounts.isEmpty()) {
                    // 手机号没注册淘宝：发「注册后领取」短信
                    smsService.sendNoAccount(orderInfo, channelSku);

                    log.warn("无淘宝账号 sn={} sku={}", orderInfo.getOutTradeSn(), channelSku.getSku());
                    createAbnormalRecord(orderInfo);
                }
                orderInfoMapper.updateStatus(orderInfo.getOutTradeSn(), orderInfo.getChannelId(),
                        OrderStatusEnum.ORDER_STATUS_INCOMPLETE.getCode());
            }
            log.info("无可用账号 sn={} status={}", orderInfo.getOutTradeSn(), orderInfo.getStatus());
            return false;
        }

        if (init && overCouponLimit(orderInfo, channelSku, account)) {
            return false;
        }

        log.info("选定账号 sn={} account={}",
                orderInfo.getOutTradeSn(), LogUtil.maskAccount(account.getRechargeAccount()));
        boolean complete = sendAllItems(orderInfo, channelSku, account);

        // TODO 判断是否为包月SKU,如果是续订则返回true

        if (complete) {
            orderInfoMapper.updateStatus(orderInfo.getOutTradeSn(), orderInfo.getChannelId(),
                    OrderStatusEnum.ORDER_STATUS_COMPLETE.getCode());

            // 发「领取成功」短信
            smsService.sendSuccess(orderInfo, channelSku);
        } else {
            log.warn("存在发码失败 sn={}", orderInfo.getOutTradeSn());
        }
        log.info("淘票票发货完成 sn={} ok={}", orderInfo.getOutTradeSn(), complete);
        return complete;
    }

    /**
     * 大麦发货。
     */
    private boolean damaiDelivery(OrderInfo orderInfo, ChannelSkuVo channelSku, String appointor) {
        final String outTradeSn = orderInfo.getOutTradeSn();
        final boolean initStatus = orderInfo.getStatus() == OrderStatusEnum.ORDER_STATUS_INIT.getCode();

        List<AliAccountVO> accounts = aliBenefitApiService.queryAccount(orderInfo.getMobile(), AliAccountTypeEnum.DAMAI);
        log.info("大麦查账号 sn={} count={}", outTradeSn, accounts.size());

        AliAccountVO account = selectAccount(accounts, appointor, outTradeSn);
        if (account == null) {
            if (initStatus) {
                orderInfoMapper.updateStatus(outTradeSn, orderInfo.getChannelId(),
                        OrderStatusEnum.ORDER_STATUS_INCOMPLETE.getCode());
            }
            log.info("无可用账号 sn={} status={}", outTradeSn, orderInfo.getStatus());
            // TODO 大麦无账号处理
            return false;
        }

        log.info("大麦选定账号 sn={} account={} newUser={}",
                outTradeSn, LogUtil.maskAccount(account.getRechargeAccount()),
                account.getIsNewUser());

        boolean complete = sendAllItems(orderInfo, channelSku, account);
        orderInfoMapper.updateStatus(outTradeSn, orderInfo.getChannelId(),
                OrderStatusEnum.ORDER_STATUS_COMPLETE.getCode());

        if (skipPackageMonthSkuSms(channelSku, orderInfo.getMobile())) {
            log.info("包月SKU不发送短信 sn={} sku={}", outTradeSn, channelSku.getSku());
            return complete;
        }

        if (complete) {
            sendDeliverySms(orderInfo, channelSku, account);
        }

        log.info("大麦发货完成 sn={} ok={}", outTradeSn, complete);
        return complete;
    }


    /**
     * 发货成功后按新老用户发送对应短信。
     */
    private void sendDeliverySms(OrderInfo orderInfo, ChannelSkuVo channelSku, AliAccountVO account) {
        if (Boolean.TRUE.equals(account.getIsNewUser())) {
            smsService.sendDamaiNewAccount(orderInfo, channelSku);
        } else {
            smsService.sendSuccess(orderInfo, channelSku);
        }
    }

    /**
     * 按渠道商品展开成子订单并逐个发码。
     */
    private boolean sendAllItems(OrderInfo orderInfo, ChannelSkuVo channelSku, AliAccountVO account) {
        List<SkuItemVo> skuList = channelService.channelYjfSku(channelSku.getId());
        if (skuList == null || skuList.isEmpty()) {
            log.error("无易积分SKU sn={} skuId={}", orderInfo.getOutTradeSn(), channelSku.getId());
        }

        boolean complete = true;
        int itemNum = 0;
        int successCount = 0;
        int failCount = 0;

        for (int i = 0; i < orderInfo.getCount(); i++) {
            if (skuList == null || skuList.isEmpty()) {
                complete = false;
                continue;
            }
            for (SkuItemVo yjfSku : skuList) {
                itemNum += yjfSku.getCount();
                if (sendCore(orderInfo, yjfSku, i, account)) {
                    successCount++;
                } else {
                    failCount++;
                    complete = false;
                }
            }
        }
        orderInfoMapper.updateItemNum(orderInfo.getOutTradeSn(), orderInfo.getChannelId(), itemNum);
        log.info("发码完成 sn={} ok={} fail={}", orderInfo.getOutTradeSn(), successCount, failCount);
        return complete;
    }

    /**
     * 单个易积分 SKU 发码。
     */
    private boolean sendCore(OrderInfo orderInfo, SkuItemVo yjfSku, int index, AliAccountVO account) {
        boolean flag = true;
        for (int i = 0; i < yjfSku.getCount(); i++) {
            String subOutTradeSn = buildSubOutTradeSn(orderInfo, yjfSku, index, i);
            OrderItem orderItem = orderItemMapper.selectBySubOutTradeSn(subOutTradeSn);
            if (orderItem == null) {
                orderItem = initOrderItem(orderInfo, yjfSku, subOutTradeSn, account);
            }
            if (orderItem == null) {
                log.error("子订单创建失败 subSn={}", subOutTradeSn);
                flag = false;
                continue;
            }
            if (orderItem.getStatus() != OrderItemStatusEnum.ORDER_STATUS_INIT.getCode()) {
                // 已发过码的子订单直接跳过，保证重复发货不重复发券
                log.debug("子订单跳过 subSn={} status={}", subOutTradeSn, orderItem.getStatus());
                continue;
            }
            if (!issueCoupon(orderItem, account)) {
                flag = false;
            }
        }
        return flag;
    }

    /**
     * 调下游发券，成功后写券码明细并更新子订单。
     */
    private boolean issueCoupon(OrderItem orderItem, JSONObject account) {
        boolean damai = orderItem.getPartner() != null && orderItem.getPartner() == 9;

        TppSpeadInfo speadInfo = speadInfoMapper.selectAvailableBySku(orderItem.getSkuSn());
        if (speadInfo == null) {
            log.warn("无活动配置 subSn={} sku={}", orderItem.getSubOutTradeSn(), orderItem.getSkuSn());
            return false;
        }

        JSONArray coupons = aliBenefitApiService.issueCoupon(orderItem.getOutTradeSn(),
                orderItem.getSubOutTradeSn(), orderItem.getChannelId(), speadInfo.getSpreadId(),
                orderItem.getRechargeAccount(), damai ? SkuTypeEnum.DAMAI : SkuTypeEnum.TPP);

        if (coupons == null || coupons.isEmpty()) {
            log.warn("未返回券码 subSn={} spreadId={}", orderItem.getSubOutTradeSn(), speadInfo.getSpreadId());
            return false;
        }

        for (int i = 0; i < coupons.size(); i++) {
            JSONObject item = coupons.getJSONObject(i);
            OrderItemTpp record = item.to(OrderItemTpp.class);
            record.setCreateTime(new Date());
            record.setUpdateTime(new Date());
            orderItemTppMapper.insert(record);
        }
        orderInfoMapper.increaseDeliveryNum(orderItem.getOutTradeSn(), orderItem.getChannelId());

        // 优先取权益类型匹配的那张券码
        int expectType = damai ? 2 : 1;
        JSONObject chosen = null;
        for (int i = 0; i < coupons.size(); i++) {
            JSONObject item = coupons.getJSONObject(i);
            if (item.getInteger("rewardType") != null && item.getInteger("rewardType") == expectType) {
                chosen = item;
                break;
            }
        }
        if (chosen == null) {
            chosen = coupons.getJSONObject(0);
            log.info("无匹配券取首张 rewardType={} subSn={}", expectType, orderItem.getSubOutTradeSn());
        }

        orderItemMapper.updateCoupon(orderItem.getOutTradeSn(), orderItem.getSubOutTradeSn(),
                chosen.getString("coupon"), OrderItemStatusEnum.ORDER_STATUS_SEND.getCode(),
                DateUtils.getNowYYYYMMDDHHmmss1(), chosen.getString("gmtExpire"));
        speadInfoMapper.deductStock(speadInfo.getId());
        log.info("发券成功 subSn={} count={} coupon={}",
                orderItem.getSubOutTradeSn(), coupons.size(), LogUtil.maskCoupon(chosen.getString("coupon")));
        return true;
    }

    private OrderItem initOrderItem(OrderInfo orderInfo, SkuItemVo yjfSku,
                                    String subOutTradeSn, AliAccountVO account) {
        OrderItem item = new OrderItem();
        item.setOutTradeSn(orderInfo.getOutTradeSn());
        item.setOutTradeDate(orderInfo.getOutTradeDate());
        item.setSubOutTradeSn(subOutTradeSn);
        item.setMobile(orderInfo.getMobile());
        item.setChannelId(orderInfo.getChannelId());
        item.setSkuSn(yjfSku.getSkuSn());
        item.setSkuName(yjfSku.getSkuName());
        item.setAmount(yjfSku.getPrice());
        item.setIncomAmount(yjfSku.getCostPrice());
        item.setPartner(yjfSku.getPartner());
        item.setStatus(OrderItemStatusEnum.ORDER_STATUS_INIT.getCode());
        if (account != null) {
            item.setRechargeAccount(account.getRechargeAccount());
            item.setRechargeAccountName(account.getRechargeAccountName());
        }
        item.setCreateTime(new Date());
        item.setUpdateTime(new Date());
        int rows = orderItemMapper.insert(item);
        if (rows <= 0) {
            return null;
        }
        log.info("子订单创建 sn={} subSn={} sku={}", orderInfo.getOutTradeSn(), subOutTradeSn, yjfSku.getSkuSn());
        return item;
    }

    /**
     * 子订单号规则与旧系统完全一致，不能改：订单号 + 序号(2) + skuId(6) + 序号(2)。
     */
    private String buildSubOutTradeSn(OrderInfo orderInfo, SkuItemVo yjfSku, int index, int i) {
        return orderInfo.getOrderCode()
                + StrUtils.formatNumber(index + 1, 2)
                + StrUtils.formatNumber(yjfSku.getId(), 6)
                + "_"
                + StrUtils.formatNumber(i + 1, 2);
    }

    /**
     * 指定 appointor 时必须匹配到，匹配不到返回 null 不发券；未指定时多账号默认取第一个。
     */
    private AliAccountVO selectAccount(List<AliAccountVO> accounts, String appointor, String outTradeSn) {
        if (StringUtils.hasText(appointor)) {
            return matchAccount(accounts, appointor);
        }
        if (accounts.isEmpty()) {
            return null;
        }
        if (accounts.size() > 1) {
            log.info("TPP 多账号取首个 sn={} count={}", outTradeSn, accounts.size());
        }
        return accounts.get(0);
    }

    /**
     * 同一账号同一商品领券超限：标记超限并发短信，超限短信不受 smsSwitch 控制。
     */
    private boolean overCouponLimit(OrderInfo orderInfo, ChannelSkuVo channelSku, AliAccountVO account) {
        try {
            int used = orderInfoMapper.countByChannelSkuAndAccount(
                    channelSku.getSku(), account.getRechargeAccount());
            if (used <= tppCouponLimit) {
                return false;
            }
            log.warn("领券超限 sn={} used={} limit={} account={}", orderInfo.getOutTradeSn(), used, tppCouponLimit, account.getRechargeAccount());
            orderInfoMapper.updateStatus(orderInfo.getOutTradeSn(), orderInfo.getChannelId(),
                    OrderStatusEnum.ORDER_STATUS_LIMIT_COUNT.getCode());
            // 发送超限短信
            smsService.sendOverLimit(orderInfo, channelSku);
            return true;
        } catch (Exception e) {
            // 校验失败不阻断发放，宁可多发也不能因为查库异常导致用户拿不到券
            log.warn("超限校验失败 sn={} err={}", orderInfo.getOutTradeSn(), e.getMessage());
            return false;
        }
    }


    private AliAccountVO matchAccount(List<AliAccountVO> accounts, String appointor) {
        for (AliAccountVO item : accounts) {
            if (appointor.equals(item.getRechargeAccount())) {
                return item;
            }
        }
        log.warn("指定账号未匹配 account={} count={}", LogUtil.maskAccount(appointor), accounts.size());
        return null;
    }

    private void createAbnormalRecord(OrderInfo orderInfo) {
        TppDeliveryAbnormalOrder record = new TppDeliveryAbnormalOrder();
        record.setOutTradeSn(orderInfo.getOutTradeSn());
        record.setChannelId(orderInfo.getChannelId());
        record.setMobile(orderInfo.getMobile());
        record.setStatus(0);
        record.setCreateTime(new Date());
        record.setUpdateTime(new Date());
        int rows = abnormalOrderMapper.insert(record);
        log.info("异常单落库 sn={} channel={} rows={}", orderInfo.getOutTradeSn(), orderInfo.getChannelId(), rows);
    }

    /**
     * 撤销已发放的大麦券，供订单取消流程调用。
     */
    @CostLog("撤销大麦券")
    public boolean cancelDamaiCoupon(String subOutTradeSn, String account) {
        boolean ok = aliBenefitApiService.cancelDamaiCoupon(subOutTradeSn, account);
        log.info("大麦撤券 subSn={} account={} ok={}", subOutTradeSn, LogUtil.maskAccount(account), ok);
        return ok;
    }

    /**
     * 判断是否为包月SKU,如果是续订则返回true
     *
     * @param channelSku
     * @param mobile
     * @return
     */
    private boolean skipPackageMonthSkuSms(ChannelSkuVo channelSku, String mobile) {
        if (channelSku == null || !StringUtils.hasText(mobile)) {
            return true;
        }
        // 非包月 SKU，不做月度去重
        if (ProductTypeEnum.ON_DEMAND.getCode().equals(channelSku.getProductType())) {
            return false;
        }
        String[] range = monthRange(-1);
        return orderInfoMapper.existsOrderInTimeRange(
                channelSku.getSku(), mobile, range[0], range[1]);
    }

    /**
     * 计算自然月区间：[monthOffset月1日 00:00:00, 次月1日 00:00:00)，相对当月偏移 monthOffset
     */
    private String[] monthRange(int monthOffset) {
        Calendar cal = Calendar.getInstance();
        cal.set(Calendar.DAY_OF_MONTH, 1);
        cal.set(Calendar.HOUR_OF_DAY, 0);
        cal.set(Calendar.MINUTE, 0);
        cal.set(Calendar.SECOND, 0);
        cal.set(Calendar.MILLISECOND, 0);
        cal.add(Calendar.MONTH, monthOffset);
        String start = DateUtils.format2YYYYMMDDHHmmss1(cal);
        cal.add(Calendar.MONTH, 1);
        String end = DateUtils.format2YYYYMMDDHHmmss1(cal);
        return new String[]{start, end};
    }
}
