package com.warehouse.module.channel.controller;

import com.warehouse.common.Result;
import com.warehouse.module.channel.dto.ChannelDTO;
import com.warehouse.module.channel.dto.ChannelPriceRuleDTO;
import com.warehouse.module.channel.entity.ChannelPriceRule;
import com.warehouse.module.channel.entity.LogisticsChannel;
import com.warehouse.module.channel.service.ChannelService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@Tag(name = "渠道管理（管理员）", description = "物流渠道CRUD及底价配置")
@RestController
@RequestMapping("/admin/channel")
@RequiredArgsConstructor
@PreAuthorize("hasAuthority('MODULE_SHIPPING')")
public class ChannelController {

    private final ChannelService channelService;

    @Operation(summary = "渠道列表")
    @GetMapping("/list")
    public Result<List<LogisticsChannel>> list() {
        return Result.success(channelService.listActiveChannels());
    }

    @Operation(summary = "新增渠道")
    @PostMapping
    public Result<LogisticsChannel> create(@Valid @RequestBody ChannelDTO dto) {
        return Result.success(channelService.createChannel(dto));
    }

    @Operation(summary = "修改渠道")
    @PutMapping("/{id}")
    public Result<LogisticsChannel> update(@PathVariable Long id, @Valid @RequestBody ChannelDTO dto) {
        return Result.success(channelService.updateChannel(id, dto));
    }

    @Operation(summary = "启用/停用渠道")
    @PutMapping("/{id}/status/{status}")
    public Result<Void> toggleStatus(@PathVariable Long id, @PathVariable Integer status) {
        channelService.toggleChannelStatus(id, status);
        return Result.success();
    }

    @Operation(summary = "配置渠道阶梯底价（全量替换）")
    @PostMapping("/price-rules")
    public Result<Void> savePriceRules(@Valid @RequestBody ChannelPriceRuleDTO dto) {
        channelService.savePriceRules(dto);
        return Result.success();
    }

    @Operation(summary = "查询渠道底价规则")
    @GetMapping("/{channelId}/price-rules")
    public Result<List<ChannelPriceRule>> getPriceRules(@PathVariable Long channelId) {
        return Result.success(channelService.getPriceRules(channelId));
    }
}
