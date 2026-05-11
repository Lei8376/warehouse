package com.warehouse.module.channel.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.warehouse.module.channel.entity.AgentPriceRule;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

@Mapper
public interface AgentPriceRuleMapper extends BaseMapper<AgentPriceRule> {

    @Select("SELECT * FROM agent_price_rule WHERE agent_id = #{agentId} AND channel_id = #{channelId} LIMIT 1")
    AgentPriceRule findByAgentAndChannel(@Param("agentId") Long agentId, @Param("channelId") Long channelId);
}
