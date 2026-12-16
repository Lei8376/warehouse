package com.warehouse.module.dict.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.warehouse.common.BusinessException;
import com.warehouse.common.Result;
import com.warehouse.module.dict.dto.SysDictDTO;
import com.warehouse.module.dict.entity.SysDict;
import com.warehouse.module.dict.mapper.SysDictMapper;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Locale;

@Tag(name = "基础数据字典", description = "异常类型/轨迹状态/费用类型等全局字典管理")
@RestController
@RequiredArgsConstructor
public class SysDictController {

    private final SysDictMapper dictMapper;

    // ============================
    // 公开接口（用户/货代/管理员均可读）
    // ============================

    @Operation(summary = "获取某类型的全部字典项")
    @GetMapping("/common/dict/{dictType}")
    public Result<List<SysDict>> listByType(
            @Parameter(description = "字典类型，如 ABNORMAL_TYPE、TRACK_STATUS、FEE_TYPE、CARGO_UNIT")
            @PathVariable String dictType) {
        List<SysDict> list = dictMapper.selectList(
                new LambdaQueryWrapper<SysDict>()
                        .eq(SysDict::getDictType, dictType)
                        .eq(SysDict::getDeleted, 0)
                        .orderByAsc(SysDict::getSortOrder)
        );
        return Result.success(list);
    }

    // ============================
    // 管理员专属接口
    // ============================

    @Operation(summary = "查询所有字典类型列表（管理员）")
    @GetMapping("/admin/dict/types")
    @PreAuthorize("hasAuthority('MODULE_SHIPPING')")
    public Result<List<String>> listTypes() {
        List<SysDict> all = dictMapper.selectList(
                new LambdaQueryWrapper<SysDict>().eq(SysDict::getDeleted, 0)
        );
        List<String> types = all.stream()
                .map(SysDict::getDictType)
                .distinct()
                .sorted()
                .toList();
        return Result.success(types);
    }

    @Operation(summary = "查询指定类型字典列表（管理员）")
    @GetMapping("/admin/dict/list")
    @PreAuthorize("hasAuthority('MODULE_SHIPPING')")
    public Result<List<SysDict>> adminList(
            @Parameter(description = "字典类型") @RequestParam(required = false) String dictType) {
        LambdaQueryWrapper<SysDict> wrapper = new LambdaQueryWrapper<SysDict>()
                .eq(SysDict::getDeleted, 0)
                .eq(dictType != null && !dictType.isBlank(), SysDict::getDictType, dictType)
                .orderByAsc(SysDict::getDictType)
                .orderByAsc(SysDict::getSortOrder);
        return Result.success(dictMapper.selectList(wrapper));
    }

    @Operation(summary = "新增字典项（管理员）")
    @PostMapping("/admin/dict")
    @PreAuthorize("hasAuthority('MODULE_SHIPPING')")
    public Result<Void> add(@Valid @RequestBody SysDictDTO dto) {
        boolean country = "COUNTRY".equals(dto.getDictType());
        if (country) dto.setDictCode(normalizeCountryCode(dto));
        Long exists = dictMapper.selectCount(
                new LambdaQueryWrapper<SysDict>()
                        .eq(SysDict::getDictType, dto.getDictType())
                        .eq(SysDict::getDictCode, dto.getDictCode())
                        .eq(SysDict::getDeleted, 0)
        );
        if (exists > 0) {
            throw new BusinessException("字典代码 [" + dto.getDictCode() + "] 在类型 [" + dto.getDictType() + "] 中已存在");
        }
        SysDict dict = new SysDict();
        dict.setDictType(dto.getDictType());
        dict.setDictCode(dto.getDictCode());
        dict.setDictName(dto.getDictName());
        dict.setDictNameEn(dto.getDictNameEn());
        dict.setSortOrder(dto.getSortOrder() != null ? dto.getSortOrder() : 0);
        dict.setRemark(dto.getRemark());
        dict.setIsSystem(0);
        if (country && dictMapper.restoreCountry(dict) > 0) return Result.success();
        try {
            dictMapper.insert(dict);
        } catch (DuplicateKeyException error) {
            throw new BusinessException("此字典代码已存在");
        }
        return Result.success();
    }

    @Operation(summary = "修改字典项（管理员）")
    @PutMapping("/admin/dict/{id}")
    @PreAuthorize("hasAuthority('MODULE_SHIPPING')")
    public Result<Void> update(@PathVariable Long id, @Valid @RequestBody SysDictDTO dto) {
        SysDict existing = dictMapper.selectById(id);
        if (existing == null || existing.getDeleted() == 1) {
            throw new BusinessException("字典项不存在");
        }
        if (existing.getIsSystem() != null && existing.getIsSystem() == 1) {
            throw new BusinessException("系统内置字典项不可修改代码和类型");
        }
        if ("COUNTRY".equals(existing.getDictType()) &&
                (!existing.getDictType().equals(dto.getDictType()) || !existing.getDictCode().equals(normalizeCountryCode(dto)))) {
            throw new BusinessException("已保存的国家代码不可修改，请新增正确的代码");
        }
        LambdaUpdateWrapper<SysDict> update = new LambdaUpdateWrapper<SysDict>()
                .eq(SysDict::getId, id)
                .set(SysDict::getDictName, dto.getDictName())
                .set(SysDict::getDictNameEn, dto.getDictNameEn())
                .set(SysDict::getSortOrder, dto.getSortOrder() != null ? dto.getSortOrder() : existing.getSortOrder())
                .set(SysDict::getRemark, dto.getRemark());
        dictMapper.update(null, update);
        return Result.success();
    }

    @Operation(summary = "删除字典项（管理员）")
    @DeleteMapping("/admin/dict/{id}")
    @PreAuthorize("hasAuthority('MODULE_SHIPPING')")
    public Result<Void> delete(@PathVariable Long id) {
        SysDict existing = dictMapper.selectById(id);
        if (existing == null) {
            throw new BusinessException("字典项不存在");
        }
        if (existing.getIsSystem() != null && existing.getIsSystem() == 1) {
            throw new BusinessException("系统内置字典项不可删除");
        }
        dictMapper.deleteById(id);
        return Result.success();
    }
    private String normalizeCountryCode(SysDictDTO dto) {
        String code = dto.getDictCode().strip().toUpperCase(Locale.ROOT);
        if (!code.matches("[A-Z]{2}")) {
            throw new BusinessException("国家代码须为两个英文字母，例如 CN");
        }
        return code;
    }

}
