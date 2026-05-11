package com.warehouse.module.agent.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.warehouse.module.agent.entity.UserAgentBind;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Select;

@Mapper
public interface UserAgentBindMapper extends BaseMapper<UserAgentBind> {

    @Select("SELECT * FROM user_agent_bind WHERE user_id = #{userId} LIMIT 1")
    UserAgentBind findByUserId(Long userId);

    @Select("SELECT COUNT(*) FROM user_agent_bind WHERE agent_id = #{agentId}")
    Long countByAgentId(Long agentId);
}
