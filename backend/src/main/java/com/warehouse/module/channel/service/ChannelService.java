package com.warehouse.module.channel.service;

import com.warehouse.module.channel.dto.AgentPriceRuleDTO;
import com.warehouse.module.channel.dto.ChannelDTO;
import com.warehouse.module.channel.dto.ChannelPriceRuleDTO;
import com.warehouse.module.channel.entity.AgentPriceRule;
import com.warehouse.module.channel.entity.ChannelPriceRule;
import com.warehouse.module.channel.entity.LogisticsChannel;

import java.util.List;

public interface ChannelService {

    List<LogisticsChannel> listActiveChannels();

    LogisticsChannel createChannel(ChannelDTO dto);

    LogisticsChannel updateChannel(Long id, ChannelDTO dto);

    void toggleChannelStatus(Long id, Integer status);

    void savePriceRules(ChannelPriceRuleDTO dto);

    List<ChannelPriceRule> getPriceRules(Long channelId);

    void saveAgentPriceRule(Long agentId, AgentPriceRuleDTO dto);

    List<AgentPriceRule> getAgentPriceRules(Long agentId);
}
