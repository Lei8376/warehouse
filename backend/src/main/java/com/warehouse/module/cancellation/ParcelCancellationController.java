package com.warehouse.module.cancellation;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.warehouse.common.Result;
import com.warehouse.security.SecurityUtil;
import lombok.RequiredArgsConstructor;
import java.time.LocalDate;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequiredArgsConstructor
public class ParcelCancellationController {
    private final ParcelCancellationService service;

    @GetMapping("/user/order/{id}/cancel-options")
    @PreAuthorize("hasAnyRole('USER', 'AGENT', 'ADMIN')")
    public Result<java.util.List<ParcelCancellationService.Instruction>> options(@PathVariable Long id) {
        return Result.success(service.preview(id, SecurityUtil.getCurrentUserId()));
    }

    @PostMapping("/user/parcel/{id}/return")
    @PreAuthorize("hasAnyRole('USER', 'AGENT', 'ADMIN')")
    public Result<Void> request(@PathVariable Long id, @RequestBody ParcelCancellationService.Destination destination) {
        service.requestReturn(id, SecurityUtil.getCurrentUserId(), destination);
        return Result.success();
    }

    @GetMapping("/user/parcel-cancellations")
    @PreAuthorize("hasAnyRole('USER', 'AGENT', 'ADMIN')")
    public Result<IPage<ParcelCancellation>> mine(@RequestParam(defaultValue = "1") int current) {
        return Result.success(service.list(SecurityUtil.getCurrentUserId(), null, current, 20, false, null, null, null, null, null));
    }

    @PostMapping("/user/parcel-cancellations/{id}/payment-report")
    @PreAuthorize("hasAnyRole('USER', 'AGENT', 'ADMIN')")
    public Result<Void> reportPayment(@PathVariable Long id, @RequestBody ParcelCancellationService.PaymentReport report) {
        service.reportPayment(id, SecurityUtil.getCurrentUserId(), report);
        return Result.success();
    }

    @GetMapping("/admin/ops/parcel-cancellations")
    @PreAuthorize("hasAuthority('MODULE_SHIPPING')")
    public Result<IPage<ParcelCancellation>> list(@RequestParam(defaultValue = "1") int current,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(required = false) String keyword, @RequestParam(defaultValue = "false") boolean returnsOnly,
            @RequestParam(required = false) ParcelCancellationService.Queue queue,
            @RequestParam(required = false) String warehouse,
            @RequestParam(required = false) String customer,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate dateFrom,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate dateTo) {
        return Result.success(service.list(null, keyword, current, size, returnsOnly, queue, warehouse, customer, dateFrom, dateTo));
    }

    @GetMapping("/admin/ops/parcel-cancellations/{id}/label")
    @PreAuthorize("hasAuthority('MODULE_SHIPPING')")
    public Result<String> label(@PathVariable Long id) {
        return Result.success(service.printableRepackNo(id));
    }

    @PostMapping("/admin/ops/parcel-cancellations/{id}/operate")
    @PreAuthorize("hasAuthority('MODULE_SHIPPING') and (#operation.action() != 'RECEIVE' or hasRole('ADMIN'))")
    public Result<String> operate(@PathVariable Long id, @RequestBody ParcelCancellationService.Operation operation) {
        return Result.success(service.operate(id, SecurityUtil.getCurrentUserId(), operation));
    }
}
