package com.warehouse.module.channel.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.warehouse.common.BusinessException;
import com.warehouse.common.ErrorCode;
import com.warehouse.module.channel.dto.AgentPriceRuleDTO;
import com.warehouse.module.channel.dto.ChannelDTO;
import com.warehouse.module.channel.dto.ChannelPriceRuleDTO;
import com.warehouse.module.channel.entity.AgentPriceRule;
import com.warehouse.module.channel.entity.ChannelPriceRule;
import com.warehouse.module.channel.entity.LogisticsChannel;
import com.warehouse.module.channel.mapper.AgentPriceRuleMapper;
import com.warehouse.module.channel.mapper.ChannelPriceRuleMapper;
import com.warehouse.module.channel.mapper.LogisticsChannelMapper;
import com.warehouse.module.channel.service.ChannelService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class ChannelServiceImpl implements ChannelService {

    private final LogisticsChannelMapper channelMapper;
    private final ChannelPriceRuleMapper priceRuleMapper;
    private final AgentPriceRuleMapper agentPriceRuleMapper;

    @Override
    public List<LogisticsChannel> listActiveChannels() {
        return channelMapper.selectList(
                new LambdaQueryWrapper<LogisticsChannel>()
                        .eq(LogisticsChannel::getStatus, 1).eq(LogisticsChannel::getArchived, 0)
                        .orderByAsc(LogisticsChannel::getSortOrder)
        );
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public LogisticsChannel createChannel(ChannelDTO dto) {
        LogisticsChannel channel = new LogisticsChannel();
        copyDtoToEntity(dto, channel);
        channel.setStatus(1);
        channelMapper.insert(channel);
        return channel;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public LogisticsChannel updateChannel(Long id, ChannelDTO dto) {
        LogisticsChannel channel = channelMapper.selectById(id);
        if (channel == null) {
            throw new BusinessException(ErrorCode.CHANNEL_NOT_FOUND);
        }
        copyDtoToEntity(dto, channel);
        channelMapper.updateById(channel);
        return channel;
    }

    @Override
    public void toggleChannelStatus(Long id, Integer status) {
        channelMapper.update(null, new LambdaUpdateWrapper<LogisticsChannel>()
                .eq(LogisticsChannel::getId, id)
                .set(LogisticsChannel::getStatus, status));
    }

    /**
     * 全量替换渠道底价规则（先删后插）
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void savePriceRules(ChannelPriceRuleDTO dto) {
        priceRuleMapper.delete(new LambdaQueryWrapper<ChannelPriceRule>()
                .eq(ChannelPriceRule::getChannelId, dto.getChannelId()));

        if (dto.getRules() != null && !dto.getRules().isEmpty()) {
            for (ChannelPriceRuleDTO.PriceRuleItem item : dto.getRules()) {
                ChannelPriceRule rule = new ChannelPriceRule();
                rule.setChannelId(dto.getChannelId());
                rule.setMinWeight(item.getMinWeight());
                rule.setMaxWeight(item.getMaxWeight());
                rule.setFirstWeight(item.getFirstWeight());
                rule.setFirstPrice(item.getFirstPrice());
                rule.setAdditionalWeight(item.getAdditionalWeight());
                rule.setAdditionalPrice(item.getAdditionalPrice());
                priceRuleMapper.insert(rule);
            }
        }
        log.info("渠道 {} 底价规则已更新，共 {} 条", dto.getChannelId(),
                dto.getRules() == null ? 0 : dto.getRules().size());
    }

    @Override
    public List<ChannelPriceRule> getPriceRules(Long channelId) {
        return priceRuleMapper.findByChannelId(channelId);
    }

    /**
     * 货代设置加价规则（有底价保护）
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void saveAgentPriceRule(Long agentId, AgentPriceRuleDTO dto) {
        // 底价保护：加价值不能为负
        if (dto.getMarkupValue() != null && dto.getMarkupValue().compareTo(BigDecimal.ZERO) < 0) {
            throw new BusinessException(ErrorCode.AGENT_PRICE_BELOW_FLOOR);
        }
        // PERCENT模式下，加价比例不得超过500%
        if ("PERCENT".equals(dto.getMarkupType())
                && dto.getMarkupValue().compareTo(new BigDecimal("5.0")) > 0) {
            throw new BusinessException(ErrorCode.BAD_REQUEST.getCode(), "百分比加价不能超过500%");
        }

        AgentPriceRule existing = agentPriceRuleMapper.findByAgentAndChannel(agentId, dto.getChannelId());
        if (existing != null) {
            existing.setMarkupType(dto.getMarkupType());
            existing.setMarkupValue(dto.getMarkupValue());
            agentPriceRuleMapper.updateById(existing);
        } else {
            AgentPriceRule rule = new AgentPriceRule();
            rule.setAgentId(agentId);
            rule.setChannelId(dto.getChannelId());
            rule.setMarkupType(dto.getMarkupType());
            rule.setMarkupValue(dto.getMarkupValue());
            agentPriceRuleMapper.insert(rule);
        }
    }

    @Override
    public List<AgentPriceRule> getAgentPriceRules(Long agentId) {
        return agentPriceRuleMapper.selectList(
                new LambdaQueryWrapper<AgentPriceRule>().eq(AgentPriceRule::getAgentId, agentId)
        );
    }

    private void copyDtoToEntity(ChannelDTO dto, LogisticsChannel channel) {
        channel.setName(dto.getName());
        channel.setCode(dto.getCode());
        channel.setVolumeDivisor(dto.getVolumeDivisor());
        channel.setDescription(dto.getDescription());
        channel.setSortOrder(dto.getSortOrder() != null ? dto.getSortOrder() : 0);
    }
}
