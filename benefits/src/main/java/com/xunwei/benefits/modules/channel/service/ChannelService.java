package com.xunwei.benefits.modules.channel.service;

import com.xunwei.benefits.common.log.CostLog;
import com.xunwei.benefits.common.vo.ChannelInfoVo;
import com.xunwei.benefits.common.vo.ChannelSkuVo;
import com.xunwei.benefits.common.vo.SkuItemVo;
import com.xunwei.benefits.modules.channel.mapper.ChannelMapper;
import com.xunwei.benefits.modules.product.mapper.SkuMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class ChannelService {

    private final ChannelMapper channelMapper;
    private final SkuMapper skuMapper;

    @CostLog(value = "查询渠道", slowThreshold = 800)
    public ChannelInfoVo channelByAppId(String appId) {
        ChannelInfoVo channel = channelMapper.selectByAppId(appId);
        if (channel == null) {
            log.warn("未查到渠道 appId={}", appId);
            return null;
        }
        log.info("渠道命中 appId={} channel={} status={}", appId, channel.getId(), channel.getStatus());
        return channel;
    }

    @CostLog(value = "查询渠道商品", slowThreshold = 800)
    public ChannelSkuVo channelSku(String channelItem, Long channelId, String provinceId) {
        ChannelSkuVo sku = skuMapper.selectChannelSku(channelItem, channelId);
        if (sku == null) {
            log.warn("未查到渠道商品 sku={} channel={}", channelItem, channelId);
            return null;
        }
        log.info("渠道商品命中 sku={} channel={} skuId={}", channelItem, channelId, sku.getId());
        return sku;
    }

    @CostLog(value = "查询发货SKU", slowThreshold = 800)
    public List<SkuItemVo> channelYjfSku(Long channelSkuId) {
        List<SkuItemVo> list = skuMapper.selectDeliveryItems(channelSkuId);
        log.info("发货SKU查询 channelSkuId={} 数量={}", channelSkuId, list == null ? 0 : list.size());
        return list;
    }
}
