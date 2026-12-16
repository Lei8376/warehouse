package com.warehouse.module.user.controller;

import cn.hutool.json.JSONUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.warehouse.security.CompanyModule;
import com.warehouse.security.SecurityUtil;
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
import org.springframework.security.access.AccessDeniedException;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.dao.DuplicateKeyException;
import jakarta.validation.constraints.NotNull;

import java.util.Set;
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
    public record CustomerOption(Long id, String username, String realName, String customerCode) {}

    @GetMapping("/customers")
    public Result<List<CustomerOption>> customers(@RequestParam String keyword, @RequestParam(defaultValue = "8") int size) {
        if (keyword.isBlank()) return Result.success(List.of());
        int limit = Math.max(1, Math.min(size, 20));
        var rows = sysUserMapper.selectPage(new Page<SysUser>(1, limit, false), new LambdaQueryWrapper<SysUser>()
                .select(SysUser::getId, SysUser::getUsername, SysUser::getRealName, SysUser::getCustomerCode)
                .eq(SysUser::getRole, "USER").eq(SysUser::getStatus, 1)
                .and(q -> q.like(SysUser::getUsername, keyword.strip()).or()
                        .like(SysUser::getRealName, keyword.strip()).or().eq(SysUser::getCustomerCode, keyword.strip()))
                .orderByDesc(SysUser::getId)).getRecords();
        return Result.success(rows.stream().map(u -> new CustomerOption(u.getId(), u.getUsername(),
                u.getRealName(), u.getCustomerCode())).toList());
    }

    @GetMapping("/{id}/delete-check")
    public Result<Map<String, Object>> deleteCheck(@PathVariable Long id) {
        manageableTarget(id, actor(false), false);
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


    @Operation(summary = "创建公司人员、客户或货代账号")
    @PostMapping("/create")
    @Transactional
    public Result<Void> createUser(@Valid @RequestBody CreateUserRequest request) {
        SysUser actor = actor(true);
        int permissions = allowedPermissions(actor, request.getRole(), request.getModules());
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
        user.setModulePermissions(permissions);
        user.setStatus(1);
        try {
            sysUserMapper.insert(user);
        } catch (DuplicateKeyException e) {
            throw new BusinessException(ErrorCode.USERNAME_EXISTS);
        }
        user.setCustomerCode(generateCustomerCode(user.getId()));
        sysUserMapper.update(null, new LambdaUpdateWrapper<SysUser>().eq(SysUser::getId, user.getId())
                .set(SysUser::getCustomerCode, user.getCustomerCode()));
        auditPermissions("USER_CREATE", actor, user, request.getRole(), permissions);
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
        SysUser actor = actor(false);
        Page<SysUser> page = new Page<>(Math.max(1, current), Math.max(1, Math.min(100, size)));
        LambdaQueryWrapper<SysUser> wrapper = new LambdaQueryWrapper<SysUser>()
                .select(SysUser::getId, SysUser::getUsername, SysUser::getCustomerCode, SysUser::getRealName,
                        SysUser::getPhone, SysUser::getRole, SysUser::getModulePermissions, SysUser::getStatus,
                        SysUser::getLastLoginTime, SysUser::getCreatedAt)
                .eq(role != null && !role.isEmpty(), SysUser::getRole, role)
                .and(keyword != null && !keyword.isEmpty(), w ->
                        w.like(SysUser::getUsername, keyword)
                         .or().eq(SysUser::getRealName, keyword)
                         .or().eq(SysUser::getPhone, keyword)
                )
                .orderByDesc(SysUser::getCreatedAt);

        Page<SysUser> result = sysUserMapper.selectPage(page, wrapper);
        List<UserVO> voList = result.getRecords().stream()
                .map(user -> toVO(actor, user))
                .collect(Collectors.toList());

        UserPageVO pageVO = new UserPageVO();
        pageVO.setRecords(voList);
        pageVO.setTotal(result.getTotal());
        pageVO.setCurrent(result.getCurrent());
        pageVO.setSize(result.getSize());
        return Result.success(pageVO);
    }

    public record PermissionsUpdate(
            @jakarta.validation.constraints.Pattern(regexp = "COMPANY_STAFF|USER|AGENT") @NotNull String role,
            Set<@NotNull CompanyModule> modules) {}

    @PutMapping("/{id}/permissions")
    @Transactional
    public Result<Void> updatePermissions(@PathVariable Long id, @Valid @RequestBody PermissionsUpdate input) {
        updatePermissions(id, input.role(), input.modules());
        return Result.success();
    }

    @PutMapping("/{id}/role")
    @Transactional
    public Result<Void> updateRole(@PathVariable Long id, @RequestParam String role) {
        if (!role.matches("COMPANY_STAFF|USER|AGENT")) throw new BusinessException(ErrorCode.PARAM_ERROR);
        updatePermissions(id, role, Set.of());
        return Result.success();
    }

    private void updatePermissions(Long id, String role, Set<CompanyModule> modules) {
        SysUser actor = actor(true);
        SysUser user = manageableTarget(id, actor, true);
        int permissions = allowedPermissions(actor, role, modules);
        sysUserMapper.update(null, new LambdaUpdateWrapper<SysUser>().eq(SysUser::getId, id)
                .set(SysUser::getRole, role).set(SysUser::getModulePermissions, permissions));
        auditPermissions("USER_PERMISSIONS_UPDATE", actor, user, role, permissions);
    }

    @PutMapping("/{id}/status")
    @Transactional
    public Result<Void> updateStatus(@PathVariable Long id, @RequestParam Integer status) {
        if (status != 0 && status != 1) throw new BusinessException(ErrorCode.PARAM_ERROR);
        manageableTarget(id, actor(true), true);
        sysUserMapper.update(null, new LambdaUpdateWrapper<SysUser>().eq(SysUser::getId, id)
                .set(SysUser::getStatus, status)
                .setSql(status == 0, "credential_version = credential_version + 1"));
        return Result.success();
    }

    @PutMapping("/{id}/reset-password")
    @Transactional
    public Result<Void> resetPassword(@PathVariable Long id, @Valid @RequestBody ResetPasswordRequest request) {
        manageableTarget(id, actor(true), true);
        if (request.getNewPassword().getBytes(java.nio.charset.StandardCharsets.UTF_8).length > 72) {
            throw new BusinessException("密码最多 72 个 UTF-8 字节");
        }
        sysUserMapper.replacePassword(id, passwordEncoder.encode(request.getNewPassword()));
        return Result.success();
    }

    @Operation(summary = "删除用户（逻辑删除）")
    @DeleteMapping("/{id}")
    @Transactional
    public Result<Void> deleteUser(@PathVariable Long id, @RequestParam(defaultValue = "false") boolean force) {
        SysUser actor = actor(true);
        SysUser user = manageableTarget(id, actor, true);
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
        log.setOperatorId(actor.getId());
        log.setOperatorRole(actor.getRole());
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

    private SysUser actor(boolean lock) {
        Long id = SecurityUtil.getCurrentUserId();
        SysUser actor = lock ? lockUser(id) : sysUserMapper.getSessionAccount(id);
        if (actor == null || !Integer.valueOf(1).equals(actor.getStatus())
                || !CompanyModule.assignedTo(actor).contains(CompanyModule.PERSONNEL)) {
            throw new AccessDeniedException("无人员权限");
        }
        return actor;
    }

    private SysUser lockUser(Long id) {
        return sysUserMapper.selectOne(new LambdaQueryWrapper<SysUser>().eq(SysUser::getId, id).last("FOR UPDATE"));
    }

    private SysUser manageableTarget(Long id, SysUser actor, boolean lock) {
        SysUser target = sysUserMapper.selectById(id);
        if (target == null) throw new BusinessException(ErrorCode.USER_NOT_FOUND);
        if (!canManage(actor, target)) throw new AccessDeniedException("无权管理该账号");
        if (!lock) return target;
        target = lockUser(id);
        if (target == null) throw new BusinessException(ErrorCode.USER_NOT_FOUND);
        if (!canManage(actor, target)) throw new AccessDeniedException("无权管理该账号");
        return target;
    }

    private boolean canManage(SysUser actor, SysUser target) {
        var targetModules = CompanyModule.assignedTo(target);
        return !actor.getId().equals(target.getId()) && !"ADMIN".equals(target.getRole())
                && ("ADMIN".equals(actor.getRole()) || (!targetModules.contains(CompanyModule.PERSONNEL)
                && CompanyModule.assignedTo(actor).containsAll(targetModules)));
    }

    private int allowedPermissions(SysUser actor, String role, Set<CompanyModule> modules) {
        Set<CompanyModule> grants = modules == null ? Set.of() : modules;
        if (!"COMPANY_STAFF".equals(role) && !grants.isEmpty()) {
            throw new BusinessException("模块权限适用于公司员工");
        }
        if (!"ADMIN".equals(actor.getRole()) && (grants.contains(CompanyModule.PERSONNEL)
                || !CompanyModule.assignedTo(actor).containsAll(grants))) {
            throw new AccessDeniedException("无法授予该权限");
        }
        return CompanyModule.mask(grants);
    }

    private void auditPermissions(String event, SysUser actor, SysUser target, String role, int permissions) {
        OperationLog log = new OperationLog();
        log.setOperationType(event);
        log.setTargetType("USER");
        log.setTargetId(String.valueOf(target.getId()));
        log.setTargetNo(target.getUsername());
        log.setDescription("USER_CREATE".equals(event) ? "创建公司账号" : "调整账号类型或模块权限");
        log.setExtraJson(JSONUtil.toJsonStr(Map.of("role", role, "modulePermissions", permissions)));
        log.setOperatorId(actor.getId());
        log.setOperatorRole(actor.getRole());
        operationLogMapper.insert(log);
    }

    private UserVO toVO(SysUser actor, SysUser u) {
        UserVO vo = new UserVO();
        vo.setId(u.getId());
        vo.setUsername(u.getUsername());
        vo.setCustomerCode(u.getCustomerCode());
        vo.setRealName(u.getRealName());
        vo.setPhone(u.getPhone());
        vo.setRole(u.getRole());
        vo.setModules(CompanyModule.assignedTo(u));
        vo.setManageable(canManage(actor, u));
        vo.setStatus(u.getStatus());
        vo.setLastLoginTime(u.getLastLoginTime());
        vo.setCreatedAt(u.getCreatedAt());
        return vo;
    }

    private String generateCustomerCode(Long userId) {
        return "CUST" + String.format("%06d", userId);
    }
}
