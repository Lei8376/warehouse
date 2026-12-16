package com.warehouse.module.agent.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.warehouse.common.BusinessException;
import com.warehouse.common.ErrorCode;
import com.warehouse.module.agent.dto.RegisterAgentDTO;
import com.warehouse.module.agent.entity.Agent;
import com.warehouse.module.agent.entity.UserAgentBind;
import com.warehouse.module.agent.mapper.AgentMapper;
import com.warehouse.module.agent.mapper.UserAgentBindMapper;
import com.warehouse.module.agent.service.AgentService;
import com.warehouse.module.agent.vo.AgentCustomerVO;
import com.warehouse.module.agent.vo.AgentVO;
import com.warehouse.module.order.entity.PackOrder;
import com.warehouse.module.order.mapper.PackOrderMapper;
import com.warehouse.module.order.vo.OrderVO;
import com.warehouse.module.user.entity.SysUser;
import com.warehouse.module.user.mapper.SysUserMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class AgentServiceImpl implements AgentService {

    private final AgentMapper agentMapper;
    private final UserAgentBindMapper userAgentBindMapper;
    private final SysUserMapper sysUserMapper;
    private final PackOrderMapper packOrderMapper;

    @Override
    @Transactional
    public AgentVO createAgent(Long userId, RegisterAgentDTO dto) {
        SysUser user = sysUserMapper.selectOne(new LambdaQueryWrapper<SysUser>().eq(SysUser::getId, userId).last("FOR UPDATE"));
        if (user == null) throw new BusinessException(ErrorCode.USER_NOT_FOUND);
        if (!"USER".equals(user.getRole()) && !"AGENT".equals(user.getRole())) {
            throw new BusinessException("只有客户或货代账号可以绑定货代身份");
        }

        Agent existing = agentMapper.findByUserId(userId);
        if (existing != null) throw new BusinessException("该用户已经是货代");

        // 同步角色
        user.setRole("AGENT");
        sysUserMapper.updateById(user);

        Agent agent = new Agent();
        agent.setUserId(userId);
        agent.setCompanyName(dto.getCompanyName());
        agent.setContactName(dto.getContactName());
        agent.setContactPhone(dto.getContactPhone());
        agent.setSettlementRate(dto.getSettlementRate() != null ? dto.getSettlementRate() : BigDecimal.ONE);
        agent.setDeposit(BigDecimal.ZERO);
        agent.setStatus(1);
        agent.setRemark(dto.getRemark());
        agent.setInviteCode(UUID.randomUUID().toString().substring(0, 8).toUpperCase());
        agentMapper.insert(agent);

        return buildAgentVO(agent, user, 0L);
    }

    @Override
    public AgentVO getMyProfile(Long currentUserId) {
        Agent agent = agentMapper.findByUserId(currentUserId);
        if (agent == null) throw new BusinessException("您还没有货代账户");
        SysUser user = sysUserMapper.selectById(currentUserId);
        long cnt = userAgentBindMapper.countByAgentId(agent.getId());
        return buildAgentVO(agent, user, cnt);
    }

    @Override
    public IPage<AgentCustomerVO> myCustomers(Long agentId, int current, int size, String keyword) {
        // 查绑定关系
        LambdaQueryWrapper<UserAgentBind> bindQuery = new LambdaQueryWrapper<UserAgentBind>()
                .eq(UserAgentBind::getAgentId, agentId);
        Page<UserAgentBind> bindPage = userAgentBindMapper.selectPage(new Page<>(current, size), bindQuery);

        List<Long> userIds = bindPage.getRecords().stream()
                .map(UserAgentBind::getUserId)
                .collect(Collectors.toList());

        if (userIds.isEmpty()) {
            Page<AgentCustomerVO> empty = new Page<>(current, size);
            empty.setTotal(0);
            empty.setRecords(new ArrayList<>());
            return empty;
        }

        // 查用户
        LambdaQueryWrapper<SysUser> userQuery = new LambdaQueryWrapper<SysUser>()
                .in(SysUser::getId, userIds)
                .and(keyword != null && !keyword.isEmpty(), w ->
                        w.like(SysUser::getUsername, keyword)
                         .or().like(SysUser::getRealName, keyword)
                         .or().like(SysUser::getPhone, keyword));
        List<SysUser> users = sysUserMapper.selectList(userQuery);

        // 查订单数
        Map<Long, Long> orderCountMap = packOrderMapper.selectList(
                new LambdaQueryWrapper<PackOrder>().in(PackOrder::getUserId, userIds)
        ).stream().collect(Collectors.groupingBy(PackOrder::getUserId, Collectors.counting()));

        Map<Long, LocalDateTime> bindTimeMap = bindPage.getRecords().stream()
                .collect(Collectors.toMap(UserAgentBind::getUserId, UserAgentBind::getBindTime,
                        (a, b) -> a));

        List<AgentCustomerVO> voList = users.stream().map(u -> {
            AgentCustomerVO vo = new AgentCustomerVO();
            vo.setUserId(u.getId());
            vo.setUsername(u.getUsername());
            vo.setRealName(u.getRealName());
            vo.setPhone(u.getPhone());
            vo.setStatus(u.getStatus());
            vo.setLastLoginTime(u.getLastLoginTime());
            vo.setBindTime(bindTimeMap.get(u.getId()));
            vo.setOrderCount(orderCountMap.getOrDefault(u.getId(), 0L));
            return vo;
        }).collect(Collectors.toList());

        Page<AgentCustomerVO> resultPage = new Page<>(current, size);
        resultPage.setTotal(bindPage.getTotal());
        resultPage.setRecords(voList);
        return resultPage;
    }

    @Override
    public IPage<OrderVO> myCustomerOrders(Long agentId, int current, int size, String keyword) {
        Page<PackOrder> page = new Page<>(current, size);
        LambdaQueryWrapper<PackOrder> wrapper = new LambdaQueryWrapper<PackOrder>()
                .eq(PackOrder::getAgentId, agentId)
                .and(keyword != null && !keyword.isEmpty(), w ->
                        w.like(PackOrder::getOrderNo, keyword));
        Page<PackOrder> result = packOrderMapper.selectPage(page, wrapper);

        // 查渠道和用户名
        List<Long> userIds = result.getRecords().stream()
                .map(PackOrder::getUserId).distinct().collect(Collectors.toList());
        Map<Long, String> usernameMap = userIds.isEmpty() ? Map.of() :
                sysUserMapper.selectList(new LambdaQueryWrapper<SysUser>().in(SysUser::getId, userIds))
                        .stream().collect(Collectors.toMap(SysUser::getId, SysUser::getUsername));

        List<OrderVO> voList = result.getRecords().stream().map(o -> {
            OrderVO vo = new OrderVO();
            vo.setId(o.getId());
            vo.setOrderNo(o.getOrderNo());
            vo.setUserId(o.getUserId());
            vo.setAgentId(o.getAgentId());
            vo.setChannelId(o.getChannelId());
            vo.setStatus(o.getStatus());
            vo.setEstimatedFreight(o.getTotalFreight());
            vo.setBillingWeight(o.getBillingWeight());
            vo.setTotalAmount(o.getTotalAmount());
            vo.setCreatedAt(o.getCreatedAt());
            return vo;
        }).collect(Collectors.toList());

        Page<OrderVO> voPage = new Page<>(current, size);
        voPage.setTotal(result.getTotal());
        voPage.setRecords(voList);
        return voPage;
    }

    @Override
    public IPage<AgentVO> listAgents(int current, int size, String keyword) {
        LambdaQueryWrapper<Agent> query = new LambdaQueryWrapper<Agent>()
                .and(keyword != null && !keyword.isEmpty(), w ->
                        w.like(Agent::getCompanyName, keyword)
                         .or().like(Agent::getContactName, keyword))
                .orderByDesc(Agent::getCreatedAt);
        Page<Agent> result = agentMapper.selectPage(new Page<>(current, size), query);

        List<Long> userIds = result.getRecords().stream()
                .map(Agent::getUserId).collect(Collectors.toList());
        Map<Long, SysUser> userMap = userIds.isEmpty() ? Map.of() :
                sysUserMapper.selectList(new LambdaQueryWrapper<SysUser>().in(SysUser::getId, userIds))
                        .stream().collect(Collectors.toMap(SysUser::getId, u -> u));

        List<AgentVO> voList = result.getRecords().stream().map(agent -> {
            SysUser u = userMap.get(agent.getUserId());
            long cnt = userAgentBindMapper.countByAgentId(agent.getId());
            return buildAgentVO(agent, u, cnt);
        }).collect(Collectors.toList());

        Page<AgentVO> voPage = new Page<>(current, size);
        voPage.setTotal(result.getTotal());
        voPage.setRecords(voList);
        return voPage;
    }

    private AgentVO buildAgentVO(Agent agent, SysUser user, long userCount) {
        AgentVO vo = new AgentVO();
        vo.setId(agent.getId());
        vo.setUserId(agent.getUserId());
        vo.setUsername(user != null ? user.getUsername() : null);
        vo.setCompanyName(agent.getCompanyName());
        vo.setContactName(agent.getContactName());
        vo.setContactPhone(agent.getContactPhone());
        vo.setInviteCode(agent.getInviteCode());
        vo.setSettlementRate(agent.getSettlementRate());
        vo.setDeposit(agent.getDeposit());
        vo.setStatus(agent.getStatus());
        vo.setRemark(agent.getRemark());
        vo.setCreatedAt(agent.getCreatedAt());
        vo.setUserCount(userCount);
        return vo;
    }
}
