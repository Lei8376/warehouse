package com.warehouse.module.wms.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.warehouse.module.order.entity.PackOrder;
import com.warehouse.module.order.mapper.PackOrderMapper;
import com.warehouse.module.wms.dto.AssignShipmentRequest;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
@Slf4j
@RequiredArgsConstructor
public class PaidShipmentWorker {
    private final PackOrderMapper orders;
    private final WmsService wms;

    // The payment transaction only queues work. assignShipment rechecks under the order lock.
    @Scheduled(fixedDelay = 2000)
    public void bookPaidOrders() {
        var pending = orders.selectList(new LambdaQueryWrapper<PackOrder>()
                .select(PackOrder::getId)
                .eq(PackOrder::getBookingPending, true)
                .eq(PackOrder::getStatus, PackOrder.Status.PENDING_SHIP)
                .eq(PackOrder::getPayStatus, PackOrder.PayStatus.PAID)
                .orderByAsc(PackOrder::getId).last("LIMIT 10"));
        for (PackOrder order : pending) {
            var request = new AssignShipmentRequest();
            request.setOrderId(order.getId());
            try {
                wms.assignShipment(request, null);
            } catch (RuntimeException e) {
                // Leave uncertain bookings for reconciliation by order number, never blind retries.
                log.warn("订单 {} 自动建单未确认，请在发货页补查", order.getId(), e);
                orders.update(null, new LambdaUpdateWrapper<PackOrder>()
                        .eq(PackOrder::getId, order.getId()).eq(PackOrder::getBookingPending, true)
                        .set(PackOrder::getBookingPending, false));
            }
        }
    }
}
