package com.warehouse.module.user.controller;

import cn.hutool.json.JSONUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.warehouse.common.BusinessException;
import com.warehouse.common.ErrorCode;
import com.warehouse.common.Result;
import com.warehouse.module.user.dto.CreateUserRequest;
import com.warehouse.module.user.dto.ResetPasswordRequest;
import com.warehouse.module.parcel.entity.Parcel;
import com.warehouse.module.parcel.mapper.ParcelMapper;
import com.warehouse.module.adminops.entity.OperationLog;
import com.warehouse.module.adminops.mapper.OperationLogMapper;
import com.warehouse.module.user.entity.SysUser;
import com.warehouse.module.user.mapper.SysUserMapper;
import com.warehouse.module.user.vo.UserVO;
import com.warehouse.module.user.vo.UserPageVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;
import java.util.HashMap;
import java.util.stream.Collectors;

@Tag(name = "用户管理（管理员专用）")
@RestController
@RequestMapping("/admin/user")
@RequiredArgsConstructor
public class UserManageController {

    private final SysUserMapper sysUserMapper;
    private final PasswordEncoder passwordEncoder;
    private final ParcelMapper parcelMapper;
    private final OperationLogMapper operationLogMapper;
    @GetMapping("/{id}/delete-check")
    public Result<Map<String, Object>> deleteCheck(@PathVariable Long id) {
        SysUser user = sysUserMapper.selectById(id);
        if (user == null) throw new BusinessException(ErrorCode.USER_NOT_FOUND);
        List<Parcel> activeParcels = parcelMapper.selectList(new LambdaQueryWrapper<Parcel>()
                .eq(Parcel::getUserId, id)
                .eq(Parcel::getDeleted, 0)
                .notIn(Parcel::getStatus, List.of(Parcel.Status.SHIPPED, Parcel.Status.RETURNED, Parcel.Status.CANCELLED))
                .orderByDesc(Parcel::getCreatedAt)
                .last("LIMIT 50"));
        Map<String, Object> data = new HashMap<>();
        data.put("canDelete", activeParcels.isEmpty());
        data.put("activeParcelCount", activeParcels.size());
        data.put("parcels", activeParcels.stream().map(p -> {
            Map<String, Object> row = new HashMap<>();
            row.put("id", p.getId());
            row.put("trackingNo", p.getTrackingNo());
            row.put("systemNo", p.getSystemNo());
            row.put("status", p.getStatus());
            row.put("statusLabel", resolveParcelStatusLabel(p.getStatus()));
            row.put("warehouseCode", p.getWarehouseCode());
            row.put("shelfNo", p.getShelfNo());
            return row;
        }).collect(Collectors.toList()));
        return Result.success(data);
    }


    @Operation(summary = "创建账号", description = "管理员可创建任意角色账号（ADMIN / USER / AGENT）")
    @PostMapping("/create")
    public Result<Void> createUser(@Valid @RequestBody CreateUserRequest request) {
        SysUser existing = sysUserMapper.findByUsername(request.getUsername());
        if (existing != null) {
            throw new BusinessException(ErrorCode.USERNAME_EXISTS);
        }

        SysUser user = new SysUser();
        user.setUsername(request.getUsername());
        user.setPassword(passwordEncoder.encode(request.getPassword()));
        user.setRealName(request.getRealName());
        user.setPhone(request.getPhone());
        user.setRole(request.getRole());
        user.setStatus(1);
        sysUserMapper.insert(user);
        user.setCustomerCode(generateCustomerCode(user.getId()));
        sysUserMapper.updateById(user);
        return Result.success();
    }

    @Operation(summary = "用户列表", description = "分页查询所有用户，可按角色/用户名筛选")
    @GetMapping("/list")
    public Result<Object> listUsers(
            @RequestParam(defaultValue = "1") int current,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(required = false) String role,
            @RequestParam(required = false) String keyword
    ) {
        Page<SysUser> page = new Page<>(current, size);
        LambdaQueryWrapper<SysUser> wrapper = new LambdaQueryWrapper<SysUser>()
                .eq(role != null && !role.isEmpty(), SysUser::getRole, role)
                .and(keyword != null && !keyword.isEmpty(), w ->
                        w.like(SysUser::getUsername, keyword)
                         .or().like(SysUser::getRealName, keyword)
                         .or().like(SysUser::getPhone, keyword)
                )
                .orderByDesc(SysUser::getCreatedAt);

        Page<SysUser> result = sysUserMapper.selectPage(page, wrapper);
        List<UserVO> voList = result.getRecords().stream()
                .map(this::toVO)
                .collect(Collectors.toList());

        UserPageVO pageVO = new UserPageVO();
        pageVO.setRecords(voList);
        pageVO.setTotal(result.getTotal());
        pageVO.setCurrent(result.getCurrent());
        pageVO.setSize(result.getSize());
        return Result.success(pageVO);
    }

