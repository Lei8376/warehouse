package com.warehouse.module.channel.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.warehouse.module.channel.entity.ChannelPriceRule;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.math.BigDecimal;
import java.util.List;

@Mapper
public interface ChannelPriceRuleMapper extends BaseMapper<ChannelPriceRule> {

    @Select("SELECT * FROM channel_price_rule WHERE channel_id = #{channelId} ORDER BY min_weight ASC")
    List<ChannelPriceRule> findByChannelId(@Param("channelId") Long channelId);

    /**
     * 根据渠道和计费重量查找匹配的阶梯底价规则
     */
    @Select("SELECT * FROM channel_price_rule WHERE channel_id = #{channelId} " +
            "AND min_weight <= #{weight} AND (max_weight IS NULL OR max_weight > #{weight}) " +
            "ORDER BY min_weight DESC LIMIT 1")
    ChannelPriceRule findMatchingRule(@Param("channelId") Long channelId, @Param("weight") BigDecimal weight);
}
