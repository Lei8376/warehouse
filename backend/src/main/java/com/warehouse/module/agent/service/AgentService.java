package com.warehouse.module.agent.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.warehouse.module.agent.dto.RegisterAgentDTO;
import com.warehouse.module.agent.vo.AgentCustomerVO;
import com.warehouse.module.agent.vo.AgentVO;
import com.warehouse.module.order.vo.OrderVO;

import java.util.List;

public interface AgentService {

    /** 管理员为指定 SysUser 绑定货代身份（创建 agent 记录） */
    AgentVO createAgent(Long userId, RegisterAgentDTO dto);

    /** 查询当前货代信息 */
    AgentVO getMyProfile(Long currentUserId);

    /** 货代查询旗下所有用户（分页） */
    IPage<AgentCustomerVO> myCustomers(Long agentId, int current, int size, String keyword);

    /** 货代查询旗下用户订单（分页） */
    IPage<OrderVO> myCustomerOrders(Long agentId, int current, int size, String keyword);

    /** 管理员查询所有货代（分页） */
    IPage<AgentVO> listAgents(int current, int size, String keyword);
}
