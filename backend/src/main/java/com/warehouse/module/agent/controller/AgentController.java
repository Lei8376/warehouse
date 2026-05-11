package com.warehouse.module.agent.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.warehouse.common.Result;
import com.warehouse.module.agent.service.AgentService;
import com.warehouse.module.agent.vo.AgentCustomerVO;
import com.warehouse.module.agent.vo.AgentVO;
import com.warehouse.module.channel.dto.AgentPriceRuleDTO;
import com.warehouse.module.channel.entity.AgentPriceRule;
import com.warehouse.module.channel.entity.LogisticsChannel;
import com.warehouse.module.channel.service.ChannelService;
import com.warehouse.module.agent.entity.Agent;
import com.warehouse.module.agent.mapper.AgentMapper;
import com.warehouse.module.order.vo.OrderVO;
import com.warehouse.security.SecurityUtil;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@Tag(name = "货代控制台", description = "货代查看用户、订单、设置定价")
@RestController
@RequestMapping("/agent")
@RequiredArgsConstructor
@PreAuthorize("hasRole('AGENT')")
public class AgentController {

    private final AgentService agentService;
    private final ChannelService channelService;
    private final AgentMapper agentMapper;

    @Operation(summary = "我的货代信息")
    @GetMapping("/profile")
    public Result<AgentVO> profile() {
        Long userId = SecurityUtil.getCurrentUserId();
        return Result.success(agentService.getMyProfile(userId));
    }

    @Operation(summary = "我的用户列表（分页）")
    @GetMapping("/customers")
    public Result<IPage<AgentCustomerVO>> customers(
            @RequestParam(defaultValue = "1") int current,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(required = false) String keyword) {
        Long userId = SecurityUtil.getCurrentUserId();
        Agent agent = agentMapper.findByUserId(userId);
        return Result.success(agentService.myCustomers(agent.getId(), current, size, keyword));
    }

    @Operation(summary = "用户订单列表（分页）", description = "查看旗下所有用户的历史订单")
    @GetMapping("/orders")
    public Result<IPage<OrderVO>> orders(
            @RequestParam(defaultValue = "1") int current,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(required = false) String keyword) {
        Long userId = SecurityUtil.getCurrentUserId();
        Agent agent = agentMapper.findByUserId(userId);
        return Result.success(agentService.myCustomerOrders(agent.getId(), current, size, keyword));
    }

    @Operation(summary = "可用渠道列表")
    @GetMapping("/channels")
    public Result<List<LogisticsChannel>> channels() {
        return Result.success(channelService.listActiveChannels());
    }

    @Operation(summary = "设置渠道加价规则")
    @PostMapping("/channel/price-rule")
    public Result<Void> setPriceRule(@Valid @RequestBody AgentPriceRuleDTO dto) {
        Long userId = SecurityUtil.getCurrentUserId();
        Agent agent = agentMapper.findByUserId(userId);
        channelService.saveAgentPriceRule(agent.getId(), dto);
        return Result.success();
    }

    @Operation(summary = "查看我的加价规则")
    @GetMapping("/channel/price-rules")
    public Result<List<AgentPriceRule>> priceRules() {
        Long userId = SecurityUtil.getCurrentUserId();
        Agent agent = agentMapper.findByUserId(userId);
        return Result.success(channelService.getAgentPriceRules(agent.getId()));
    }
}
