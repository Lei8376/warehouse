package com.warehouse.module.cancellation;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.core.toolkit.support.SFunction;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.warehouse.common.BusinessException;
import com.warehouse.module.cancellation.mapper.ParcelCancellationMapper;
import com.warehouse.integration.huomc.HuoMcBookingGuard;
import com.warehouse.module.adminops.entity.WarehouseConfig;
import com.warehouse.module.adminops.mapper.WarehouseConfigMapper;
import com.warehouse.module.order.entity.*;
import com.warehouse.module.order.mapper.*;
import com.warehouse.module.parcel.entity.Parcel;
import com.warehouse.module.parcel.mapper.ParcelMapper;
import com.warehouse.module.payment.WechatPaymentService;
import com.warehouse.module.shipment.mapper.ShipmentMapper;
import com.warehouse.module.user.mapper.SysUserMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import com.warehouse.module.user.entity.SysUser;
import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class ParcelCancellationService {
    private static final String RETURN = "RETURN";
    private static final String STORE = "STORE";
    private final ParcelCancellationMapper tasks;
    private final ParcelMapper parcels;
    private final PackOrderMapper orders;
    private final PackOrderItemMapper items;
    private final PackOrderBoxMapper boxes;
    private final WarehouseConfigMapper slots;
    private final SysUserMapper users;
    private final ShipmentMapper shipments;
    private final HuoMcBookingGuard bookingGuard;
    private final WechatPaymentService payments;
    private final JdbcTemplate jdbc;

    public record Destination(String recipient, String phone, String address) {}
    public record Selection(Long parcelId, String action) {}
    public record Cancellation(List<Selection> parcels, Destination destination) {}
    public record Instruction(Long parcelId, String trackingNo, String stage) {}
    public record Operation(String action, BigDecimal amount, String reference, String trackingNo,
                            BigDecimal weight) {}

    public List<Instruction> preview(long orderId, long userId) {
        PackOrder order = orders.selectById(orderId);
        validateOrder(order, userId);
        List<PackOrderItem> lines = orderItems(orderId);
        if (lines.isEmpty()) throw new BusinessException("该订单没有包裹");
        Map<Long, Parcel> byId = parcels.selectBatchIds(lines.stream().map(PackOrderItem::getParcelId).toList())
                .stream().collect(Collectors.toMap(Parcel::getId, Function.identity()));
        return lines.stream().map(line -> {
            Parcel parcel = byId.get(line.getParcelId());
            if (parcel == null || !Objects.equals(parcel.getUserId(), userId)) throw new BusinessException("无法核对订单包裹");
            return new Instruction(parcel.getId(), parcel.getWorkTrackingNo(), stage(parcel));
        }).toList();
    }

    @Transactional
    public void cancel(long orderId, long userId, Cancellation request) {
        PackOrder order = orders.selectOne(new LambdaQueryWrapper<PackOrder>().eq(PackOrder::getId, orderId).last("FOR UPDATE"));
        validateOrder(order, userId);
        payments.requireNoPendingAttempt(orderId);
        if (shipments.findLatestByOrderId(orderId) != null || bookingGuard.hasAttempt(orderId)) {
            throw new BusinessException("已有承运商建单记录，请联系人工客服");
        }
        List<PackOrderItem> lines = orderItems(orderId);
        Map<Long, String> options = new HashMap<>();
        if (request.parcels() == null) throw new BusinessException("请选择每件包裹的去向");
        for (Selection choice : request.parcels()) {
            if (choice == null || choice.parcelId() == null || !(STORE.equals(choice.action()) || RETURN.equals(choice.action()))
                    || options.putIfAbsent(choice.parcelId(), choice.action()) != null) {
                throw new BusinessException("每件包裹必须有一个有效去向");
            }
        }
        if (lines.isEmpty() || !options.keySet().equals(lines.stream().map(PackOrderItem::getParcelId).collect(Collectors.toSet()))) {
            throw new BusinessException("请选择订单中每件包裹的去向");
        }
        for (PackOrderItem line : lines) {
            Parcel parcel = lockParcel(line.getParcelId());
            if (!Objects.equals(parcel.getUserId(), userId)) throw new BusinessException("无法核对订单包裹");
            PackOrderBox box = line.getPackedBoxId() == null ? null : boxes.selectById(line.getPackedBoxId());
            plan(parcel, order, box, options.get(parcel.getId()), request.destination());
        }
        orders.update(null, new LambdaUpdateWrapper<PackOrder>().eq(PackOrder::getId, orderId)
                .set(PackOrder::getStatus, PackOrder.Status.CANCELLED)
                .set(PackOrder::getBookingPending, false));
    }

    @Transactional
    public void requestReturn(long parcelId, long userId, Destination destination) {
        Parcel parcel = lockParcel(parcelId);
        if (!Objects.equals(parcel.getUserId(), userId) || !Integer.valueOf(Parcel.Status.IN_STOCK).equals(parcel.getStatus())) {
            throw new BusinessException("只有本人已入库的包裹可以申请退回");
        }
        plan(parcel, null, null, RETURN, destination);
    }

    public enum Queue {
        PENDING("AWAIT_RESTOCK", "AWAIT_REMOVAL", "AWAIT_QUOTE", "AWAIT_PAYMENT", "READY_TO_RETURN"),
        RESTOCK("AWAIT_RESTOCK"),
        RETURNS("AWAIT_REMOVAL", "AWAIT_QUOTE", "AWAIT_PAYMENT", "READY_TO_RETURN"),
        QUOTE("AWAIT_REMOVAL", "AWAIT_QUOTE"), PAYMENT("AWAIT_PAYMENT"), DISPATCH("READY_TO_RETURN"),
        HISTORY("KEPT", "RESTOCKED"), RETURNED("RETURNED");

        private final List<String> statuses;
        Queue(String... statuses) { this.statuses = List.of(statuses); }
    }

    public long pendingCount(String warehouse) {
        return tasks.selectCount(new LambdaQueryWrapper<ParcelCancellation>()
                .eq(warehouse != null && !warehouse.isBlank(), ParcelCancellation::getWarehouseCode, warehouse)
                .in(ParcelCancellation::getStatus, Queue.PENDING.statuses)
                .and(q -> q.ne(ParcelCancellation::getStatus, "AWAIT_PAYMENT")
                        .or().ne(ParcelCancellation::getCustomerPaymentReference, "")));
    }

    public IPage<ParcelCancellation> list(Long userId, String trackingNo, int current, int size, boolean returnsOnly,
                                          Queue queue, String warehouse, String customer, LocalDate from, LocalDate to) {
        SFunction<ParcelCancellation, LocalDateTime> date = queue == Queue.HISTORY || queue == Queue.RETURNED
                ? ParcelCancellation::getCompletedAt
                : ParcelCancellation::getCreatedAt;
        var page = tasks.selectPage(new Page<>(Math.max(1, current), Math.max(1, Math.min(userId == null ? 100 : 50, size))),
                new LambdaQueryWrapper<ParcelCancellation>()
                        .eq(userId != null, ParcelCancellation::getUserId, userId)
                        .eq(warehouse != null && !warehouse.isBlank(), ParcelCancellation::getWarehouseCode, warehouse)
                        .in(queue != null, ParcelCancellation::getStatus, queue == null ? List.of() : queue.statuses)
                        .ge(from != null, date, from == null ? null : from.atStartOfDay())
                        .lt(to != null, date, to == null ? null : to.plusDays(1).atStartOfDay())
                        .apply(customer != null && !customer.isBlank(), """
                                EXISTS (SELECT 1 FROM sys_user u WHERE u.id = parcel_cancellation.user_id AND u.deleted = 0
                                    AND (u.real_name LIKE {0} ESCAPE '=' OR u.username LIKE {0} ESCAPE '='
                                        OR u.customer_code LIKE {0} ESCAPE '='))
                                """, customer == null ? "" : customer.strip().replace("=", "==").replace("%", "=%").replace("_", "=_") + "%")
                        .eq(returnsOnly, ParcelCancellation::getAction, RETURN)
                        .isNotNull(returnsOnly, ParcelCancellation::getRemovedAt)
                        .and(trackingNo != null && !trackingNo.isBlank(), query -> query
                                .like(ParcelCancellation::getTrackingNo, trackingNo)
                                .or().like(ParcelCancellation::getReturnTrackingNo, trackingNo)
                                .or().like(ParcelCancellation::getOrderNo, trackingNo)
                                .or().like(ParcelCancellation::getRepackNo, trackingNo))
                        .orderByDesc(queue == Queue.RETURNED || queue == Queue.HISTORY, ParcelCancellation::getCompletedAt)
                        .orderByDesc(ParcelCancellation::getId));
        if (userId == null && !page.getRecords().isEmpty()) {
            var customerIds = page.getRecords().stream().map(ParcelCancellation::getUserId)
                    .filter(id -> id != null && id > 0).collect(Collectors.toSet());
            var names = customerIds.isEmpty() ? Map.<Long, String>of()
                    : users.selectBatchIds(customerIds).stream().collect(Collectors.toMap(SysUser::getId,
                            u -> u.getRealName() == null || u.getRealName().isBlank() ? u.getUsername() : u.getRealName()));
            page.getRecords().forEach(task -> task.setCustomerName(
                    Objects.equals(task.getUserId(), 0L) ? "无人认领" : task.getUserId() == null ? null : names.get(task.getUserId())));
        }
        return page;
    }

    public record PaymentReport(String reference) {}

    @Transactional
    public void reportPayment(long id, long userId, PaymentReport payment) {
        ParcelCancellation task = tasks.selectOne(new LambdaQueryWrapper<ParcelCancellation>()
                .eq(ParcelCancellation::getId, id).eq(ParcelCancellation::getUserId, userId).last("FOR UPDATE"));
        require(task != null && "AWAIT_PAYMENT".equals(task.getStatus()), "该退货单当前无法提交付款凭证");
        task.setCustomerPaymentReference(requiredText(payment.reference(), 100, "付款凭证号"));
        tasks.updateById(task);
        logTask(task, userId, "USER", "RETURN_PAYMENT_REPORT", "提交退货付款凭证");
    }

    public String printableRepackNo(long id) {
        ParcelCancellation task = tasks.selectById(id);
        require(task != null && task.getRepackNo() != null, "该处理单没有回库标签");
        Parcel parcel = parcels.selectById(task.getParcelId());
        require(parcel != null && task.getRepackNo().equals(parcel.getRepackNo())
                && Integer.valueOf(Parcel.Status.IN_STOCK).equals(parcel.getStatus()), "该回库标签已离开在库状态");
        return task.getRepackNo();
    }

    public record RestockPreview(Long taskId, String warehouseCode, LocalDateTime firstInboundAt, LocalDateTime outboundAt) {}

    public RestockPreview previewRestock(String trackingNo) {
        Parcel parcel = parcels.findByWorkTrackingNo(trackingNo.strip());
        if (parcel == null || !Integer.valueOf(Parcel.Status.RESTOCK_PENDING).equals(parcel.getStatus())) return null;
        ParcelCancellation task = tasks.selectOne(new LambdaQueryWrapper<ParcelCancellation>()
                .eq(ParcelCancellation::getParcelId, parcel.getId())
                .eq(ParcelCancellation::getStatus, "AWAIT_RESTOCK")
                .orderByDesc(ParcelCancellation::getId).last("LIMIT 1"));
        require(task != null, "找不到该包裹的回库任务，请核对退货与回库记录");
        LocalDateTime outboundAt = parcel.getOutboundTime() != null ? parcel.getOutboundTime() : task.getRemovedAt();
        return new RestockPreview(task.getId(), task.getWarehouseCode(), firstInboundAt(parcel), outboundAt);
    }

    private LocalDateTime firstInboundAt(Parcel parcel) {
        LocalDateTime fromLog = jdbc.queryForObject("""
                SELECT MIN(created_at) FROM package_logs WHERE parcel_id = ?
                AND operation_type IN ('PACKAGE_INBOUND', 'FIRST_INBOUND_SNAPSHOT')
                """, LocalDateTime.class, parcel.getId());
        return parcel.getInTime() != null && (fromLog == null || parcel.getInTime().isBefore(fromLog))
                ? parcel.getInTime() : fromLog;
    }

    @Transactional
    public String confirmRestock(long id, long operatorId, String trackingNo, String warehouse, String zoneCode, String rowNo, String shelfNo) {
        return operate(id, operatorId, new Operation("RESTOCK", null, null, trackingNo, null), warehouse, zoneCode, rowNo, shelfNo);
    }

    @Transactional
    public String operate(long id, long operatorId, Operation operation) {
        return operate(id, operatorId, operation, null, null, null, null);
    }

    private String operate(long id, long operatorId, Operation operation, String warehouse, String zoneCode, String rowNo, String shelfNo) {
        ParcelCancellation task = tasks.selectOne(new LambdaQueryWrapper<ParcelCancellation>()
                .eq(ParcelCancellation::getId, id).last("FOR UPDATE"));
        if (task == null) throw new BusinessException("处理单不存在");
        if (warehouse != null) require(warehouse.equals(task.getWarehouseCode()), "请切换到该包裹所在仓库再确认回库");
        Parcel parcel = lockParcel(task.getParcelId());
        LocalDateTime now = LocalDateTime.now();
        require(operation.action() != null, "请选择操作");
        String assignedSlot = null;
        switch (operation.action()) {
            case "QUOTE" -> {
                require(("AWAIT_QUOTE".equals(task.getStatus()) || "AWAIT_REMOVAL".equals(task.getStatus()))
                        && parcel.getStatus() == Parcel.Status.RETURN_PENDING, "当前无法报价");
                BigDecimal amount = operation.amount();
                require(amount != null && amount.signum() > 0 && amount.stripTrailingZeros().scale() <= 2
                        && amount.compareTo(new BigDecimal("9999999999.99")) <= 0, "请输入大于零的退货运费，最多两位小数");
                task.setFreight(amount);
                task.setStatus("AWAIT_PAYMENT");
            }
            case "RECEIVE" -> {
                require("AWAIT_PAYMENT".equals(task.getStatus()) && operation.amount() != null
                        && operation.amount().compareTo(task.getFreight()) == 0, "实收金额必须与退货运费一致");
                task.setPaymentReference(requiredText(operation.reference(), 100, "收款凭证号"));
                task.setPaidAt(now);
                task.setStatus("READY_TO_RETURN");
            }
            case "SHIP" -> {
                require("READY_TO_RETURN".equals(task.getStatus()) && task.getPaidAt() != null
                        && parcel.getStatus() == Parcel.Status.RETURN_PENDING, "须先确认退货运费到账");
                task.setReturnTrackingNo(requiredText(operation.trackingNo(), 100, "退货发货单号"));
                boolean firstRemoval = task.getRemovedAt() == null;
                if (parcel.getShelfNo() != null && !parcel.getShelfNo().isBlank()) releaseSlot(parcel);
                parcels.update(null, updateParcel(parcel).set(Parcel::getStatus, Parcel.Status.RETURNED)
                        .set(Parcel::getShelfNo, null).set(Parcel::getRepackNo, null)
                        .set(firstRemoval, Parcel::getOutboundTime, now)
                        .set(firstRemoval, Parcel::getOutboundOperator, operatorId)
                        .set(firstRemoval, Parcel::getOutboundType, "RETURN"));
                if (firstRemoval) task.setRemovedAt(now);
                task.setStatus("RETURNED");
                task.setCompletedAt(now);
            }
            case "RESTOCK" -> assignedSlot = restock(task, parcel, operatorId, operation, now, zoneCode, rowNo, shelfNo);
            default -> throw new BusinessException("不支持的处理操作");
        }
        task.setOperatorId(operatorId);
        tasks.updateById(task);
        String description = switch (operation.action()) {
            case "QUOTE" -> "退货报价 ¥" + task.getFreight();
            case "RECEIVE" -> "退货确认到账 ¥" + task.getFreight();
            case "SHIP" -> "退货寄出 " + task.getReturnTrackingNo();
            default -> "重新入库 · " + task.getWarehouseCode() + " / " + assignedSlot;
        };
        logTask(task, operatorId, "STAFF", "RETURN_" + operation.action(), description);
        return assignedSlot;
    }

    private String restock(ParcelCancellation task, Parcel parcel, long operatorId, Operation op, LocalDateTime now, String zoneCode, String rowNo, String shelfNo) {
        require("AWAIT_RESTOCK".equals(task.getStatus()) && parcel.getStatus() == Parcel.Status.RESTOCK_PENDING, "当前无法回库");
        String scanned = requiredText(op.trackingNo(), 100, "扫码单号");
        require(scanned.equalsIgnoreCase(task.getTrackingNo()) || scanned.equalsIgnoreCase(parcel.getTrackingNo())
                        || scanned.equalsIgnoreCase(parcel.getRepackNo()) || scanned.equalsIgnoreCase(task.getBoxNo()),
                "扫描的单号与处理单不一致，请核对包裹或成品箱");
        WarehouseConfig slot = slots.selectOne(new LambdaQueryWrapper<WarehouseConfig>()
                .eq(WarehouseConfig::getWarehouseCode, task.getWarehouseCode())
                .eq(WarehouseConfig::getStatus, 1)
                .eq(zoneCode != null && !zoneCode.isBlank(), WarehouseConfig::getZoneCode, zoneCode)
                .eq(rowNo != null && !rowNo.isBlank(), WarehouseConfig::getRowNo, rowNo)
                .eq(shelfNo != null && !shelfNo.isBlank(), WarehouseConfig::getFullSlotCode, shelfNo)
                .apply("""
                        NOT EXISTS (SELECT 1 FROM parcel p WHERE p.deleted = 0 AND p.id <> {0}
                            AND p.warehouse_code = warehouse_config.warehouse_code COLLATE utf8mb4_unicode_ci
                            AND p.shelf_no = warehouse_config.full_slot_code COLLATE utf8mb4_unicode_ci)
                        """, parcel.getId())
                .orderByAsc(WarehouseConfig::getRowNo, WarehouseConfig::getLayerNo,
                        WarehouseConfig::getSlotNo, WarehouseConfig::getId)
                .last("LIMIT 1 FOR UPDATE"));
        require(slot != null, shelfNo != null && !shelfNo.isBlank() ? "该库位不可用，请重新选择"
                : rowNo != null && !rowNo.isBlank() ? "该货架位置已满，请重新选择"
                : zoneCode != null && !zoneCode.isBlank() ? "该区域位置已满，请重新选择" : "当前仓库没有可用库位，请检查库位或稍后重试");
        String code = slot.getFullSlotCode();
        String repackNo = "PACKED".equals(task.getStage()) ? allocateRepackNo(parcel.getUserId()) : parcel.getRepackNo();
        slots.update(null, new LambdaUpdateWrapper<WarehouseConfig>().eq(WarehouseConfig::getId, slot.getId())
                .set(WarehouseConfig::getStatus, 2));
        if (parcel.getInTime() != null) {
            jdbc.update("""
                    INSERT INTO package_logs (parcel_id, tracking_no, operation_type, description, operator_id, created_at)
                    SELECT ?, ?, 'FIRST_INBOUND_SNAPSHOT', '保留原入库时间', ?, ?
                    WHERE NOT EXISTS (SELECT 1 FROM package_logs WHERE parcel_id = ?
                        AND operation_type IN ('PACKAGE_INBOUND', 'FIRST_INBOUND_SNAPSHOT') AND created_at <= ?)
                    """, parcel.getId(), parcel.getTrackingNo(), operatorId, parcel.getInTime(), parcel.getId(), parcel.getInTime());
        }
        parcels.update(null, updateParcel(parcel).set(Parcel::getStatus, Parcel.Status.IN_STOCK)
                .set(Parcel::getShelfNo, code).set(Parcel::getPreferredSlotCode, null).set(Parcel::getRepackNo, repackNo)
                .set(Parcel::getInTime, now)
                .set(Parcel::getInOperator, operatorId).set(Parcel::getOutboundTime, null)
                .set(Parcel::getOutboundType, null).set(Parcel::getOutboundOperator, null));
        task.setRepackNo(repackNo);
        task.setStatus("RESTOCKED");
        task.setCompletedAt(now);
        return code;
    }

    private String allocateRepackNo(long userId) {
        String username = users.selectById(userId).getUsername();
        String letters = username.toLowerCase(Locale.ROOT).replaceAll("[^a-z]", "");
        String prefix = letters.length() >= 2 ? letters.substring(0, 2) : (letters + "pk").substring(0, 2);
        jdbc.update("INSERT IGNORE INTO parcel_repack_prefix(prefix) VALUES (?)", prefix);
        jdbc.queryForObject("SELECT prefix FROM parcel_repack_prefix WHERE prefix=? FOR UPDATE", String.class, prefix);
        for (int number = 1; number <= 999999; number++) {
            String code = prefix + "-" + number;
            if (jdbc.queryForList("SELECT id FROM parcel WHERE tracking_no=? OR repack_no=? FOR UPDATE", Long.class, code, code).isEmpty()) {
                return code;
            }
        }
        throw new BusinessException("当前客户前缀没有可用回库单号");
    }

    private void plan(Parcel parcel, PackOrder order, PackOrderBox box, String action, Destination destination) {
        String stage = stage(parcel);
        ParcelCancellation task = new ParcelCancellation();
        task.setParcelId(parcel.getId());
        task.setUserId(parcel.getUserId());
        if (order != null) {
            task.setOrderId(order.getId());
            task.setOrderNo(order.getOrderNo());
        }
        task.setTrackingNo(parcel.getWorkTrackingNo());
        task.setBoxNo(box == null ? null : box.getBoxNo());
        task.setWarehouseCode(parcel.getWarehouseCode());
        task.setStage(stage);
        task.setAction(action);
        boolean onShelf = "ON_SHELF".equals(stage);
        int nextStatus;
        LocalDateTime now = LocalDateTime.now();
        if (RETURN.equals(action)) {
            require(destination != null, "请填写退货收件信息");
            task.setRecipient(requiredText(destination.recipient(), 100, "退货收件人"));
            task.setPhone(requiredText(destination.phone(), 32, "退货电话"));
            task.setAddress(requiredText(destination.address(), 500, "退货地址"));
            require(task.getPhone().matches("[+0-9() -]{5,32}") && task.getPhone().chars().filter(Character::isDigit).count() >= 5, "请输入有效的退货电话");
            task.setStatus("AWAIT_QUOTE");
            if (!onShelf) task.setRemovedAt(parcel.getOutboundTime() == null ? now : parcel.getOutboundTime());
            nextStatus = Parcel.Status.RETURN_PENDING;
        } else if (onShelf) {
            task.setStatus("KEPT");
            task.setCompletedAt(now);
            nextStatus = Parcel.Status.IN_STOCK;
        } else {
            task.setStatus("AWAIT_RESTOCK");
            nextStatus = Parcel.Status.RESTOCK_PENDING;
        }
        parcels.update(null, updateParcel(parcel).set(Parcel::getStatus, nextStatus)
                .set(nextStatus == Parcel.Status.RESTOCK_PENDING, Parcel::getShelfNo, null)
                .set(nextStatus == Parcel.Status.RESTOCK_PENDING, Parcel::getPreferredSlotCode, null));
        tasks.insert(task);
        logTask(task, task.getUserId(), "USER", "CANCELLATION_" + task.getStatus(),
                RETURN.equals(action) ? "申请退货" : "KEPT".equals(task.getStatus()) ? "取消订单，包裹留仓" : "申请回库");
    }

    private void logTask(ParcelCancellation task, long actor, String role, String type, String message) {
        jdbc.update("""
                INSERT INTO package_logs (parcel_id, tracking_no, operation_type, description, operator_id, operator_role, created_at)
                VALUES (?, ?, ?, ?, ?, ?, CURRENT_TIMESTAMP)
                """, task.getParcelId(), task.getTrackingNo(), type, message, actor, role);
    }

    private List<PackOrderItem> orderItems(long id) {
        return items.selectList(new LambdaQueryWrapper<PackOrderItem>().eq(PackOrderItem::getOrderId, id)
                .orderByAsc(PackOrderItem::getParcelId));
    }

    private void validateOrder(PackOrder order, long userId) {
        require(order != null && Objects.equals(order.getUserId(), userId), "订单不存在");
        require(Integer.valueOf(PackOrder.PayStatus.UNPAID).equals(order.getPayStatus())
                && Set.of(PackOrder.Status.PENDING_PICK, PackOrder.Status.PENDING_PACK,
                PackOrder.Status.PENDING_QUOTE, PackOrder.Status.PENDING_PAY).contains(order.getStatus()), "该订单须联系人工客服处理");
    }

    private String stage(Parcel parcel) {
        return switch (parcel.getStatus()) {
            case Parcel.Status.PENDING_PICK, Parcel.Status.IN_STOCK -> {
                require(parcel.getShelfNo() != null && !parcel.getShelfNo().isBlank(), "包裹库位缺失，请联系仓库核对");
                yield "ON_SHELF";
            }
            case Parcel.Status.PICKED, Parcel.Status.PENDING_PACK -> "PICKED";
            case Parcel.Status.PACKED -> "PACKED";
            default -> throw new BusinessException("包裹状态已变化，请刷新或联系仓库");
        };
    }

    private Parcel lockParcel(long id) {
        Parcel parcel = parcels.selectOne(new LambdaQueryWrapper<Parcel>().eq(Parcel::getId, id).last("FOR UPDATE"));
        require(parcel != null, "包裹不存在");
        return parcel;
    }

    private void releaseSlot(Parcel parcel) {
        slots.update(null, new LambdaUpdateWrapper<WarehouseConfig>()
                .eq(WarehouseConfig::getWarehouseCode, parcel.getWarehouseCode())
                .eq(WarehouseConfig::getFullSlotCode, parcel.getShelfNo())
                .eq(WarehouseConfig::getStatus, 2).set(WarehouseConfig::getStatus, 1));
    }

    private LambdaUpdateWrapper<Parcel> updateParcel(Parcel parcel) {
        return new LambdaUpdateWrapper<Parcel>().eq(Parcel::getId, parcel.getId());
    }

    private String requiredText(String value, int max, String label) {
        require(value != null && !value.isBlank() && value.strip().length() <= max, "请填写有效的" + label);
        return value.strip();
    }

    private void require(boolean valid, String message) {
        if (!valid) throw new BusinessException(message);
    }
}
