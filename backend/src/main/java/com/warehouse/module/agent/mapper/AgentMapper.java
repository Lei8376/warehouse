package com.warehouse.module.agent.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.warehouse.module.agent.entity.Agent;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Select;

@Mapper
public interface AgentMapper extends BaseMapper<Agent> {

    @Select("SELECT * FROM agent WHERE user_id = #{userId} AND deleted = 0 LIMIT 1")
    Agent findByUserId(Long userId);
}