    @Operation(summary = "修改用户角色")
    @PutMapping("/{id}/role")
    public Result<Void> updateRole(@PathVariable Long id, @RequestParam String role) {
        if (!role.matches("ADMIN|USER|AGENT")) {
            throw new BusinessException(ErrorCode.PARAM_ERROR);
        }
        SysUser user = sysUserMapper.selectById(id);
        if (user == null) throw new BusinessException(ErrorCode.USER_NOT_FOUND);
        user.setRole(role);
        sysUserMapper.updateById(user);
        return Result.success();
    }

    @Operation(summary = "启用/禁用用户")
    @PutMapping("/{id}/status")
    public Result<Void> updateStatus(@PathVariable Long id, @RequestParam Integer status) {
        SysUser user = sysUserMapper.selectById(id);
        if (user == null) throw new BusinessException(ErrorCode.USER_NOT_FOUND);
        user.setStatus(status);
        sysUserMapper.updateById(user);
        return Result.success();
    }

    @Operation(summary = "重置用户密码", description = "管理员强制重置任意用户密码")
    @PutMapping("/{id}/reset-password")
    public Result<Void> resetPassword(@PathVariable Long id, @Valid @RequestBody ResetPasswordRequest request) {
        SysUser user = sysUserMapper.selectById(id);
        if (user == null) throw new BusinessException(ErrorCode.USER_NOT_FOUND);
        user.setPassword(passwordEncoder.encode(request.getNewPassword()));
        sysUserMapper.updateById(user);
        return Result.success();
    }

    @Operation(summary = "删除用户（逻辑删除）")
    @DeleteMapping("/{id}")
    public Result<Void> deleteUser(@PathVariable Long id, @RequestParam(defaultValue = "false") boolean force) {
        SysUser user = sysUserMapper.selectById(id);
        if (user == null) throw new BusinessException(ErrorCode.USER_NOT_FOUND);
        if ("ADMIN".equals(user.getRole()) && user.getId() == 1L) {
            throw new BusinessException(ErrorCode.PARAM_ERROR);
        }
        List<Parcel> activeParcels = parcelMapper.selectList(new LambdaQueryWrapper<Parcel>()
                .eq(Parcel::getUserId, id)
                .eq(Parcel::getDeleted, 0)
                .notIn(Parcel::getStatus, List.of(Parcel.Status.SHIPPED, Parcel.Status.RETURNED, Parcel.Status.CANCELLED))
                .orderByDesc(Parcel::getCreatedAt)
                .last("LIMIT 10"));
        if (!activeParcels.isEmpty() && !force) {
            String sample = activeParcels.stream()
                    .map(p -> defaultString(p.getTrackingNo(), "ID:" + p.getId()) + "(" + resolveParcelStatusLabel(p.getStatus()) + ")")
                    .collect(Collectors.joining(", "));
            throw new BusinessException("该用户仍有关联未完成包裹，无法直接删除。示例：" + sample);
        }
        sysUserMapper.deleteById(id);
        OperationLog log = new OperationLog();
        log.setOperationType(force ? "USER_FORCE_DELETE" : "USER_DELETE");
        log.setTargetType("USER");
        log.setTargetId(String.valueOf(id));
        log.setTargetNo(user.getUsername());
        log.setDescription(force ? "强制删除用户（保留包裹历史数据）" : "删除用户");
        Map<String, Object> extra = new HashMap<>();
        extra.put("force", force);
        extra.put("activeParcelCount", activeParcels.size());
        extra.put("customerCode", user.getCustomerCode());
        log.setExtraJson(JSONUtil.toJsonStr(extra));
        log.setOperatorId(null);
        log.setOperatorRole("ADMIN");
        operationLogMapper.insert(log);
        return Result.success();
    }

    private String resolveParcelStatusLabel(Integer status) {
        if (status == null) return "未知";
        return switch (status) {
            case 5 -> "待签收";
            case 10 -> "待入库";
            case 20 -> "已入库";
            case 25 -> "待拣货";
            case 28 -> "已拣货";
            case 30 -> "待打包";
            case 40 -> "已打包";
            case 45 -> "已出库";
            case 50 -> "已发货";
            case 60 -> "已退货";
            case 70 -> "已取消";
            default -> "未知";
        };
    }

    private String defaultString(String value, String fallback) {
        return value == null || value.isBlank() ? fallback : value;
    }

    private UserVO toVO(SysUser u) {
        UserVO vo = new UserVO();
        vo.setId(u.getId());
        vo.setUsername(u.getUsername());
        vo.setCustomerCode(u.getCustomerCode());
        vo.setRealName(u.getRealName());
        vo.setPhone(u.getPhone());
        vo.setRole(u.getRole());
        vo.setStatus(u.getStatus());
        vo.setLastLoginTime(u.getLastLoginTime());
        vo.setCreatedAt(u.getCreatedAt());
        return vo;
    }

    private String generateCustomerCode(Long userId) {
        return "CUST" + String.format("%06d", userId);
    }
}
