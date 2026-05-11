package com.warehouse.module.address.controller;

import com.warehouse.common.Result;
import com.warehouse.module.address.dto.AddressDTO;
import com.warehouse.module.address.entity.ReceiverAddress;
import com.warehouse.module.address.service.AddressService;
import com.warehouse.security.SecurityUtil;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@Tag(name = "地址簿管理", description = "用户收件人地址簿 CRUD")
@RestController
@RequestMapping("/user/address")
@RequiredArgsConstructor
public class AddressController {

    private final AddressService addressService;

    @Operation(summary = "获取地址列表")
    @GetMapping("/list")
    public Result<List<ReceiverAddress>> list() {
        Long userId = SecurityUtil.getCurrentUserId();
        return Result.success(addressService.listByUser(userId));
    }

    @Operation(summary = "新增地址")
    @PostMapping({"/add", ""})
    public Result<ReceiverAddress> add(@Valid @RequestBody AddressDTO dto) {
        Long userId = SecurityUtil.getCurrentUserId();
        return Result.success(addressService.add(userId, dto));
    }

    @Operation(summary = "修改地址")
    @PutMapping("/{id}")
    public Result<ReceiverAddress> update(@PathVariable Long id, @Valid @RequestBody AddressDTO dto) {
        Long userId = SecurityUtil.getCurrentUserId();
        return Result.success(addressService.update(userId, id, dto));
    }

    @Operation(summary = "删除地址")
    @DeleteMapping("/{id}")
    public Result<Void> delete(@PathVariable Long id) {
        Long userId = SecurityUtil.getCurrentUserId();
        addressService.delete(userId, id);
        return Result.success();
    }

    @Operation(summary = "设为默认地址")
    @RequestMapping(path = "/{id}/default", method = {RequestMethod.POST, RequestMethod.PUT})
    public Result<Void> setDefault(@PathVariable Long id) {
        Long userId = SecurityUtil.getCurrentUserId();
        addressService.setDefault(userId, id);
        return Result.success();
    }
}
