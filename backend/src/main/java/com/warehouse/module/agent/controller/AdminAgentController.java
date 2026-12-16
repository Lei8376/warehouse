package com.warehouse.module.agent.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.warehouse.common.Result;
import com.warehouse.module.agent.dto.RegisterAgentDTO;
import com.warehouse.module.agent.service.AgentService;
import com.warehouse.module.agent.vo.AgentVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@Tag(name = "货代管理（管理员专用）", description = "管理员创建货代、查看货代列表")
@RestController
@RequestMapping("/admin/agent")
@RequiredArgsConstructor
@PreAuthorize("hasAuthority('MODULE_SHIPPING')")
public class AdminAgentController {

    private final AgentService agentService;

    @Operation(summary = "创建货代", description = "为指定用户创建货代身份（该用户角色将同步改为 AGENT）")
    @PostMapping("/create")
    @PreAuthorize("hasAuthority('MODULE_SHIPPING') and hasAuthority('MODULE_PERSONNEL')")
    public Result<AgentVO> createAgent(
            @RequestParam Long userId,
            @Valid @RequestBody RegisterAgentDTO dto) {
        return Result.success(agentService.createAgent(userId, dto));
    }

    @Operation(summary = "货代列表（分页）")
    @GetMapping("/list")
    public Result<IPage<AgentVO>> listAgents(
            @RequestParam(defaultValue = "1") int current,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(required = false) String keyword) {
        return Result.success(agentService.listAgents(current, size, keyword));
    }
}
