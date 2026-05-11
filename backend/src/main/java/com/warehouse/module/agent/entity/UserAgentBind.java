package com.warehouse.module.agent.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("user_agent_bind")
public class UserAgentBind {

    @TableId(type = IdType.AUTO)
    private Long id;
    private Long userId;
    private Long agentId;
    private LocalDateTime bindTime;
}
