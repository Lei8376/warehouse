package com.warehouse.module.parcel.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.warehouse.common.Result;
import com.warehouse.module.parcel.dto.ParcelForecastDTO;
import com.warehouse.module.parcel.service.ParcelService;
import com.warehouse.module.parcel.vo.ParcelVO;
import com.warehouse.security.SecurityUtil;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@Tag(name = "包裹管理（用户）", description = "包裹预报、查询、状态追踪")
@RestController
@RequestMapping("/user/parcel")
@RequiredArgsConstructor
@PreAuthorize("hasAnyRole('USER', 'AGENT', 'ADMIN')")
public class ParcelController {

    private final ParcelService parcelService;

    @Operation(summary = "包裹预报", description = "录入国内快递单号，等待仓库扫码入库")
    @PostMapping("/forecast")
    public Result<ParcelService.ForecastResult> forecast(@Valid @RequestBody ParcelForecastDTO dto) {
        Long userId = SecurityUtil.getCurrentUserId();
        return Result.success(parcelService.forecast(userId, dto));
    }

    @GetMapping("/available-slots")
    public Result<java.util.List<ParcelService.AvailableSlot>> availableSlots() {
        return Result.success(parcelService.availableSlots());
    }

    @Operation(summary = "我的包裹列表")
    @GetMapping("/list")
    public Result<IPage<ParcelVO>> myList(
            @Parameter(description = "页码") @RequestParam(defaultValue = "1") Integer current,
            @Parameter(description = "每页大小") @RequestParam(defaultValue = "10") Integer size,
            @Parameter(description = "状态筛选") @RequestParam(required = false) Integer status) {
        Long userId = SecurityUtil.getCurrentUserId();
        return Result.success(parcelService.myParcelList(userId, current, size, status));
    }

    @Operation(summary = "包裹详情")
    @GetMapping("/{parcelId}")
    public Result<ParcelVO> detail(@PathVariable Long parcelId) {
        Long userId = SecurityUtil.getCurrentUserId();
        return Result.success(parcelService.getParcelDetail(parcelId, userId));
    }
}
