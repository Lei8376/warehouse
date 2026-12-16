package com.warehouse.module.adminops.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.warehouse.common.Result;
import com.warehouse.module.adminops.dto.WarehouseSaveRequest;
import com.warehouse.module.adminops.dto.WarehouseConfigSaveRequest;
import com.warehouse.module.adminops.dto.WarehouseSlotBatchRequest;
import com.warehouse.module.adminops.entity.Warehouse;
import com.warehouse.module.adminops.entity.WarehouseConfig;
import com.warehouse.module.adminops.mapper.WarehouseConfigMapper;
import com.warehouse.module.adminops.mapper.WarehouseMapper;
import com.warehouse.module.adminops.service.AdminOpsService;
import com.warehouse.security.SecurityUtil;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

@Tag(name = "仓库管理")
@RestController
@RequestMapping("/admin/warehouse")
@RequiredArgsConstructor
@PreAuthorize("hasAuthority('MODULE_SHIPPING')")
public class WarehouseController {

    private final WarehouseMapper warehouseMapper;
    private final WarehouseConfigMapper warehouseConfigMapper;
    private final AdminOpsService adminOpsService;

    // ======================== 仓库 CRUD ========================

    @GetMapping
    public Result<List<Warehouse>> list(
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) Integer status) {
        LambdaQueryWrapper<Warehouse> qw = new LambdaQueryWrapper<Warehouse>()
                .like(StringUtils.hasText(keyword), Warehouse::getName, keyword)
                .or(StringUtils.hasText(keyword))
                .like(StringUtils.hasText(keyword), Warehouse::getCode, keyword)
                .eq(status != null, Warehouse::getStatus, status)
                .orderByAsc(Warehouse::getCode);
        return Result.success(warehouseMapper.selectList(qw));
    }

    @GetMapping("/{id}")
    public Result<Warehouse> getById(@PathVariable Long id) {
        Warehouse wh = warehouseMapper.selectById(id);
        if (wh == null) return Result.fail("仓库不存在");
        return Result.success(wh);
    }

    @RequestMapping(method={RequestMethod.POST, RequestMethod.PUT})
    public Result<Warehouse> save(@Valid @RequestBody WarehouseSaveRequest req) {
        // 检查 code 唯一
        Long count = warehouseMapper.selectCount(new LambdaQueryWrapper<Warehouse>()
                .eq(Warehouse::getCode, req.getCode())
                .ne(req.getId() != null, Warehouse::getId, req.getId()));
        if (count > 0) return Result.fail("仓库代码 " + req.getCode() + " 已存在");

        Warehouse wh = req.getId() != null ? warehouseMapper.selectById(req.getId()) : new Warehouse();
        if (wh == null) return Result.fail("仓库不存在");
        if (wh.getId()!=null && !req.getCode().equals(wh.getCode())) return Result.fail("已创建的仓库代码不可更改");
        wh.setCode(req.getCode());
        wh.setName(req.getName());
        wh.setSenderName(req.getSenderName());
        wh.setSenderPhone(req.getSenderPhone());
        wh.setSenderAddress(req.getSenderAddress());
        wh.setSenderPostCode(req.getSenderPostCode());
        wh.setProvince(req.getProvince());
        wh.setCity(req.getCity());
        wh.setDistrict(req.getDistrict());
        wh.setAddress(req.getAddress());
        wh.setManagerName(req.getManagerName());
        wh.setManagerPhone(req.getManagerPhone());
        wh.setCapacity(req.getCapacity());
        wh.setStatus(req.getStatus() == null ? 1 : req.getStatus());
        wh.setRemark(req.getRemark());
        if (wh.getId() == null) {
            wh.setCreatedAt(LocalDateTime.now());
            wh.setUpdatedAt(LocalDateTime.now());
            warehouseMapper.insert(wh);
        } else {
            wh.setUpdatedAt(LocalDateTime.now());
            warehouseMapper.updateById(wh);
        }
        return Result.success(wh);
    }

    @DeleteMapping("/{id}")
    public Result<Void> delete(@PathVariable Long id) {
        Warehouse wh = warehouseMapper.selectById(id);
        if (wh == null) return Result.fail("仓库不存在");
        Long slotCount = warehouseConfigMapper.selectCount(new LambdaQueryWrapper<WarehouseConfig>()
                .eq(WarehouseConfig::getWarehouseCode, wh.getCode()));
        if (slotCount > 0) return Result.fail("该仓库下还有 " + slotCount + " 个库位，请先删除库位后再删除仓库");
        warehouseMapper.deleteById(id);
        return Result.success();
    }

    @PatchMapping("/{id}/status")
    public Result<Void> toggleStatus(@PathVariable Long id, @RequestBody Map<String, Integer> body) {
        Integer status = body.get("status");
        if (status == null) return Result.fail("status 不能为空");
        warehouseMapper.update(null, new LambdaUpdateWrapper<Warehouse>()
                .eq(Warehouse::getId, id)
                .set(Warehouse::getStatus, status)
                .set(Warehouse::getUpdatedAt, LocalDateTime.now()));
        return Result.success();
    }

    // ======================== 库位 CRUD ========================

    @GetMapping("/{warehouseCode}/zones")
    public Result<List<String>> zones(@PathVariable String warehouseCode) {
        return Result.success(warehouseConfigMapper.zones(warehouseCode));
    }

    @GetMapping("/{warehouseCode}/slots")
    public Result<List<Map<String, Object>>> slots(@PathVariable String warehouseCode) {
        return Result.success(adminOpsService.listSlotsWithOccupancy(warehouseCode));
    }

    @GetMapping("/{warehouseCode}/free-slots")
    public Result<List<WarehouseConfig>> freeSlots(@PathVariable String warehouseCode) {
        return Result.success(adminOpsService.listFreeSlots(warehouseCode));
    }

    @RequestMapping(value="/{warehouseCode}/slots", method={RequestMethod.POST, RequestMethod.PUT})
    public Result<WarehouseConfig> saveSlot(
            @PathVariable String warehouseCode,
            @RequestBody WarehouseConfigSaveRequest req) {
        req.setWarehouseCode(warehouseCode);
        // 填充仓库名称
        Warehouse wh = warehouseMapper.selectOne(new LambdaQueryWrapper<Warehouse>()
                .eq(Warehouse::getCode, warehouseCode));
        if (wh != null && !StringUtils.hasText(req.getWarehouseName())) {
            req.setWarehouseName(wh.getName());
        }
        return Result.success(adminOpsService.saveWarehouseConfig(req,
                SecurityUtil.getCurrentUserId(), SecurityUtil.getCurrentRole()));
    }

    @DeleteMapping("/slots/{slotId}")
    public Result<Void> deleteSlot(@PathVariable Long slotId) {
        WarehouseConfig slot = warehouseConfigMapper.selectById(slotId);
        if (slot == null) return Result.fail("库位不存在");
        if (slot.getStatus() != null && slot.getStatus() == 2) {
            return Result.fail("库位正在使用中，无法删除");
        }
        adminOpsService.deleteWarehouseConfig(slotId);
        return Result.success();
    }

    @PostMapping("/slots/batch")
    public Result<Integer> batchSlots(@RequestBody WarehouseSlotBatchRequest req) {
        if (req.getIds() == null || req.getIds().isEmpty()) return Result.fail("请选择库位");
        int count = 0;
        if (Boolean.TRUE.equals(req.getDelete())) {
            // 批量删除（仅空闲库位）
            for (Long id : req.getIds()) {
                WarehouseConfig slot = warehouseConfigMapper.selectById(id);
                if (slot != null && (slot.getStatus() == null || slot.getStatus() != 2)) {
                    warehouseConfigMapper.deleteById(id);
                    count++;
                }
            }
        } else {
            // 批量修改状态
            if (req.getStatus() != null) {
                warehouseConfigMapper.update(null, new LambdaUpdateWrapper<WarehouseConfig>()
                        .in(WarehouseConfig::getId, req.getIds())
                        .set(WarehouseConfig::getStatus, req.getStatus()));
                count = req.getIds().size();
            }
        }
        return Result.success(count);
    }

    @PostMapping("/{warehouseCode}/slots/batch-generate")
    public Result<Integer> batchGenerate(
            @PathVariable String warehouseCode,
            @RequestBody Map<String, Object> body) {
        body.put("warehouseCode", warehouseCode);
        Warehouse wh = warehouseMapper.selectOne(new LambdaQueryWrapper<Warehouse>()
                .eq(Warehouse::getCode, warehouseCode));
        if (wh != null) body.putIfAbsent("warehouseName", wh.getName());
        return Result.success(adminOpsService.batchGenerateSlots(body,
                SecurityUtil.getCurrentUserId(), SecurityUtil.getCurrentRole()));
    }
}
