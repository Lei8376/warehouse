package com.warehouse.module.adminops.service.impl;

import com.warehouse.module.adminops.dto.StockScope;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.warehouse.integration.huomc.HuoMcShipmentDetails;
import com.warehouse.module.order.dto.CustomerShippingDeclaration;
import com.warehouse.integration.provider.HuoMcLogisticsProvider;
import jakarta.validation.Validator;
import cn.hutool.json.JSONUtil;
import com.warehouse.module.abnormal.entity.AbnormalTicket;
import com.warehouse.module.abnormal.dto.CreateAbnormalDTO;
import com.warehouse.module.abnormal.service.AbnormalService;
import com.warehouse.module.abnormal.mapper.AbnormalTicketMapper;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.warehouse.common.BusinessException;
import com.warehouse.common.ErrorCode;
import com.warehouse.module.adminops.dto.AdminCreatePackageRequest;
import com.warehouse.module.adminops.dto.BulkWaybillActionRequest;
import com.warehouse.module.adminops.dto.InboundPackageRequest;
import com.warehouse.module.adminops.dto.ManualPickOrderCreateRequest;
import com.warehouse.module.adminops.dto.OperationLogRequest;
import com.warehouse.module.adminops.dto.OrderPackCompleteRequest;
import com.warehouse.module.adminops.dto.OrderPickAddRequest;
import com.warehouse.module.adminops.dto.OrderPickBatchStatusRequest;
import com.warehouse.module.adminops.dto.OrderPickDeleteRequest;
import com.warehouse.module.adminops.dto.OrderPickScanRequest;
import com.warehouse.module.adminops.dto.OrderPickUpdateRequest;
import com.warehouse.module.adminops.dto.OrderQuoteConfirmRequest;
import com.warehouse.module.adminops.dto.OrderPaymentReceiptRequest;
import com.warehouse.module.adminops.dto.OutboundRequest;
import com.warehouse.module.adminops.dto.PackageOutboundModifyRequest;
import com.warehouse.module.adminops.dto.PackageBatchDeleteRequest;
import com.warehouse.module.adminops.dto.PackageSignRequest;
import com.warehouse.module.adminops.dto.PackageTransferRequest;
import com.warehouse.module.address.entity.ReceiverAddress;
import com.warehouse.module.address.service.AddressService;
import com.warehouse.module.order.dto.CreateOrderDTO;
import com.warehouse.module.order.service.OrderService;
import com.warehouse.module.adminops.dto.StockActionRequest;
import com.warehouse.module.adminops.dto.StockPickRequest;
import com.warehouse.module.order.vo.OrderVO;
import com.warehouse.module.adminops.dto.WarehouseConfigSaveRequest;
import com.warehouse.module.adminops.entity.OperationLog;
import com.warehouse.module.adminops.entity.BoxSpec;
import com.warehouse.module.adminops.entity.ShippingRoute;
import com.warehouse.module.adminops.entity.PackServiceFee;
import com.warehouse.module.adminops.entity.InsuranceConfig;
import com.warehouse.module.adminops.entity.WarehouseConfig;
import com.warehouse.module.adminops.mapper.OperationLogMapper;
import com.warehouse.module.adminops.mapper.BoxSpecMapper;
import com.warehouse.module.adminops.mapper.ShippingRouteMapper;
import com.warehouse.module.adminops.mapper.RoutePriceRangeMapper;
import com.warehouse.module.adminops.mapper.PackServiceFeeMapper;
import com.warehouse.module.adminops.mapper.InsuranceConfigMapper;
import com.warehouse.module.adminops.mapper.WarehouseConfigMapper;
import com.warehouse.module.adminops.mapper.WarehouseMapper;
import com.warehouse.module.adminops.entity.Warehouse;
import com.warehouse.module.adminops.service.AdminOpsService;
import com.warehouse.module.adminops.service.WarehouseWorkflow;
import com.warehouse.module.adminops.vo.AdminOrderListVO;
import com.warehouse.module.adminops.vo.AdminPackageVO;
import com.warehouse.module.adminops.vo.AdminWaybillVO;
import com.warehouse.module.adminops.vo.OrderPackDetailVO;
import com.warehouse.module.adminops.vo.OrderPickDetailVO;
import com.warehouse.module.adminops.vo.OrderQuoteDetailVO;
import com.warehouse.module.adminops.vo.StockRemovalRecord;
import com.warehouse.module.agent.entity.UserAgentBind;
import com.warehouse.module.agent.mapper.UserAgentBindMapper;
import com.warehouse.module.channel.entity.LogisticsChannel;
import com.warehouse.module.channel.mapper.LogisticsChannelMapper;
import com.warehouse.module.order.entity.PackOrder;
import com.warehouse.module.order.entity.PackOrderBox;
import com.warehouse.module.order.entity.PackOrderFee;
import com.warehouse.module.order.entity.PackOrderItem;
import com.warehouse.module.order.entity.OrderPickTask;
import com.warehouse.module.order.entity.OrderLogEntry;
import com.warehouse.module.order.entity.PackageLogEntry;
import com.warehouse.module.order.mapper.PackOrderBoxMapper;
import com.warehouse.module.order.mapper.PackOrderFeeMapper;
import com.warehouse.module.order.mapper.PackOrderItemMapper;
import com.warehouse.module.order.mapper.PackOrderMapper;
import com.warehouse.module.order.mapper.OrderPickTaskMapper;
import com.warehouse.module.order.mapper.OrderLogEntryMapper;
import com.warehouse.module.order.mapper.PackageLogEntryMapper;
import com.warehouse.module.parcel.entity.Parcel;
import com.warehouse.module.parcel.mapper.ParcelMapper;
import com.warehouse.module.shipment.entity.Shipment;
import com.warehouse.module.payment.WechatPaymentService;
import com.warehouse.module.notice.QuoteNoticeService;
import com.warehouse.module.shipment.mapper.ShipmentMapper;
import com.warehouse.module.tracking.entity.ShipmentTrack;
import com.warehouse.module.tracking.mapper.ShipmentTrackMapper;
import com.warehouse.module.user.entity.SysUser;
import com.warehouse.module.user.mapper.SysUserMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.Objects;

@Service
@RequiredArgsConstructor
public class AdminOpsServiceImpl implements AdminOpsService {

    private static final String STOCK_REMOVE = "STOCK_REMOVE";
    private static final DateTimeFormatter DATE_TIME_FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    private final ParcelMapper parcelMapper;
    private final AbnormalTicketMapper abnormalTicketMapper;
    private final AbnormalService abnormalService;
    private final AddressService addressService;
    private final OrderService orderService;
    private final WarehouseWorkflow warehouseWorkflow;
    private final com.warehouse.module.adminops.service.RouteCatalog routeCatalog;
    private final com.warehouse.module.adminops.mapper.WarehouseWorkflowMapper workflowSettings;
    private final ObjectMapper objectMapper;
    private final Validator validator;
    private final SysUserMapper sysUserMapper;
    private final UserAgentBindMapper userAgentBindMapper;
    private final PackOrderMapper packOrderMapper;
    private final PackOrderItemMapper packOrderItemMapper;
    private final PackOrderBoxMapper packOrderBoxMapper;
    private final PackOrderFeeMapper packOrderFeeMapper;
    private final OrderPickTaskMapper orderPickTaskMapper;
    private final OrderLogEntryMapper orderLogEntryMapper;
    private final PackageLogEntryMapper packageLogEntryMapper;
    private final HuoMcLogisticsProvider huoMcProvider;
    private final ShipmentMapper shipmentMapper;
    private final WechatPaymentService wechatPayments;
    private final QuoteNoticeService quoteNotices;
    private final ShipmentTrackMapper shipmentTrackMapper;
    private final LogisticsChannelMapper channelMapper;
    private final WarehouseConfigMapper warehouseConfigMapper;
    private final WarehouseMapper warehouseMapper;
    private final OperationLogMapper operationLogMapper;
    private final BoxSpecMapper boxSpecMapper;
    private final ShippingRouteMapper shippingRouteMapper;
    private final RoutePriceRangeMapper routePriceRangeMapper;
    private final PackServiceFeeMapper packServiceFeeMapper;
    private final InsuranceConfigMapper insuranceConfigMapper;

    @Override
    public IPage<AdminWaybillVO> pageWaybills(Integer current, Integer size, Integer status, String keyword) {
        Page<Parcel> page = new Page<>(current, size);
        LambdaQueryWrapper<Parcel> wrapper = new LambdaQueryWrapper<Parcel>()
                .eq(status != null, Parcel::getStatus, status)
                .and(StringUtils.hasText(keyword), q -> q
                        .like(Parcel::getTrackingNo, keyword)
                        .or().like(Parcel::getRepackNo, keyword)
                        .or().like(Parcel::getSystemNo, keyword)
                        .or().like(Parcel::getCustomerCode, keyword)
                        .or().like(Parcel::getProviderWaybillNo, keyword)
                        .or().like(Parcel::getChannelWaybillNo, keyword)
                        .or().like(Parcel::getReceiverName, keyword))
                .orderByDesc(Parcel::getCreatedAt);

        Page<Parcel> parcelPage = parcelMapper.selectPage(page, wrapper);
        Page<AdminWaybillVO> result = new Page<>(parcelPage.getCurrent(), parcelPage.getSize(), parcelPage.getTotal());
        fillLegacyIssueDescriptions(parcelPage.getRecords());
        result.setRecords(parcelPage.getRecords().stream().map(this::toWaybillVO).toList());
        return result;
    }

    @Override
    public IPage<AdminPackageVO> pagePackages(Integer current, Integer size, Integer status, boolean outboundOnly, String keyword, String searchType, LocalDate dateFrom, LocalDate dateTo, String trackingNo, Long customerId, String customerKeyword, String warehouseCode, String shelfNo, boolean unclaimed, StockScope scope) {
        Page<Parcel> page = new Page<>(current, size);
        LambdaQueryWrapper<Parcel> wrapper = new LambdaQueryWrapper<>();
        if (outboundOnly) {
            // 已出库：只看真正出库和已发货
            wrapper.in(Parcel::getStatus,
                    Parcel.Status.OUT_STOCK,
                    Parcel.Status.SHIPPED);
        } else {
            wrapper.eq(status != null, Parcel::getStatus, status);
        }
        wrapper.and(StringUtils.hasText(trackingNo), q -> q.eq(Parcel::getTrackingNo, trackingNo.strip())
                .or().eq(Parcel::getRepackNo, trackingNo.strip()));
        wrapper.eq(customerId != null, Parcel::getUserId, customerId);
        wrapper.eq(StringUtils.hasText(warehouseCode), Parcel::getWarehouseCode,
                warehouseCode == null ? null : warehouseCode.strip());
        applyStockFilters(wrapper, shelfNo, unclaimed, customerKeyword, scope);
        if (StringUtils.hasText(keyword)) {
            String normalizedType = StringUtils.hasText(searchType) ? searchType.trim().toLowerCase() : "";
            List<Long> matchedUserIds = new ArrayList<>();
            if ("customer".equals(normalizedType) || normalizedType.isEmpty()) {
                LambdaQueryWrapper<SysUser> userWrapper = new LambdaQueryWrapper<SysUser>()
                        .eq(SysUser::getDeleted, 0)
                        .and(q -> q.like(SysUser::getUsername, keyword)
                                .or().like(SysUser::getRealName, keyword)
                                .or().like(SysUser::getCustomerCode, keyword));
                if (keyword.matches("\\d+")) {
                    userWrapper.or().eq(SysUser::getId, Long.parseLong(keyword));
                }
                matchedUserIds = sysUserMapper.selectList(userWrapper).stream().map(SysUser::getId).toList();
            }

            switch (normalizedType) {
                case "tracking_exact" -> wrapper.and(q -> q.eq(Parcel::getTrackingNo, keyword).or().eq(Parcel::getRepackNo, keyword));
                case "tracking_prefix" -> wrapper.apply("(tracking_no LIKE CONCAT({0}, '%') ESCAPE '=' OR repack_no LIKE CONCAT({0}, '%') ESCAPE '=')",
                        keyword.replace("=", "==").replace("%", "=%").replace("_", "=_"));
                case "tracking" -> wrapper.and(q -> q
                        .like(Parcel::getTrackingNo, keyword)
                        .or().like(Parcel::getRepackNo, keyword)
                        .or().like(Parcel::getSystemNo, keyword)
                        .or().like(Parcel::getProviderWaybillNo, keyword)
                        .or().like(Parcel::getChannelWaybillNo, keyword));
                case "customer" -> {
                    List<Long> finalMatchedUserIds = matchedUserIds;
                    wrapper.and(q -> q
                            .in(!finalMatchedUserIds.isEmpty(), Parcel::getUserId, finalMatchedUserIds)
                            .or().like(Parcel::getCustomerCode, keyword)
                            .or().like(Parcel::getReceiverName, keyword));
                }
                case "goods" -> wrapper.and(q -> q
                        .like(Parcel::getGoodsName, keyword)
                        .or().like(Parcel::getInternalRemark, keyword)
                        .or().like(Parcel::getRemark, keyword));
                default -> {
                    List<Long> finalMatchedUserIds = matchedUserIds;
                    wrapper.and(q -> q
                            .like(Parcel::getTrackingNo, keyword)
                        .or().like(Parcel::getRepackNo, keyword)
                            .or().like(Parcel::getSystemNo, keyword)
                            .or().like(Parcel::getCustomerCode, keyword)
                            .or().like(Parcel::getGoodsName, keyword)
                            .or().like(Parcel::getReceiverName, keyword)
                            .or().in(!finalMatchedUserIds.isEmpty(), Parcel::getUserId, finalMatchedUserIds));
                }
            }
        }

        if (dateFrom != null || dateTo != null) {
            if (outboundOnly) {
                if (dateFrom != null) wrapper.ge(Parcel::getOutboundTime, dateFrom.atStartOfDay());
                if (dateTo != null) wrapper.le(Parcel::getOutboundTime, dateTo.atTime(23, 59, 59));
            } else if (status != null && status == Parcel.Status.IN_STOCK) {
                if (dateFrom != null) wrapper.ge(Parcel::getInTime, dateFrom.atStartOfDay());
                if (dateTo != null) wrapper.lt(Parcel::getInTime, dateTo.plusDays(1).atStartOfDay());
            } else {
                if (dateFrom != null) wrapper.ge(Parcel::getCreatedAt, dateFrom.atStartOfDay());
                if (dateTo != null) wrapper.le(Parcel::getCreatedAt, dateTo.atTime(23, 59, 59));
            }
        }
        wrapper.orderByDesc(Parcel::getCreatedAt);
        Page<Parcel> parcelPage = parcelMapper.selectPage(page, wrapper);
        Page<AdminPackageVO> result = new Page<>(parcelPage.getCurrent(), parcelPage.getSize(), parcelPage.getTotal());
        result.setRecords(parcelPage.getRecords().stream().map(this::toPackageVO).toList());
        return result;
    }

    @Override
    public Map<String, Long> workCounts(String warehouseCode) {
        Map<String, Long> counts = new HashMap<>();
        counts.put("package-sign", parcelMapper.selectCount(new LambdaQueryWrapper<Parcel>().eq(Parcel::getStatus, Parcel.Status.PENDING_SIGN)));
        counts.put("package-inbound", parcelMapper.selectCount(new LambdaQueryWrapper<Parcel>().eq(Parcel::getStatus, Parcel.Status.PENDING_IN)));
        // Packed orders only require action here until quotation. Shipping and receipts have their own queues.
        counts.put("packing", packOrderMapper.selectCount(new LambdaQueryWrapper<PackOrder>()
                .eq(PackOrder::getStatus, PackOrder.Status.PENDING_QUOTE)
                .gt(PackOrder::getBoxCount, 0)));
        Map.of("order-list", "PICK_PACK_QUEUE", "quote-queue", "PENDING_QUOTE",
                "payment-queue", "PENDING_CONFIRM", "shipment", "READY_TO_SHIP").forEach((path, queue) ->
                counts.put(path, packOrderMapper.selectCount(new LambdaQueryWrapper<PackOrder>()
                        .in(PackOrder::getStatus, resolveOrderStatuses(queue))
                        .eq("order-list".equals(path) && StringUtils.hasText(warehouseCode), PackOrder::getWarehouseCode, warehouseCode)
                        .eq("READY_TO_SHIP".equals(queue), PackOrder::getPayStatus, PackOrder.PayStatus.PAID))));
        return counts;
    }

    @Override
    public List<Map<String, Object>> stockCustomers(String prefix, String warehouseCode) {
        if (!StringUtils.hasText(prefix)) return List.of();
        String like = prefix.strip().replace("=", "==").replace("%", "=%").replace("_", "=_") + "%";
        var query = new LambdaQueryWrapper<SysUser>().select(SysUser::getId, SysUser::getUsername,
                        SysUser::getRealName, SysUser::getCustomerCode)
                .eq(SysUser::getRole, "USER")
                .apply("(username LIKE {0} ESCAPE '=' OR real_name LIKE {0} ESCAPE '=' OR customer_code LIKE {0} ESCAPE '=')", like);
        String exists = "EXISTS (SELECT 1 FROM parcel p WHERE p.user_id=sys_user.id AND p.deleted=0 AND p.status=20";
        if (StringUtils.hasText(warehouseCode)) query.apply(exists + " AND p.warehouse_code={0})", warehouseCode);
        else query.apply(exists + ")");
        return sysUserMapper.selectList(query.orderByAsc(SysUser::getUsername).last("LIMIT 15")).stream()
                .map(u -> Map.<String, Object>of("id", u.getId(), "name", defaultString(u.getRealName(), u.getUsername()),
                        "username", u.getUsername(), "code", defaultString(u.getCustomerCode(), ""))).toList();
    }

    @Override
    public Map<String, Long> stockCounts(StockScope scope, String warehouseCode, String customerKeyword,
                                         String shelfNo, LocalDate dateFrom, LocalDate dateTo, String trackingNo) {
        scope.setIssues(false);
        var query = new LambdaQueryWrapper<Parcel>().eq(Parcel::getStatus, Parcel.Status.IN_STOCK)
                .eq(StringUtils.hasText(warehouseCode), Parcel::getWarehouseCode, warehouseCode)
                .and(StringUtils.hasText(trackingNo), q -> q.eq(Parcel::getTrackingNo, trackingNo).or().eq(Parcel::getRepackNo, trackingNo));
        applyStockFilters(query, shelfNo, false, customerKeyword, scope);
        if (dateFrom != null) query.ge(Parcel::getInTime, dateFrom.atStartOfDay());
        if (dateTo != null) query.lt(Parcel::getInTime, dateTo.plusDays(1).atStartOfDay());
        return Map.of("all", parcelMapper.selectCount(query),
                "unclaimed", parcelMapper.selectCount(query.clone().eq(Parcel::getUserId, 0L)),
                "issues", parcelMapper.selectCount(query.clone().eq(Parcel::getIsAbnormal, 1)));
    }

    private void applyStockFilters(LambdaQueryWrapper<Parcel> wrapper, String shelfNo, boolean unclaimed,
                                   String customerKeyword, StockScope scope) {
        wrapper.eq(scope.isIssues(), Parcel::getIsAbnormal, 1);
        wrapper.eq(scope.getSelectedCustomer() != null, Parcel::getUserId, scope.getSelectedCustomer());
        if (scope.isNoZone() || StringUtils.hasText(scope.getZoneCode())) {
            String slot = "EXISTS (SELECT 1 FROM warehouse_config s WHERE s.warehouse_code COLLATE utf8mb4_unicode_ci=parcel.warehouse_code AND s.full_slot_code COLLATE utf8mb4_unicode_ci=parcel.shelf_no AND ";
            if (scope.isNoZone()) wrapper.apply(slot + "COALESCE(s.zone_code,'')='')");
            else wrapper.apply(slot + "s.zone_code={0})", scope.getZoneCode());
            if (StringUtils.hasText(scope.getPosition())) {
                if (!scope.getPosition().matches("[0-9-]{1,32}")) throw new BusinessException("库位请输入数字或短横线");
                wrapper.apply("REPLACE(parcel.shelf_no,'-','') LIKE {0}", "%" + scope.getPosition().replace("-", "") + "%");
            }
        }
        wrapper.eq(StringUtils.hasText(shelfNo), Parcel::getShelfNo, shelfNo == null ? null : shelfNo.strip());
        wrapper.eq(unclaimed, Parcel::getUserId, 0L);
        if (StringUtils.hasText(customerKeyword)) {
            String customer = customerKeyword.strip();
            String prefix = customer.replace("=", "==").replace("%", "=%").replace("_", "=_") + "%";
            wrapper.apply("""
                    EXISTS (SELECT 1 FROM sys_user u WHERE u.id = parcel.user_id AND u.deleted = 0
                        AND (u.customer_code LIKE {0} ESCAPE '=' OR u.real_name LIKE {0} ESCAPE '='
                             OR u.username LIKE {0} ESCAPE '='))
                    """, prefix);
        }
    }

    @Override
    public IPage<StockRemovalRecord> pageStockRemovals(Integer current, Integer size, String trackingNo, String warehouse,
                                                     String customer, LocalDate dateFrom, LocalDate dateTo) {
        var query = new LambdaQueryWrapper<PackageLogEntry>()
                .eq(PackageLogEntry::getOperationType, STOCK_REMOVE)
                .apply(StringUtils.hasText(warehouse), "JSON_UNQUOTE(JSON_EXTRACT(extra_json, '$.warehouseCode')) = {0}", warehouse)
                .like(StringUtils.hasText(trackingNo), PackageLogEntry::getTrackingNo,
                        trackingNo == null ? null : trackingNo.strip())
                .ge(dateFrom != null, PackageLogEntry::getCreatedAt, dateFrom == null ? null : dateFrom.atStartOfDay())
                .lt(dateTo != null, PackageLogEntry::getCreatedAt, dateTo == null ? null : dateTo.plusDays(1).atStartOfDay())
                .orderByDesc(PackageLogEntry::getId);
        if (StringUtils.hasText(customer)) {
            String prefix = customer.strip().replace("=", "==").replace("%", "=%").replace("_", "=_") + "%";
            query.apply("""
                    (JSON_UNQUOTE(JSON_EXTRACT(extra_json, '$.customerName')) LIKE {0} ESCAPE '='
                     OR EXISTS (SELECT 1 FROM sys_user u WHERE u.id = COALESCE(
                            CAST(JSON_UNQUOTE(JSON_EXTRACT(package_logs.extra_json, '$.customerId')) AS UNSIGNED),
                            (SELECT p.user_id FROM parcel p WHERE p.id = package_logs.parcel_id))
                         AND u.deleted = 0 AND (u.customer_code LIKE {0} ESCAPE '=' OR u.real_name LIKE {0} ESCAPE '='
                             OR u.username LIKE {0} ESCAPE '=')))
                    """, prefix);
        }
        return packageLogEntryMapper.selectPage(new Page<>(Math.max(1, current), Math.min(100, Math.max(1, size))), query)
                .convert(log -> {
                    var details = JSONUtil.parseObj(log.getExtraJson());
                    return new StockRemovalRecord(log.getId(), log.getTrackingNo(), details.getStr("customerName"),
                            details.getStr("reason"), log.getCreatedAt());
                });
    }

    @Override
    public List<ReceiverAddress> stockPickAddresses(Long parcelId) {
        Parcel parcel = getParcel(parcelId);
        if (parcel.getUserId() == null || parcel.getUserId() <= 0
                || !Integer.valueOf(Parcel.Status.IN_STOCK).equals(parcel.getStatus())) {
            throw new BusinessException("请选择已认领的在库包裹");
        }
        return addressService.listByUser(parcel.getUserId());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public OrderVO submitStockPick(StockPickRequest request, Long operatorId, String operatorRole) {
        if ((request.addressId() == null) == (request.newAddress() == null)) {
            throw new BusinessException("请选择地址簿地址或填写一个新地址");
        }
        List<Parcel> parcels = lockBatchPackages(request.parcelIds());
        if (parcels.stream().anyMatch(parcel -> !request.customerId().equals(parcel.getUserId()))) {
            throw new BusinessException("请为同一客户的包裹提交拣货申请");
        }
        String warehouseCode = parcels.getFirst().getWarehouseCode();
        if (parcels.stream().anyMatch(parcel -> !java.util.Objects.equals(warehouseCode, parcel.getWarehouseCode()))) {
            throw new BusinessException("请按仓库分别提交拣货申请");
        }
        Long addressId = request.addressId();
        if (request.newAddress() != null) {
            request.newAddress().setIsDefault(0);
            addressId = addressService.add(request.customerId(), request.newAddress()).getId();
        }
        CreateOrderDTO orderRequest = new CreateOrderDTO();
        orderRequest.setParcelIds(request.parcelIds());
        orderRequest.setAddressId(addressId);
        orderRequest.setChannelId(request.channelId());
        orderRequest.setDeclaration(request.declaration());
        OrderVO order = orderService.createAdminOrder(request.customerId(), warehouseCode, orderRequest);
        writeLog("ORDER_ADMIN_APPLY", "ORDER", order.getId().toString(), order.getOrderNo(), "后台代客户提交拣货申请",
                Map.of("parcelIds", request.parcelIds()), operatorId, operatorRole);
        return order;
    }

    @Override
    public AdminPackageVO locatePackage(String trackingNo) {
        Parcel parcel = getParcelByTrackingNo(trackingNo.strip());
        fillLegacyIssueDescriptions(List.of(parcel));
        return toPackageVO(parcel);
    }

    @Override
    public List<Map<String, Object>> stockRack(StockScope scope, String warehouseCode, String shelfNo, boolean unclaimed,
                                               String customerKeyword, LocalDate dateFrom, LocalDate dateTo) {
        if (!StringUtils.hasText(warehouseCode)) throw new BusinessException("请先选择仓库");
        java.util.Set<Long> matching = null;
        if (scope.isIssues() || scope.isNoZone() || StringUtils.hasText(scope.getZoneCode()) || scope.getSelectedCustomer() != null || StringUtils.hasText(shelfNo) || unclaimed || StringUtils.hasText(customerKeyword) || dateFrom != null || dateTo != null) {
            LambdaQueryWrapper<Parcel> query = new LambdaQueryWrapper<Parcel>()
                    .select(Parcel::getId).eq(Parcel::getWarehouseCode, warehouseCode)
                    .eq(Parcel::getStatus, Parcel.Status.IN_STOCK);
            applyStockFilters(query, shelfNo, unclaimed, customerKeyword, scope);
            if (dateFrom != null) query.ge(Parcel::getInTime, dateFrom.atStartOfDay());
            if (dateTo != null) query.lt(Parcel::getInTime, dateTo.plusDays(1).atStartOfDay());
            matching = parcelMapper.selectList(query).stream().map(Parcel::getId).collect(java.util.stream.Collectors.toSet());
        }
        List<Map<String, Object>> slots = listSlotsWithOccupancy(warehouseCode);
        for (Map<String, Object> slot : slots) {
            slot.put("matched", matching == null || matching.contains(slot.get("parcelId")));
        }
        return slots;
    }

    private static String orderSearchPrefix(String value) {
        return value.strip().replace("=", "==").replace("%", "=%").replace("_", "=_") + "%";
    }

    private void applyPickingLocationFilter(LambdaQueryWrapper<PackOrder> wrapper, String shelfNo,
                                            String zoneCode, boolean noZone, String position) {
        boolean scopedToZone = noZone || StringUtils.hasText(zoneCode);
        if (!scopedToZone && !StringUtils.hasText(shelfNo)) return;
        String effectiveSlot = "COALESCE(NULLIF(p.shelf_no, ''), i.shelf_no_snapshot)";
        StringBuilder sql = new StringBuilder("""
                EXISTS (SELECT 1 FROM pack_order_item i JOIN parcel p ON p.id = i.parcel_id AND p.deleted = 0
                    WHERE i.order_id = pack_order.id
                """);
        List<String> parameters = new ArrayList<>();
        if (scopedToZone) {
            sql.append(" AND EXISTS (SELECT 1 FROM warehouse_config s WHERE "
                    + "s.warehouse_code COLLATE utf8mb4_unicode_ci = p.warehouse_code "
                    + "AND s.full_slot_code COLLATE utf8mb4_unicode_ci = ").append(effectiveSlot);
            sql.append(" AND COALESCE(s.zone_code, '') = {0})");
            parameters.add(noZone ? "" : zoneCode.strip());
        }
        if (StringUtils.hasText(shelfNo)) {
            sql.append(" AND ").append(effectiveSlot).append(" LIKE {").append(parameters.size()).append("} ESCAPE '='");
            parameters.add(orderSearchPrefix(shelfNo));
        } else if (StringUtils.hasText(position)) {
            if (!position.matches("[0-9]+(?:-[0-9]+)*") || position.length() > 32) {
                throw new BusinessException("请填写库位数字或选择匹配的库位");
            }
            sql.append(" AND REPLACE(").append(effectiveSlot).append(", '-', '') LIKE {")
                    .append(parameters.size()).append("}");
            parameters.add("%" + position.replace("-", "") + "%");
        }
        wrapper.apply(sql.append(")").toString(), parameters.toArray());
    }

    @Override
    public IPage<AdminOrderListVO> pageOrders(Integer current, Integer size, String status, String keyword, Long userId, String customerCode, LocalDate dateFrom, LocalDate dateTo,
            String customerKeyword, String shelfNo, String warehouseCode, String zoneCode, boolean noZone, String position) {
        Page<PackOrder> page = new Page<>(current, size);
        LambdaQueryWrapper<PackOrder> wrapper = new LambdaQueryWrapper<PackOrder>()
                .orderByDesc(PackOrder::getCreatedAt);
        wrapper.eq(StringUtils.hasText(warehouseCode), PackOrder::getWarehouseCode,
                warehouseCode == null ? null : warehouseCode.strip());
        if (StringUtils.hasText(customerKeyword)) {
            String prefix = orderSearchPrefix(customerKeyword);
            wrapper.apply("""
                    EXISTS (SELECT 1 FROM sys_user u WHERE u.id = pack_order.user_id AND u.deleted = 0
                        AND (u.customer_code LIKE {0} ESCAPE '=' OR u.real_name LIKE {0} ESCAPE '='
                             OR u.username LIKE {0} ESCAPE '='))
                    """, prefix);
        }
        applyPickingLocationFilter(wrapper, shelfNo, zoneCode, noZone, position);
        if (userId != null) {
            wrapper.eq(PackOrder::getUserId, userId);
        }
        if (StringUtils.hasText(keyword)) {
            String term = keyword.strip();
            wrapper.and(w -> {
                w.like(PackOrder::getOrderNo, term)
                        .or().like(PackOrder::getReceiverName, term)
                        .or().like(PackOrder::getReceiverPhone, term)
                        .or().like(PackOrder::getReceiverAddress, term)
                        .or().apply("EXISTS (SELECT 1 FROM pack_order_box b WHERE b.order_id = pack_order.id AND b.box_no = {0})", term);
                if ("PICK_PACK_QUEUE".equals(status)) {
                    w.or().apply("""
                            EXISTS (SELECT 1 FROM pack_order_item i JOIN parcel p ON p.id = i.parcel_id AND p.deleted = 0
                                WHERE i.order_id = pack_order.id AND (p.tracking_no = {0} OR p.repack_no = {0}))
                            """, term);
                }
            });
        }
        if (StringUtils.hasText(status) && !"ALL".equalsIgnoreCase(status)) {
            if ("PAYMENT_HISTORY".equals(status)) {
                wrapper.likeRight(PackOrder::getPayTransactionId, "RECEIPT-");
            } else {
                wrapper.in(PackOrder::getStatus, resolveOrderStatuses(status));
            }
            if ("PACKED_ORDERS".equals(status)) {
                wrapper.gt(PackOrder::getBoxCount, 0);
            }
            if ("READY_TO_SHIP".equals(status)) {
                wrapper.eq(PackOrder::getPayStatus, PackOrder.PayStatus.PAID);
            }
        }
        if (StringUtils.hasText(customerCode)) {
            SysUser u = sysUserMapper.findByCustomerCode(customerCode);
            if (u == null) {
                return new Page<>(current, size, 0);
            }
            wrapper.eq(PackOrder::getUserId, u.getId());
        }
        if (dateFrom != null) {
            wrapper.ge(PackOrder::getCreatedAt, dateFrom.atStartOfDay());
        }
        if (dateTo != null) {
            wrapper.le(PackOrder::getCreatedAt, dateTo.atTime(23, 59, 59));
        }

        Page<PackOrder> orderPage = packOrderMapper.selectPage(page, wrapper);
        Page<AdminOrderListVO> result = new Page<>(orderPage.getCurrent(), orderPage.getSize(), orderPage.getTotal());
        List<Long> packedOrderIds = orderPage.getRecords().stream()
                .filter(order -> defaultInt(order.getBoxCount(), 0) > 0)
                .map(PackOrder::getId).toList();
        Map<Long, List<PackOrderBox>> boxesByOrder = new HashMap<>();
        if (!packedOrderIds.isEmpty()) {
            List<PackOrderBox> packedBoxes = packOrderBoxMapper.selectList(new LambdaQueryWrapper<PackOrderBox>()
                    .select(PackOrderBox::getOrderId, PackOrderBox::getBoxNo, PackOrderBox::getCarrierTrackNo,
                            PackOrderBox::getCarrierLabelUrl, PackOrderBox::getDispatchedAt)
                    .in(PackOrderBox::getOrderId, packedOrderIds)
                    .orderByAsc(PackOrderBox::getId));
            for (PackOrderBox box : packedBoxes) {
                if (StringUtils.hasText(box.getBoxNo())) {
                    boxesByOrder.computeIfAbsent(box.getOrderId(), key -> new ArrayList<>()).add(box);
                }
            }
        }
        result.setRecords(orderPage.getRecords().stream().map(order -> {
            AdminOrderListVO row = toOrderVO(order);
            List<PackOrderBox> boxes = boxesByOrder.getOrDefault(order.getId(), List.of());
            row.setBoxNos(boxes.stream().map(PackOrderBox::getBoxNo).toList());
            row.setShippingBoxes(boxes.stream().map(box -> new AdminOrderListVO.ShippingBox(
                    box.getBoxNo(), boxes.size() == 1 ? defaultString(box.getCarrierTrackNo(), row.getInternationalNo()) : box.getCarrierTrackNo(),
                    order.canPrintShipmentLabel() ? box.getCarrierLabelUrl() : null, box.getDispatchedAt() != null)).toList());
            return row;
        }).toList());
        return result;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long createManualPickOrder(ManualPickOrderCreateRequest request, Long operatorId, String operatorRole) {
        if (request == null || request.getUserId() == null) throw new BusinessException("请选择用户");
        if (request.getPackages() == null || request.getPackages().isEmpty()) throw new BusinessException("请至少填写一个包裹");
        SysUser user = sysUserMapper.selectById(request.getUserId());
        if (user == null || user.getDeleted() == 1) throw new BusinessException("用户不存在");

        UserAgentBind bind = userAgentBindMapper.findByUserId(request.getUserId());
        PackOrder order = new PackOrder();
        order.setOrderNo("PK" + DateTimeFormatter.ofPattern("yyyyMMddHHmmssSSS").format(LocalDateTime.now()));
        order.setSourceType(PackOrder.SourceType.MANUAL_CREATE);
        order.setUserId(request.getUserId());
        order.setAgentId(bind != null ? bind.getAgentId() : 0L);
        order.setChannelId(null);
        order.setReceiverName(request.getReceiverName());
        order.setReceiverPhone(request.getReceiverPhone());
        order.setReceiverPassport(request.getReceiverPassport());
        order.setReceiverPostCode(request.getReceiverPostCode());
        order.setReceiverAddress(request.getReceiverAddress());
        order.setWarehouseCode(request.getWarehouseCode());
        order.setAdminRemark(request.getRemark());
        order.setPaymentStatus(0);
        order.setPrintStatus(0);
        order.setSettlementMethod("PREPAID");
        order.setPricingMethod("PACKAGE");
        order.setQuoteAmount(BigDecimal.ZERO);
        order.setFinalAmount(BigDecimal.ZERO);
        order.setPackageCount(request.getPackages().size());
        order.setBoxCount(0);
        order.setStatus(PackOrder.Status.PENDING_PICK);
        order.setPayStatus(PackOrder.PayStatus.UNPAID);
        packOrderMapper.insert(order);

        for (ManualPickOrderCreateRequest.PackageItem p : request.getPackages()) {
            if (!StringUtils.hasText(p.getTrackingNo())) continue;
            Parcel parcel = new Parcel();
            parcel.setTrackingNo(p.getTrackingNo().trim());
            parcel.setSystemNo("SYS" + DateTimeFormatter.ofPattern("yyyyMMddHHmmssSSS").format(LocalDateTime.now()));
            parcel.setUserId(request.getUserId());
            parcel.setAgentId(bind != null ? bind.getAgentId() : 0L);
            parcel.setCustomerCode(user.getCustomerCode());
            parcel.setWarehouseCode(request.getWarehouseCode());
            parcel.setGoodsName(p.getGoodsName());
            parcel.setReceiveWeight(p.getItemWeight());
            parcel.setShelfNo(p.getShelfNo());
            parcel.setInternalRemark(p.getRemark());
            parcel.setReceiverName(request.getReceiverName());
            parcel.setReceiverPhone(request.getReceiverPhone());
            parcel.setReceiverAddress(request.getReceiverAddress());
            parcel.setReceiverTaxId(request.getReceiverPassport());
            parcel.setReceiverPostCode(request.getReceiverPostCode());
            parcel.setStatus(Parcel.Status.PENDING_PICK);
            parcelMapper.insert(parcel);

            PackOrderItem item = new PackOrderItem();
            item.setOrderId(order.getId());
            item.setParcelId(parcel.getId());
            item.setPickStatus(0);
            item.setPackStatus(0);
            item.setItemWeight(p.getItemWeight());
            item.setShelfNoSnapshot(p.getShelfNo());
            packOrderItemMapper.insert(item);
            ensurePickTask(order.getId(), item, parcel);
        }
        writeLog("ORDER_MANUAL_CREATE", "ORDER", String.valueOf(order.getId()), order.getOrderNo(),
                "后台手工新增待拣货订单", request, operatorId, operatorRole);
        return order.getId();
    }

    @Override
    public Long findPickOrder(String trackingNo) {
        Parcel parcel = parcelMapper.findByWorkTrackingNo(trackingNo.strip());
        if (parcel == null) return null;
        Long orderId = packOrderItemMapper.findLatestOrderIdByParcelId(parcel.getId());
        PackOrder order = orderId == null ? null : packOrderMapper.selectById(orderId);
        return order != null && (order.getStatus() == PackOrder.Status.PENDING_PICK
                || order.getStatus() == PackOrder.Status.PENDING_PACK) ? orderId : null;
    }

    @Override
    public OrderPickDetailVO getOrderPickDetail(Long orderId) {
        PackOrder order = getOrder(orderId);
        OrderPickDetailVO vo = new OrderPickDetailVO();
        vo.setPackPhotoRequired(workflowSettings.packPhotoRequired());
        vo.setSingleBox(PackOrder.SourceType.ADMIN_BATCH_PICK.equals(order.getSourceType()));
        vo.setOrderId(order.getId());
        vo.setOrderNo(order.getOrderNo());
        vo.setUserId(order.getUserId());
        SysUser user = sysUserMapper.selectById(order.getUserId());
        vo.setCustomerCode(user != null ? user.getCustomerCode() : null);
        vo.setWarehouseCode(order.getWarehouseCode());
        vo.setReceiverName(order.getReceiverName());
        vo.setReceiverPhone(order.getReceiverPhone());
        vo.setReceiverPostCode(order.getReceiverPostCode());
        vo.setReceiverPassport(order.getReceiverPassport());
        vo.setReceiverAddress(order.getReceiverAddress());
        vo.setItems(buildPickItems(orderId));
        return vo;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void pickScan(Long orderId, OrderPickScanRequest request, Long operatorId, String operatorRole) {
        PackOrder order = getOrderForUpdate(orderId);
        PackOrderItem item = findOrderItemByTrackingNo(orderId, request.getTrackingNo());
        if (item == null) {
            throw new BusinessException("该包裹不在当前订单中");
        }
        if (order.getStatus() != PackOrder.Status.PENDING_PICK && order.getStatus() != PackOrder.Status.PENDING_PACK) {
            throw new BusinessException("当前订单已离开拣货流程，请刷新列表");
        }
        if (Integer.valueOf(1).equals(item.getPickStatus())) {
            Parcel parcel = getParcel(item.getParcelId());
            boolean missingPhoto = outboundPhotos(parcel).isEmpty();
            boolean missingWeight = item.getPickWeight() == null || item.getPickWeight().signum() <= 0;
            if (missingPhoto || missingWeight) {
                validatePickWeight(request.getPickWeight());
                if (missingPhoto) {
                    requirePickPhotos(request);
                    parcelMapper.update(null, new LambdaUpdateWrapper<Parcel>()
                            .eq(Parcel::getId, parcel.getId())
                            .set(Parcel::getOutboundImages, JSONUtil.toJsonStr(pickPhotos(request))));
                }
                if (missingWeight) {
                    packOrderItemMapper.update(null, new LambdaUpdateWrapper<PackOrderItem>()
                            .eq(PackOrderItem::getId, item.getId())
                            .set(PackOrderItem::getPickWeight, request.getPickWeight()));
                }
                writeLog("ORDER_PICK_EVIDENCE_ADDED", "ORDER", String.valueOf(orderId), order.getOrderNo(),
                        "补录拣货资料：" + parcel.getTrackingNo(), null, operatorId, operatorRole);
            }
            return;
        }
        if (order.getStatus() != PackOrder.Status.PENDING_PICK) {
            throw new BusinessException("当前订单不能拣货");
        }
        validatePickWeight(request.getPickWeight());
        requirePickPhotos(request);
        markItemPicked(order, item, request, operatorId, operatorRole, "订单拣货出库");
        if (allItemsPicked(orderId)) {
            moveOrderToPendingPack(order, operatorId);
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void addPickItem(Long orderId, OrderPickAddRequest request, Long operatorId, String operatorRole) {
        PackOrder order = getOrderForUpdate(orderId);
        requireEditablePickContents(order);
        Parcel parcel = getParcelByTrackingNo(request.getTrackingNo());
        if (parcel.getStatus() != Parcel.Status.IN_STOCK && parcel.getStatus() != Parcel.Status.PENDING_PICK) {
            throw new BusinessException("该包裹当前状态不可加入待拣货");
        }
        ensureOrderItem(orderId, parcel);
        parcelMapper.update(null, new LambdaUpdateWrapper<Parcel>()
                .eq(Parcel::getId, parcel.getId())
                .set(Parcel::getStatus, Parcel.Status.PENDING_PICK));
        int pkgCount = defaultInt(packOrderItemMapper.countByOrderId(orderId), 0);
        packOrderMapper.update(null, new LambdaUpdateWrapper<PackOrder>()
                .eq(PackOrder::getId, orderId)
                .set(PackOrder::getPackageCount, pkgCount)
                .set(PackOrder::getStatus, PackOrder.Status.PENDING_PICK));
        writeLog("ORDER_PICK_ADD_ITEM", "ORDER", String.valueOf(orderId), order.getOrderNo(),
                "新增待拣货包裹: " + request.getTrackingNo(), null, operatorId, operatorRole);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void removePickItems(Long orderId, OrderPickDeleteRequest request, Long operatorId, String operatorRole) {
        PackOrder order = getOrderForUpdate(orderId);
        requireEditablePickContents(order);
        if (request == null || request.getItemIds() == null || request.getItemIds().isEmpty()) {
            return;
        }
        List<PackOrderItem> items = packOrderItemMapper.selectList(new LambdaQueryWrapper<PackOrderItem>()
                .eq(PackOrderItem::getOrderId, orderId)
                .in(PackOrderItem::getId, request.getItemIds()));
        if (items.isEmpty()) return;
        List<Long> parcelIds = items.stream().map(PackOrderItem::getParcelId).toList();
        if (!parcelIds.isEmpty()) {
            parcelMapper.update(null, new LambdaUpdateWrapper<Parcel>()
                    .in(Parcel::getId, parcelIds)
                    .set(Parcel::getStatus, Parcel.Status.IN_STOCK));
            orderPickTaskMapper.delete(new LambdaQueryWrapper<OrderPickTask>()
                    .eq(OrderPickTask::getOrderId, orderId)
                    .in(OrderPickTask::getParcelId, parcelIds));
        }
        packOrderItemMapper.delete(new LambdaQueryWrapper<PackOrderItem>()
                .eq(PackOrderItem::getOrderId, orderId)
                .in(PackOrderItem::getId, request.getItemIds()));

        int pkgCount = defaultInt(packOrderItemMapper.countByOrderId(orderId), 0);
        packOrderMapper.update(null, new LambdaUpdateWrapper<PackOrder>()
                .eq(PackOrder::getId, orderId)
                .set(PackOrder::getPackageCount, pkgCount));
        writeLog("ORDER_PICK_REMOVE_ITEM", "ORDER", String.valueOf(orderId), order.getOrderNo(),
                "删除待拣货包裹数量: " + request.getItemIds().size(), request, operatorId, operatorRole);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void updatePickItem(Long orderId, OrderPickUpdateRequest request, Long operatorId, String operatorRole) {
        requireEditablePickContents(getOrderForUpdate(orderId));
        PackOrder order = getOrder(orderId);
        if (request.getItemId() == null) throw new BusinessException("缺少 itemId");
        PackOrderItem item = packOrderItemMapper.selectById(request.getItemId());
        if (item == null || !orderId.equals(item.getOrderId())) throw new BusinessException("订单包裹不存在");
        Parcel parcel = getParcel(item.getParcelId());

        packOrderMapper.update(null, new LambdaUpdateWrapper<PackOrder>()
                .eq(PackOrder::getId, orderId)
                .set(request.getUserId() != null, PackOrder::getUserId, request.getUserId())
                .set(StringUtils.hasText(request.getReceiverName()), PackOrder::getReceiverName, request.getReceiverName())
                .set(StringUtils.hasText(request.getReceiverPhone()), PackOrder::getReceiverPhone, request.getReceiverPhone())
                .set(StringUtils.hasText(request.getReceiverAddress()), PackOrder::getReceiverAddress, request.getReceiverAddress())
                .set(StringUtils.hasText(request.getReceiverPassport()), PackOrder::getReceiverPassport, request.getReceiverPassport())
                .set(StringUtils.hasText(request.getReceiverPostCode()), PackOrder::getReceiverPostCode, request.getReceiverPostCode())
                .set(StringUtils.hasText(request.getWarehouseCode()), PackOrder::getWarehouseCode, request.getWarehouseCode()));

        item.setItemWeight(request.getItemWeight() != null ? request.getItemWeight() : item.getItemWeight());
        if (StringUtils.hasText(request.getShelfNo())) item.setShelfNoSnapshot(request.getShelfNo());
        packOrderItemMapper.updateById(item);

        parcelMapper.update(null, new LambdaUpdateWrapper<Parcel>()
                .eq(Parcel::getId, parcel.getId())
                .set(StringUtils.hasText(request.getTrackingNo()), Parcel::getTrackingNo, request.getTrackingNo())
                .set(StringUtils.hasText(request.getGoodsName()), Parcel::getGoodsName, request.getGoodsName())
                .set(StringUtils.hasText(request.getShelfNo()), Parcel::getShelfNo, request.getShelfNo())
                .set(request.getItemWeight() != null, Parcel::getReceiveWeight, request.getItemWeight())
                .set(StringUtils.hasText(request.getWarehouseCode()), Parcel::getWarehouseCode, request.getWarehouseCode())
                .set(StringUtils.hasText(request.getCustomerCode()), Parcel::getCustomerCode, request.getCustomerCode())
                .set(StringUtils.hasText(request.getRemark()), Parcel::getInternalRemark, request.getRemark()));

        writeLog("ORDER_PICK_UPDATE_ITEM", "ORDER", String.valueOf(orderId), order.getOrderNo(),
                "修改待拣货包裹信息: itemId=" + request.getItemId(), request, operatorId, operatorRole);
    }

    private void requireEditablePickContents(PackOrder order) {
        if (order.getCustomerShippingDeclaration() != null) {
            throw new BusinessException("申请已锁定本次包裹、地址和申报。如需调整，请重新提交申请");
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void deletePickOrder(Long orderId, Long operatorId, String operatorRole) {
        PackOrder order = getOrderForUpdate(orderId);
        if (order.getStatus() != PackOrder.Status.PENDING_PICK) {
            throw new BusinessException("只有待拣货订单可以从拣货队列删除");
        }
        List<PackOrderItem> items = listOrderItems(orderId);
        if (items.stream().anyMatch(item -> Integer.valueOf(1).equals(item.getPickStatus()))) {
            throw new BusinessException("订单已拣过部分包裹，请走取消与回库流程");
        }
        List<Long> parcelIds = items.stream().map(PackOrderItem::getParcelId).toList();
        if (!parcelIds.isEmpty()) {
            parcelMapper.update(null, new LambdaUpdateWrapper<Parcel>()
                    .in(Parcel::getId, parcelIds)
                    .set(Parcel::getStatus, Parcel.Status.IN_STOCK));
            orderPickTaskMapper.delete(new LambdaQueryWrapper<OrderPickTask>().eq(OrderPickTask::getOrderId, orderId));
            packOrderItemMapper.delete(new LambdaQueryWrapper<PackOrderItem>().eq(PackOrderItem::getOrderId, orderId));
        }
        packOrderMapper.update(null, new LambdaUpdateWrapper<PackOrder>()
                .eq(PackOrder::getId, orderId)
                .set(PackOrder::getStatus, PackOrder.Status.CANCELLED)
                .set(PackOrder::getPackageCount, 0));
        writeLog("ORDER_PICK_DELETE_ORDER", "ORDER", String.valueOf(orderId), order.getOrderNo(),
                "删除待拣货订单并回退包裹状态", Map.of("parcelIds", parcelIds), operatorId, operatorRole);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void batchDeleteOrders(List<Long> orderIds, Long operatorId, String operatorRole) {
        if (orderIds == null || orderIds.isEmpty()) {
            throw new BusinessException("请选择订单");
        }
        List<String> blocked = new ArrayList<>();
        for (Long orderId : orderIds) {
            PackOrder order = packOrderMapper.selectOne(new LambdaQueryWrapper<PackOrder>()
                    .eq(PackOrder::getId, orderId).last("FOR UPDATE"));
            if (order == null || defaultInt(order.getDeleted(), 0) == 1) continue;
            int status = defaultInt(order.getStatus(), 0);
            if (status == PackOrder.Status.PENDING_PICK) {
                List<PackOrderItem> items = listOrderItems(orderId);
                if (items.stream().anyMatch(item -> Integer.valueOf(1).equals(item.getPickStatus()))) {
                    blocked.add(order.getOrderNo() + "（已拣货，请走取消与回库流程）");
                    continue;
                }
                List<Long> parcelIds = items.stream().map(PackOrderItem::getParcelId).filter(Objects::nonNull).toList();
                if (!parcelIds.isEmpty()) {
                    parcelMapper.update(null, new LambdaUpdateWrapper<Parcel>()
                            .in(Parcel::getId, parcelIds)
                            .set(Parcel::getStatus, Parcel.Status.IN_STOCK));
                }
                orderPickTaskMapper.delete(new LambdaQueryWrapper<OrderPickTask>().eq(OrderPickTask::getOrderId, orderId));
                packOrderItemMapper.delete(new LambdaQueryWrapper<PackOrderItem>().eq(PackOrderItem::getOrderId, orderId));
                packOrderBoxMapper.delete(new LambdaQueryWrapper<PackOrderBox>().eq(PackOrderBox::getOrderId, orderId));
                packOrderFeeMapper.delete(new LambdaQueryWrapper<PackOrderFee>().eq(PackOrderFee::getOrderId, orderId));
                packOrderMapper.deleteById(orderId);
                writeLog("ORDER_DELETE", "ORDER", String.valueOf(orderId), order.getOrderNo(),
                        "删除待拣货订单并回退包裹状态", Map.of("parcelIds", parcelIds), operatorId, operatorRole);
                continue;
            }
            if (status == PackOrder.Status.CANCELLED) {
                orderPickTaskMapper.delete(new LambdaQueryWrapper<OrderPickTask>().eq(OrderPickTask::getOrderId, orderId));
                packOrderItemMapper.delete(new LambdaQueryWrapper<PackOrderItem>().eq(PackOrderItem::getOrderId, orderId));
                packOrderBoxMapper.delete(new LambdaQueryWrapper<PackOrderBox>().eq(PackOrderBox::getOrderId, orderId));
                packOrderFeeMapper.delete(new LambdaQueryWrapper<PackOrderFee>().eq(PackOrderFee::getOrderId, orderId));
                packOrderMapper.deleteById(orderId);
                writeLog("ORDER_DELETE", "ORDER", String.valueOf(orderId), order.getOrderNo(),
                        "删除已取消订单", null, operatorId, operatorRole);
                continue;
            }
            blocked.add(defaultString(order.getOrderNo(), String.valueOf(orderId)) + "（状态:" + buildOrderStatus(order) + "）");
        }
        if (!blocked.isEmpty()) {
            throw new BusinessException("以下订单不可删除：\n- " + String.join("\n- ", blocked));
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void batchPickStatus(Long orderId, OrderPickBatchStatusRequest request, Long operatorId, String operatorRole) {
        PackOrder order = getOrder(orderId);
        if (request == null || request.getItemIds() == null || request.getItemIds().isEmpty()) return;
        List<PackOrderItem> items = packOrderItemMapper.selectList(new LambdaQueryWrapper<PackOrderItem>()
                .eq(PackOrderItem::getOrderId, orderId)
                .in(PackOrderItem::getId, request.getItemIds()));
        int ps = defaultInt(request.getPickStatus(), 0);
        if (ps != 0) {
            throw new BusinessException("请在订单内为每个包裹拍照并确认出库");
        }
        for (PackOrderItem item : items) {
            item.setPickStatus(ps);
            item.setPickedAt(ps == 1 ? LocalDateTime.now() : null);
            item.setPickedBy(ps == 1 ? operatorId : null);
            packOrderItemMapper.updateById(item);
            parcelMapper.update(null, new LambdaUpdateWrapper<Parcel>()
                    .eq(Parcel::getId, item.getParcelId())
                    .set(Parcel::getStatus, ps == 1 ? Parcel.Status.PICKED : Parcel.Status.PENDING_PICK));
        }
        packOrderMapper.update(null, new LambdaUpdateWrapper<PackOrder>()
                .eq(PackOrder::getId, orderId)
                .set(PackOrder::getStatus, ps == 1 && allItemsPicked(orderId) ? PackOrder.Status.PENDING_PACK : PackOrder.Status.PENDING_PICK));
        writeLog("ORDER_PICK_BATCH_STATUS", "ORDER", String.valueOf(orderId), order.getOrderNo(),
                "批量修改拣货状态 -> " + ps, request, operatorId, operatorRole);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void pickAll(Long orderId, Long operatorId, String operatorRole) {
        PackOrder order = getOrderForUpdate(orderId);
        if (order.getStatus() != PackOrder.Status.PENDING_PICK || !allItemsPicked(orderId)) {
            throw new BusinessException("请在订单内为每个包裹拍照并确认出库");
        }
        moveOrderToPendingPack(order, operatorId);
    }

    @Override
    public OrderPackDetailVO getOrderPackDetail(Long orderId) {
        PackOrder order = getOrder(orderId);
        OrderPackDetailVO vo = new OrderPackDetailVO();
        vo.setOrderId(order.getId());
        vo.setOrderNo(order.getOrderNo());
        vo.setBillingMethod(order.getBillingMethod());
        vo.setReceiverName(order.getReceiverName());
        vo.setReceiverPhone(order.getReceiverPhone());
        vo.setReceiverPostCode(order.getReceiverPostCode());
        vo.setReceiverPassport(order.getReceiverPassport());
        vo.setReceiverAddress(order.getReceiverAddress());
        vo.setItems(buildPickItems(orderId));
        vo.setBoxes(packOrderBoxMapper.selectList(new LambdaQueryWrapper<PackOrderBox>()
                .eq(PackOrderBox::getOrderId, orderId)
                .orderByAsc(PackOrderBox::getId)));
        return vo;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void completeOrderPack(Long orderId, OrderPackCompleteRequest request, Long operatorId, String operatorRole) {
        PackOrder order = getOrderForUpdate(orderId);
        if (order.getStatus() != PackOrder.Status.PENDING_PACK || !allItemsPicked(orderId)) {
            throw new BusinessException("请先完成订单内全部小包裹的拣货出库");
        }
        List<OrderPickDetailVO.PickItem> pickedItems = buildPickItems(orderId);
        if (pickedItems.size() != listOrderItems(orderId).size()
                || pickedItems.stream().anyMatch(item -> !item.isHasOutboundPhoto()
                        || item.getPickWeight() == null || item.getPickWeight().signum() <= 0)) {
            throw new BusinessException("请保存所有小包裹的拣货照片和复称重量后再打包");
        }
        List<PackOrderItem> items = listOrderItems(orderId);
        List<OrderPackCompleteRequest.BoxItem> boxes = request == null ? null : request.getBoxes();
        if (PackOrder.SourceType.ADMIN_BATCH_PICK.equals(order.getSourceType()) && boxes != null && boxes.size() != 1) {
            throw new BusinessException("批量拣货订单的全部小包裹须合为一箱");
        }
        if (boxes == null || boxes.isEmpty() || boxes.size() > items.size()) {
            throw new BusinessException("请至少录入一箱，每箱至少放入一个小包裹");
        }
        Set<Long> remaining = items.stream().map(PackOrderItem::getId).collect(java.util.stream.Collectors.toSet());
        List<Long> allItemIds = items.stream().map(PackOrderItem::getId).toList();
        for (var box : boxes) {
            if (box == null) throw new BusinessException("成品箱资料不能为空");
            if (boxes.size() == 1 && box.getItemIds() == null) box.setItemIds(allItemIds);
            if (box.getItemIds() == null || box.getItemIds().isEmpty()) {
                throw new BusinessException("每个成品箱至少需要一个小包裹");
            }
            for (Long itemId : box.getItemIds()) {
                if (!remaining.remove(itemId)) throw new BusinessException("包裹重复分箱或不属于当前订单");
            }
            if (!isWorkMeasurement(box.getActualWeight(), 3) || !isWorkMeasurement(box.getLengthCm(), 2)
                    || !isWorkMeasurement(box.getWidthCm(), 2) || !isWorkMeasurement(box.getHeightCm(), 2)) {
                throw new BusinessException("请为每箱填写有效的成品实重和长宽高");
            }
            if (order.getCustomerShippingDeclaration() != null) {
                HuoMcLogisticsProvider.validateBoxDimensions(box.getLengthCm(), box.getWidthCm(), box.getHeightCm());
            }
            if (workflowSettings.packPhotoRequired() || box.getImages()!=null && !box.getImages().isEmpty()) requireWorkPhotos(box.getImages(), "请分别拍摄每个封箱后的成品包裹");
        }
        if (!remaining.isEmpty()) throw new BusinessException("请为所有小包裹分配成品箱");
        packOrderBoxMapper.delete(new LambdaQueryWrapper<PackOrderBox>().eq(PackOrderBox::getOrderId, orderId));

        ShippingRoute linkedRoute = routeCatalog.route(order.getChannelId());
        LogisticsChannel shippingChannel = routeCatalog.channel(order.getChannelId());
        BigDecimal totalBillingWeight = BigDecimal.ZERO;
        BigDecimal totalActualWeight = BigDecimal.ZERO;
        Map<Long, String> boxNumbersByParcel = new HashMap<>();
        Map<Long, String> boxNumbersById = new HashMap<>();
        Map<Long, Long> boxByItem = new HashMap<>();
        for (int i = 0; i < boxes.size(); i++) {
            OrderPackCompleteRequest.BoxItem boxItem = boxes.get(i);
            if (linkedRoute!=null) {
                boxItem.setRouteId(linkedRoute.getId());
                boxItem.setChannelId(order.getChannelId());
                checkPackageLimits(shippingChannel, linkedRoute, boxItem.getActualWeight(), boxItem.getLengthCm(),boxItem.getWidthCm(),boxItem.getHeightCm());
            }
            PackOrderBox box = new PackOrderBox();
            box.setOrderId(orderId);
            box.setBoxNo(order.getOrderNo() + "-" + (i + 1));
            box.setSealedWeight(boxItem.getActualWeight());
            box.setSealedLengthCm(boxItem.getLengthCm());
            box.setSealedWidthCm(boxItem.getWidthCm());
            box.setSealedHeightCm(boxItem.getHeightCm());
            box.setTrackingNo(boxItem.getTrackingNo());
            box.setBoxSpecId(boxItem.getBoxSpecId());
            box.setRouteId(boxItem.getRouteId());
            box.setServiceFeeId(boxItem.getServiceFeeId());
            box.setInsuranceConfigId(boxItem.getInsuranceConfigId());
            box.setChannelId(boxItem.getChannelId());
            box.setActualWeight(defaultDecimal(boxItem.getActualWeight()));
            box.setWeight(defaultDecimal(boxItem.getWeight()));
            // 箱子型号优先自动带出尺寸和箱费
            BoxSpec spec = getEnabledBoxSpec(boxItem.getBoxSpecId(), order.getWarehouseCode());
            if (spec != null) {
                box.setLengthCm(defaultDecimal(boxItem.getLengthCm() != null ? boxItem.getLengthCm() : spec.getLength()));
                box.setWidthCm(defaultDecimal(boxItem.getWidthCm() != null ? boxItem.getWidthCm() : spec.getWidth()));
                box.setHeightCm(defaultDecimal(boxItem.getHeightCm() != null ? boxItem.getHeightCm() : spec.getHeight()));
                box.setBoxFee(defaultDecimal(spec.getPrice()));
            } else {
                box.setLengthCm(defaultDecimal(boxItem.getLengthCm()));
                box.setWidthCm(defaultDecimal(boxItem.getWidthCm()));
                box.setHeightCm(defaultDecimal(boxItem.getHeightCm()));
            }
            BigDecimal volumeM3 = calcVolumeM3(box.getLengthCm(), box.getWidthCm(), box.getHeightCm());
            ShippingRoute route = getEnabledRoute(boxItem.getRouteId());
            BigDecimal volumeWeight = route == null
                    ? calcVolumeWeight(box.getLengthCm(), box.getWidthCm(), box.getHeightCm())
                    : calcVolumeWeightByFactor(box.getLengthCm(), box.getWidthCm(), box.getHeightCm(), route.getVolumeWeightFactor());
            BigDecimal billingWeight = route == null
                    ? box.getActualWeight().max(volumeWeight)
                    : calcBillingWeightByRoute(box.getActualWeight(), volumeWeight, route);
            box.setVolumeM3(volumeM3);
            box.setVolumeWeight(volumeWeight);
            box.setBillingWeight(billingWeight);
            box.setDensity(calcDensity(billingWeight, volumeM3));
            box.setRouteName(route != null ? route.getRouteName() : boxItem.getRouteName());
            box.setServiceOption(boxItem.getServiceOption());
            box.setCustomFee(defaultDecimal(boxItem.getCustomFee()));
            box.setRouteFee(route != null ? calcRouteFee(route, billingWeight) : defaultDecimal(boxItem.getRouteFee()));
            PackServiceFee serviceFee = getEnabledPackServiceFee(boxItem.getServiceFeeId(), order.getWarehouseCode());
            box.setOperationFee(serviceFee != null ? defaultDecimal(serviceFee.getPrice()) : defaultDecimal(boxItem.getOperationFee()));
            if (spec == null) {
                box.setBoxFee(defaultDecimal(boxItem.getBoxFee()));
            }
            InsuranceConfig insuranceConfig = getEnabledInsuranceConfig(boxItem.getInsuranceConfigId());
            box.setInsuranceFee(insuranceConfig != null
                    ? calcInsuranceFee(insuranceConfig, box.getRouteFee().add(box.getBoxFee()).add(box.getOperationFee()))
                    : defaultDecimal(boxItem.getInsuranceFee()));
            box.setTotalAmount(
                    defaultDecimal(box.getRouteFee())
                            .add(defaultDecimal(box.getOperationFee()))
                            .add(defaultDecimal(box.getBoxFee()))
                            .add(defaultDecimal(box.getInsuranceFee()))
                            .add(defaultDecimal(box.getCustomFee()))
            );
            box.setImagesJson(boxItem.getImages() == null ? null : JSONUtil.toJsonStr(boxItem.getImages()));
            box.setRemark(boxItem.getRemark());
            packOrderBoxMapper.insert(box);
            boxNumbersById.put(box.getId(), box.getBoxNo());
            totalBillingWeight = totalBillingWeight.add(billingWeight);
            totalActualWeight = totalActualWeight.add(boxItem.getActualWeight());
            for (Long itemId : boxItem.getItemIds()) boxByItem.put(itemId, box.getId());
        }

        for (PackOrderItem item : items) {
            item.setPackedBoxId(boxByItem.get(item.getId()));
            boxNumbersByParcel.put(item.getParcelId(), boxNumbersById.get(item.getPackedBoxId()));
            item.setPackStatus(1);
            item.setPackedAt(LocalDateTime.now());
            packOrderItemMapper.updateById(item);
            Parcel parcel = getParcel(item.getParcelId());
            parcelMapper.update(null, new LambdaUpdateWrapper<Parcel>()
                    .eq(Parcel::getId, item.getParcelId())
                    .set(Parcel::getStatus, Parcel.Status.PACKED)
                    .set(Parcel::getRepackNo, null));
            writeLog("ORDER_PACK_COMPLETE_ITEM", "PARCEL", String.valueOf(parcel.getId()), parcel.getTrackingNo(),
                    "包裹完成打包处理", null, operatorId, operatorRole);
        }

        String shipmentDetails = order.getCustomerShippingDeclaration() == null ? null
                : CustomerShippingDeclaration.read(objectMapper, order.getCustomerShippingDeclaration())
                        .forPackedOrder(order, boxNumbersByParcel).write(objectMapper);
        packOrderMapper.update(null, new LambdaUpdateWrapper<PackOrder>()
                .eq(PackOrder::getId, orderId)
                .set(shipmentDetails != null, PackOrder::getHuomcShipmentDetails, shipmentDetails)
                .set(PackOrder::getBillingMethod, boxes.size() > 1 ? "PACKAGE" : request.getBillingMethod())
                .set(PackOrder::getBoxCount, boxes.size())
                .set(PackOrder::getActualWeight, totalActualWeight)
                .set(PackOrder::getLengthCm, boxes.size() == 1 ? boxes.getFirst().getLengthCm() : null)
                .set(PackOrder::getWidthCm, boxes.size() == 1 ? boxes.getFirst().getWidthCm() : null)
                .set(PackOrder::getHeightCm, boxes.size() == 1 ? boxes.getFirst().getHeightCm() : null)
                .set(PackOrder::getBillingWeight, totalBillingWeight)
                .set(PackOrder::getStatus, PackOrder.Status.PENDING_QUOTE)
                .set(PackOrder::getPackTime, LocalDateTime.now())
                .set(PackOrder::getPackOperator, operatorId));

        writeLog("ORDER_PACK_COMPLETE", "ORDER", String.valueOf(orderId), order.getOrderNo(),
                "订单打包完成，进入待报价", request, operatorId, operatorRole);
    }

    @Override
    public OrderQuoteDetailVO getOrderQuoteDetail(Long orderId) {
        PackOrder order = getOrder(orderId);
        OrderQuoteDetailVO vo = new OrderQuoteDetailVO();
        vo.setWarehouseCode(order.getWarehouseCode());
        ShippingRoute linked = routeCatalog.route(order.getChannelId());
        if (linked!=null) vo.setLinkedRouteId(linked.getId());
        vo.setOrderId(order.getId());
        vo.setOrderNo(order.getOrderNo());
        vo.setReceiverName(order.getReceiverName());
        vo.setReceiverPhone(order.getReceiverPhone());
        vo.setReceiverPostCode(order.getReceiverPostCode());
        vo.setReceiverPassport(order.getReceiverPassport());
        vo.setReceiverAddress(order.getReceiverAddress());
        vo.setReceiverCountry(order.getReceiverCountry());
        vo.setReceiverProvince(order.getReceiverProvince());
        vo.setReceiverCity(order.getReceiverCity());
        vo.setReceiverDistrict(order.getReceiverDistrict());
        vo.setCustomerAddressConfirmed(order.getReceiverAddressId() != null);
        vo.setCustomerDeclarationConfirmed(order.getCustomerShippingDeclaration() != null);
        vo.setChannelId(order.getChannelId());
        vo.setShipmentDetails(HuoMcShipmentDetails.read(objectMapper, order.getHuomcShipmentDetails()));
        vo.setChannels(channelMapper.selectList(new LambdaQueryWrapper<LogisticsChannel>()
                        .select(LogisticsChannel::getId, LogisticsChannel::getName, LogisticsChannel::getProviderType)
                        .eq(vo.isCustomerDeclarationConfirmed(), LogisticsChannel::getId, order.getChannelId())
                        .eq(!vo.isCustomerDeclarationConfirmed(), LogisticsChannel::getStatus, 1)
                        .eq(!vo.isCustomerDeclarationConfirmed(), LogisticsChannel::getArchived, 0)
                        .orderByAsc(LogisticsChannel::getName)).stream()
                .map(channel -> new OrderQuoteDetailVO.QuoteChannel(channel.getId(), channel.getName(), channel.getProviderType()))
                .toList());
        vo.setBillingMethod(order.getBillingMethod());
        vo.setRemoteFee(defaultDecimal(order.getRemoteFee()));
        vo.setOverweightFee(defaultDecimal(order.getOverweightFee()));
        vo.setOversizeFee(defaultDecimal(order.getOversizeFee()));
        vo.setExtraFee(defaultDecimal(order.getExtraFee()));
        vo.setStorageFee(defaultDecimal(order.getStorageFee()));
        vo.setInspectionFee(defaultDecimal(order.getInspectionFee()));
        vo.setQuoteRemark(order.getQuoteRemark());
        vo.setItems(buildQuoteItems(orderId));
        List<PackOrderBox> boxes = packOrderBoxMapper.selectList(new LambdaQueryWrapper<PackOrderBox>()
                .eq(PackOrderBox::getOrderId, orderId)
                .orderByAsc(PackOrderBox::getId));
        vo.setBoxes(boxes);
        vo.setFees(packOrderFeeMapper.selectList(new LambdaQueryWrapper<PackOrderFee>()
                .eq(PackOrderFee::getOrderId, orderId)
                .orderByAsc(PackOrderFee::getId)));
        BigDecimal packageTotal = boxes.stream().map(PackOrderBox::getTotalAmount).filter(v -> v != null)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        vo.setRouteFeeTotal(boxes.stream().map(PackOrderBox::getRouteFee).filter(Objects::nonNull).reduce(BigDecimal.ZERO, BigDecimal::add));
        vo.setBoxFeeTotal(boxes.stream().map(PackOrderBox::getBoxFee).filter(Objects::nonNull).reduce(BigDecimal.ZERO, BigDecimal::add));
        vo.setPackServiceFeeTotal(boxes.stream().map(PackOrderBox::getOperationFee).filter(Objects::nonNull).reduce(BigDecimal.ZERO, BigDecimal::add));
        vo.setInsuranceFeeTotal(boxes.stream().map(PackOrderBox::getInsuranceFee).filter(Objects::nonNull).reduce(BigDecimal.ZERO, BigDecimal::add));
        vo.setPackageTotalAmount(packageTotal);
        vo.setOrderTotalAmount(defaultDecimal(order.getOrderTotalAmount()));
        vo.setActualQuoteAmount(defaultDecimal(order.getActualQuoteAmount()));
        return vo;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void confirmOrderQuote(Long orderId, OrderQuoteConfirmRequest request, Long operatorId, String operatorRole) {
        if (request == null) {
            throw new BusinessException("报价参数不能为空");
        }
        PackOrder order = getOrderForUpdate(orderId);
        if (order.getStatus() != PackOrder.Status.PENDING_QUOTE) {
            throw new BusinessException("当前订单状态不可报价");
        }
        Long channelId = request.getChannelId() != null ? request.getChannelId() : order.getChannelId();
        boolean customerDeclaration = order.getCustomerShippingDeclaration() != null;
        if (customerDeclaration && !Objects.equals(channelId, order.getChannelId())) {
            throw new BusinessException("请使用申请时选择的运输方式");
        }
        LogisticsChannel channel = channelId == null ? null : channelMapper.selectById(channelId);
        if (channel == null || !Integer.valueOf(1).equals(channel.getStatus())) {
            throw new BusinessException("请选择已启用的发货渠道");
        }
        if (customerDeclaration && !LogisticsChannel.ProviderType.HUOMC.equals(channel.getProviderType())) {
            throw new BusinessException("申请时选择的货满舱渠道配置已变更，请恢复渠道配置后再报价");
        }
        HuoMcShipmentDetails details = LogisticsChannel.ProviderType.HUOMC.equals(channel.getProviderType())
                ? validateHuomcDetails(channel, customerDeclaration
                        ? HuoMcShipmentDetails.read(objectMapper, order.getHuomcShipmentDetails())
                        : confirmedShipmentDetails(order, request.getShipmentDetails())) : null;

        if (request.getBoxes() != null && !request.getBoxes().isEmpty()) {
            for (OrderQuoteConfirmRequest.BoxEditItem edit : request.getBoxes()) {
                if (defaultInt(order.getBoxCount(), 0) > 0 && edit != null && edit.getId() == null) {
                    throw new BusinessException("请在已打包的成品包裹上报价，报价时不能新增件包");
                }
                if (edit == null) throw new BusinessException("成品箱信息不能为空");
                ShippingRoute linked = routeCatalog.route(channelId);
                if (linked!=null) {
                    if (edit.getRouteId()!=null && !linked.getId().equals(edit.getRouteId())) throw new BusinessException("计费线路与申请线路不一致");
                    edit.setRouteId(linked.getId());
                }
                applyQuoteBoxEdit(orderId, edit, order.getWarehouseCode());
            }
        }
        List<PackOrderBox> boxes = packOrderBoxMapper.selectList(new LambdaQueryWrapper<PackOrderBox>()
                .eq(PackOrderBox::getOrderId, orderId));
        if (boxes.size() > 1 && !LogisticsChannel.ProviderType.HUOMC.equals(channel.getProviderType())
                && !LogisticsChannel.ProviderType.MANUAL.equals(channel.getProviderType())) {
            throw new BusinessException("该运输方式暂不支持一单多箱，请改选货满舱或手工渠道");
        }
        if (details != null) {
            huoMcProvider.requireAvailableDestination(order, channel, boxes, details);
        }
        String billingMethod = defaultString(request.getBillingMethod(), order.getBillingMethod());
        if ("ORDER".equalsIgnoreCase(billingMethod) && boxes.size() > 1) {
            throw new BusinessException("订单计费模式只能有1个件包");
        }
        BigDecimal packageTotal = boxes.stream().map(this::quoteBoxTotal).reduce(BigDecimal.ZERO, BigDecimal::add);

        BigDecimal remoteFee = quoteFee(request.getRemoteFee());
        BigDecimal overweightFee = quoteFee(request.getOverweightFee());
        BigDecimal oversizeFee = quoteFee(request.getOversizeFee());
        BigDecimal extraFee = quoteFee(request.getExtraFee());
        BigDecimal storageFee = quoteFee(request.getStorageFee());
        BigDecimal inspectionFee = quoteFee(request.getInspectionFee());
        BigDecimal customFeeTotal = BigDecimal.ZERO;
        BigDecimal routeFeeTotal = boxes.stream().map(PackOrderBox::getRouteFee).filter(Objects::nonNull).reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal boxFeeTotal = boxes.stream().map(PackOrderBox::getBoxFee).filter(Objects::nonNull).reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal serviceFeeTotal = boxes.stream().map(PackOrderBox::getOperationFee).filter(Objects::nonNull).reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal insuranceFeeTotal = boxes.stream().map(PackOrderBox::getInsuranceFee).filter(Objects::nonNull).reduce(BigDecimal.ZERO, BigDecimal::add);

        packOrderFeeMapper.delete(new LambdaQueryWrapper<PackOrderFee>().eq(PackOrderFee::getOrderId, orderId));
        insertSystemFee(orderId, "ROUTE_FEE", "路线费用", routeFeeTotal);
        insertSystemFee(orderId, "BOX_FEE", "箱子费用", boxFeeTotal);
        insertSystemFee(orderId, "PACK_SERVICE_FEE", "打包服务费", serviceFeeTotal);
        insertSystemFee(orderId, "INSURANCE_FEE", "保险费用", insuranceFeeTotal);
        if (request.getCustomFees() != null) {
            for (OrderQuoteConfirmRequest.CustomFeeItem feeItem : request.getCustomFees()) {
                PackOrderFee fee = new PackOrderFee();
                fee.setOrderId(orderId);
                fee.setFeeType(defaultString(feeItem.getFeeType(), "CUSTOM"));
                fee.setFeeName(defaultString(feeItem.getFeeName(), "自定义费用"));
                fee.setFeeNameEn(feeItem.getFeeNameEn());
                fee.setAmount(quoteFee(feeItem.getAmount()));
                fee.setRemark(feeItem.getRemark());
                customFeeTotal = customFeeTotal.add(fee.getAmount());
                packOrderFeeMapper.insert(fee);
            }
        }

        BigDecimal total = packageTotal.add(remoteFee).add(overweightFee).add(oversizeFee).add(extraFee)
                .add(storageFee).add(inspectionFee).add(customFeeTotal);
        BigDecimal actualQuote = quoteFee(total);
        if (actualQuote.signum() <= 0) {
            throw new BusinessException("客户应付必须大于零，请核对费用明细");
        }

        packOrderMapper.update(null, new LambdaUpdateWrapper<PackOrder>()
                .eq(PackOrder::getId, orderId)
                .set(PackOrder::getChannelId, channelId)
                .set(PackOrder::getHuomcShipmentDetails, details == null ? null : details.write(objectMapper))
                .set(PackOrder::getReceiverName, details == null ? order.getReceiverName() : details.receiverName())
                .set(PackOrder::getReceiverPhone, details == null ? order.getReceiverPhone() : details.receiverPhone())
                .set(PackOrder::getReceiverCountry, details == null ? order.getReceiverCountry() : details.countryCode())
                .set(PackOrder::getReceiverPostCode, details == null ? order.getReceiverPostCode() : details.postCode())
                .set(PackOrder::getReceiverProvince, details == null ? order.getReceiverProvince() : details.province())
                .set(PackOrder::getReceiverCity, details == null ? order.getReceiverCity() : details.city())
                .set(PackOrder::getReceiverDistrict, details == null ? order.getReceiverDistrict() : details.district())
                .set(PackOrder::getReceiverAddress, details == null ? order.getReceiverAddress() : details.address())
                .set(PackOrder::getQuoteStatus, 1)
                .set(PackOrder::getQuotedAt, LocalDateTime.now())
                .set(PackOrder::getQuotedBy, operatorId)
                .set(PackOrder::getQuoteRemark, request.getQuoteRemark())
                .set(PackOrder::getBillingMethod, billingMethod)
                .set(PackOrder::getRemoteFee, remoteFee)
                .set(PackOrder::getOverweightFee, overweightFee)
                .set(PackOrder::getOversizeFee, oversizeFee)
                .set(PackOrder::getExtraFee, extraFee)
                .set(PackOrder::getStorageFee, storageFee)
                .set(PackOrder::getInspectionFee, inspectionFee)
                .set(PackOrder::getQuoteAmount, total)
                .set(PackOrder::getOrderTotalAmount, total)
                .set(PackOrder::getActualQuoteAmount, actualQuote)
                .set(PackOrder::getPayableAmount, actualQuote)
                .set(PackOrder::getFinalAmount, actualQuote)
                .set(PackOrder::getPaymentStatus, 0)
                .set(PackOrder::getQuoteTime, LocalDateTime.now())
                .set(PackOrder::getStatus, PackOrder.Status.PENDING_PAY));

        quoteNotices.create(order, actualQuote);
        writeLog("ORDER_QUOTE_CONFIRM", "ORDER", String.valueOf(orderId), order.getOrderNo(),
                "订单报价确认，进入待支付", Map.of("channelId", channelId, "payableAmount", actualQuote), operatorId, operatorRole);
    }

    private HuoMcShipmentDetails confirmedShipmentDetails(PackOrder order, HuoMcShipmentDetails details) {
        if (details == null || order.getReceiverAddressId() == null) return details;
        return new HuoMcShipmentDetails(order.getReceiverName(), order.getReceiverPhone(), order.getReceiverCountry(),
                order.getReceiverProvince(), order.getReceiverCity(), order.getReceiverDistrict(), order.getReceiverPostCode(),
                order.getReceiverAddress(), details.invoiceCurrencyCode(), details.declaredInvoiceCurrencyCode(), details.items());
    }

    private HuoMcShipmentDetails validateHuomcDetails(LogisticsChannel channel, HuoMcShipmentDetails details) {
        if (!StringUtils.hasText(channel.getHuomcProductCode()) || channel.getHuomcProductCode().length() > 30) {
            throw new BusinessException("所选渠道尚未配置有效的货满舱运输方式编码");
        }
        if (details == null) throw new BusinessException("请填写货满舱收件与商品申报资料");
        var violations = validator.validate(details);
        if (!violations.isEmpty()) {
            var violation = violations.iterator().next();
            throw new BusinessException(violation.getMessage() + "（" + violation.getPropertyPath() + "）");
        }
        if (details.items().stream().anyMatch(item -> item.totalPrice().precision() - item.totalPrice().scale() > 9)) {
            throw new BusinessException("商品申报总价超出货满舱字段允许范围");
        }
        return details;
    }

    private BigDecimal quoteFee(BigDecimal fee) {
        BigDecimal amount = defaultDecimal(fee);
        if (amount.signum() < 0 || amount.stripTrailingZeros().scale() > 2
                || amount.compareTo(new BigDecimal("99999999.99")) > 0) {
            throw new BusinessException("报价费用须为有效的非负金额，最多两位小数");
        }
        return amount;
    }

    private BigDecimal quoteBoxTotal(PackOrderBox box) {
        return quoteFee(box.getRouteFee()).add(quoteFee(box.getOperationFee()))
                .add(quoteFee(box.getBoxFee())).add(quoteFee(box.getInsuranceFee()))
                .add(quoteFee(box.getCustomFee()));
    }

    private void applyQuoteBoxEdit(Long orderId, OrderQuoteConfirmRequest.BoxEditItem edit, String warehouseCode) {
        if (edit == null) return;
        PackOrderBox box;
        boolean isNew = edit.getId() == null;
        if (isNew) {
            box = new PackOrderBox();
            box.setOrderId(orderId);
            box.setBoxNo(StringUtils.hasText(edit.getBoxNo())
                    ? edit.getBoxNo()
                    : "BOX-" + DateTimeFormatter.ofPattern("yyyyMMddHHmmssSSS").format(LocalDateTime.now()));
        } else {
            box = packOrderBoxMapper.selectById(edit.getId());
            if (box == null || !orderId.equals(box.getOrderId())) return;
        }

        if (!StringUtils.hasText(box.getBoxNo())) {
            box.setBoxNo(defaultString(edit.getBoxNo(), getOrder(orderId).getOrderNo() + "-1"));
        }
        box.setTrackingNo(defaultString(edit.getTrackingNo(), box.getTrackingNo()));
        box.setServiceOption(defaultString(edit.getServiceOption(), box.getServiceOption()));
        box.setBoxSpecId(edit.getBoxSpecId());
        box.setRouteId(edit.getRouteId());
        box.setServiceFeeId(edit.getServiceFeeId());
        box.setInsuranceConfigId(edit.getInsuranceConfigId());
        ShippingRoute route = getEnabledRoute(edit.getRouteId());

        BigDecimal sumActualWeight = BigDecimal.ZERO;
        BigDecimal sumVolumeWeight = BigDecimal.ZERO;
        BigDecimal sumBillingWeight = BigDecimal.ZERO;
        BigDecimal sumVolumeM3 = BigDecimal.ZERO;
        BigDecimal maxLength = BigDecimal.ZERO;
        BigDecimal maxWidth = BigDecimal.ZERO;
        BigDecimal maxHeight = BigDecimal.ZERO;
        if (edit.getBoxItems() != null && !edit.getBoxItems().isEmpty()) {
            for (OrderQuoteConfirmRequest.BoxItem item : edit.getBoxItems()) {
                if (item == null) continue;
                BigDecimal itemWeight = defaultDecimal(item.getWeight());
                BigDecimal itemLength = defaultDecimal(item.getLengthCm());
                BigDecimal itemWidth = defaultDecimal(item.getWidthCm());
                BigDecimal itemHeight = defaultDecimal(item.getHeightCm());
                BigDecimal itemVolumeM3 = calcVolumeM3(itemLength, itemWidth, itemHeight);
                BigDecimal itemVolumeWeight = route == null
                        ? calcVolumeWeight(itemLength, itemWidth, itemHeight)
                        : calcVolumeWeightByFactor(itemLength, itemWidth, itemHeight, route.getVolumeWeightFactor());
                BigDecimal itemBillingWeight = route == null ? itemWeight.max(itemVolumeWeight) : calcBillingWeightByRoute(itemWeight, itemVolumeWeight, route);
                sumActualWeight = sumActualWeight.add(itemWeight);
                sumVolumeWeight = sumVolumeWeight.add(itemVolumeWeight);
                sumBillingWeight = sumBillingWeight.add(itemBillingWeight);
                sumVolumeM3 = sumVolumeM3.add(itemVolumeM3);
                if (itemLength.compareTo(maxLength) > 0) maxLength = itemLength;
                if (itemWidth.compareTo(maxWidth) > 0) maxWidth = itemWidth;
                if (itemHeight.compareTo(maxHeight) > 0) maxHeight = itemHeight;
            }
            box.setActualWeight(sumActualWeight);
            box.setWeight(sumActualWeight);
            box.setLengthCm(maxLength);
            box.setWidthCm(maxWidth);
            box.setHeightCm(maxHeight);
            box.setVolumeM3(sumVolumeM3);
            box.setVolumeWeight(sumVolumeWeight);
            box.setBillingWeight(sumBillingWeight);
            box.setDensity(calcDensity(sumBillingWeight, sumVolumeM3));
            box.setBoxFee(defaultDecimal(edit.getBoxFee()));
        } else {
            box.setActualWeight(defaultDecimal(edit.getActualWeight()));
            box.setWeight(defaultDecimal(edit.getWeight()));
            BoxSpec spec = getEnabledBoxSpec(edit.getBoxSpecId(), warehouseCode);
            if (spec != null) {
                box.setLengthCm(defaultDecimal(edit.getLengthCm() != null ? edit.getLengthCm() : spec.getLength()));
                box.setWidthCm(defaultDecimal(edit.getWidthCm() != null ? edit.getWidthCm() : spec.getWidth()));
                box.setHeightCm(defaultDecimal(edit.getHeightCm() != null ? edit.getHeightCm() : spec.getHeight()));
                box.setBoxFee(defaultDecimal(spec.getPrice()));
            } else {
                box.setLengthCm(defaultDecimal(edit.getLengthCm()));
                box.setWidthCm(defaultDecimal(edit.getWidthCm()));
                box.setHeightCm(defaultDecimal(edit.getHeightCm()));
                box.setBoxFee(defaultDecimal(edit.getBoxFee()));
            }
            BigDecimal volumeM3 = calcVolumeM3(box.getLengthCm(), box.getWidthCm(), box.getHeightCm());
            BigDecimal volumeWeight = route == null
                    ? calcVolumeWeight(box.getLengthCm(), box.getWidthCm(), box.getHeightCm())
                    : calcVolumeWeightByFactor(box.getLengthCm(), box.getWidthCm(), box.getHeightCm(), route.getVolumeWeightFactor());
            BigDecimal billingWeight = route == null
                    ? box.getActualWeight().max(volumeWeight)
                    : calcBillingWeightByRoute(box.getActualWeight(), volumeWeight, route);
            box.setVolumeM3(volumeM3);
            box.setVolumeWeight(volumeWeight);
            box.setBillingWeight(billingWeight);
            box.setDensity(calcDensity(billingWeight, volumeM3));
        }

        box.setRouteName(route == null ? null : route.getRouteName());
        BigDecimal freight = edit.getRouteFee();
        if (freight == null && route != null) {
            freight = calcRouteFee(route, defaultDecimal(box.getBillingWeight()));
        }
        box.setRouteFee(quoteFee(freight));
        if (edit.getBoxFee() != null) box.setBoxFee(quoteFee(edit.getBoxFee()));

        BigDecimal operationFee = edit.getOperationFee();
        if (operationFee == null) {
            PackServiceFee service = getEnabledPackServiceFee(edit.getServiceFeeId(), warehouseCode);
            if (service != null) operationFee = service.getPrice();
        }
        box.setOperationFee(quoteFee(operationFee));

        BigDecimal insuranceFee = edit.getInsuranceFee();
        if (insuranceFee == null) {
            InsuranceConfig insurance = getEnabledInsuranceConfig(edit.getInsuranceConfigId());
            if (insurance != null) {
                insuranceFee = calcInsuranceFee(insurance, box.getRouteFee().add(box.getBoxFee()).add(box.getOperationFee()));
            }
        }
        box.setInsuranceFee(quoteFee(insuranceFee));
        box.setCustomFee(quoteFee(edit.getCustomFee()));
        box.setTotalAmount(quoteFee(quoteBoxTotal(box)));
        box.setImagesJson(edit.getImages() == null ? box.getImagesJson() : JSONUtil.toJsonStr(edit.getImages()));
        if (StringUtils.hasText(edit.getRemark())) box.setRemark(edit.getRemark());
        if (isNew) {
            packOrderBoxMapper.insert(box);
        } else {
            packOrderBoxMapper.updateById(box);
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void recordPaymentReceipt(Long orderId, OrderPaymentReceiptRequest request, Long operatorId, String operatorRole) {
        PackOrder order = getOrderForUpdate(orderId);
        wechatPayments.requireNoPendingAttempt(orderId);
        if (request.amount() == null || request.amount().signum() <= 0 || order.getPayableAmount() == null || order.getPayableAmount().compareTo(request.amount()) != 0) {
            throw new BusinessException("实收金额必须与订单应付金额一致");
        }

        LocalDateTime receivedAt = LocalDateTime.now();
        int updated = packOrderMapper.update(null, new LambdaUpdateWrapper<PackOrder>()
                .eq(PackOrder::getId, orderId)
                .eq(PackOrder::getPayableAmount, request.amount())
                .and(w -> w.eq(PackOrder::getStatus, PackOrder.Status.PENDING_PAY)
                        .or(legacy -> legacy.eq(PackOrder::getStatus, PackOrder.Status.PENDING_CONFIRM)
                                .likeRight(PackOrder::getPayTransactionId, "MOCK_")))
                .set(PackOrder::getPaidAmount, request.amount())
                .set(PackOrder::getBalanceAmount, BigDecimal.ZERO)
                .set(PackOrder::getPayStatus, PackOrder.PayStatus.PAID)
                .set(PackOrder::getPaymentStatus, 1)
                .set(PackOrder::getPayTime, receivedAt)
                .set(PackOrder::getPayTransactionId, "RECEIPT-" + orderId)
                .set(PackOrder::getBookingPending, order.getHuomcShipmentDetails() != null)
                .set(PackOrder::getStatus, PackOrder.Status.PENDING_SHIP));
        if (updated != 1) {
            throw new BusinessException("订单已处理或当前状态不能确认收款，请刷新");
        }

        writeLog("ORDER_PAYMENT_RECEIPT", "ORDER", String.valueOf(orderId), order.getOrderNo(),
                "已核实收款并转入待发货", request, operatorId, operatorRole);
    }

    @Override
    public Map<String, Object> recordDetail(String kind, Long id) {
        Map<String, Object> result = new HashMap<>();
        if ("parcel".equals(kind)) {
            Parcel parcel = getParcel(id);
            result.put("record", toPackageVO(parcel));
            result.put("lengthCm", parcel.getLengthCm());
            result.put("widthCm", parcel.getWidthCm());
            result.put("heightCm", parcel.getHeightCm());
            PackOrderItem picked = packOrderItemMapper.selectOne(new LambdaQueryWrapper<PackOrderItem>()
                    .eq(PackOrderItem::getParcelId, id).eq(PackOrderItem::getPickStatus, 1)
                    .orderByDesc(PackOrderItem::getId).last("LIMIT 1"));
            if (picked != null) result.put("pickWeight", picked.getPickWeight());
            List<Long> ids = packOrderItemMapper.selectList(new LambdaQueryWrapper<PackOrderItem>()
                    .select(PackOrderItem::getOrderId).eq(PackOrderItem::getParcelId, id))
                    .stream().map(PackOrderItem::getOrderId).distinct().toList();
            result.put("orders", ids.isEmpty() ? List.of() : packOrderMapper.selectList(
                    new LambdaQueryWrapper<PackOrder>().select(PackOrder::getId, PackOrder::getOrderNo,
                            PackOrder::getShipTime, PackOrder::getPackTime, PackOrder::getPayTime, PackOrder::getQuoteTime)
                            .in(PackOrder::getId, ids).eq(PackOrder::getDeleted, 0).orderByDesc(PackOrder::getId)));
            PackageLogEntry first = packageLogEntryMapper.selectOne(new LambdaQueryWrapper<PackageLogEntry>()
                    .eq(PackageLogEntry::getParcelId, id)
                    .in(PackageLogEntry::getOperationType, "PACKAGE_INBOUND", "FIRST_INBOUND_SNAPSHOT")
                    .orderByAsc(PackageLogEntry::getCreatedAt).last("LIMIT 1"));
            if (first != null) result.put("firstInbound", first.getCreatedAt());
            if (parcel.getInTime() != null && Integer.valueOf(Parcel.Status.IN_STOCK).equals(parcel.getStatus())) {
                result.put("days", java.time.temporal.ChronoUnit.DAYS.between(parcel.getInTime().toLocalDate(), LocalDate.now()));
            }
        } else if ("order".equals(kind)) {
            PackOrder order = getOrder(id);
            result.put("record", toOrderVO(order));
            result.put("actualWeight", order.getActualWeight());
            result.put("volumeWeight", order.getVolumeWeight());
            result.put("items", buildPickItems(id));
            if (StringUtils.hasText(order.getHuomcShipmentDetails())) {
                result.put("declaration", HuoMcShipmentDetails.read(objectMapper, order.getHuomcShipmentDetails()));
            }
            result.put("boxes", packOrderBoxMapper.selectList(new LambdaQueryWrapper<PackOrderBox>()
                    .select(PackOrderBox::getBoxNo, PackOrderBox::getActualWeight, PackOrderBox::getSealedWeight, PackOrderBox::getLengthCm,
                            PackOrderBox::getWidthCm, PackOrderBox::getHeightCm, PackOrderBox::getBillingWeight,
                            PackOrderBox::getRouteFee, PackOrderBox::getOperationFee, PackOrderBox::getBoxFee,
                            PackOrderBox::getInsuranceFee, PackOrderBox::getCustomFee, PackOrderBox::getCarrierTrackNo,
                            PackOrderBox::getDispatchedAt).eq(PackOrderBox::getOrderId, id).orderByAsc(PackOrderBox::getId)));
            result.put("fees", packOrderFeeMapper.selectList(new LambdaQueryWrapper<PackOrderFee>()
                    .eq(PackOrderFee::getOrderId, id)));
        } else {
            throw new BusinessException("记录类型无效");
        }
        return result;
    }

    @Override
    public List<Map<String, Object>> orderLogs(Long orderId) {
        PackOrder order = getOrder(orderId);
        List<OperationLog> logs = operationLogMapper.selectList(new LambdaQueryWrapper<OperationLog>()
                .eq(OperationLog::getTargetType, "ORDER")
                .eq(OperationLog::getTargetNo, order.getOrderNo())
                .orderByDesc(OperationLog::getCreatedAt));
        return logs.stream().map(l -> {
            Map<String, Object> m = new HashMap<>();
            m.put("id", l.getId());
            m.put("operationType", l.getOperationType());
            m.put("description", l.getDescription());
            m.put("extraJson", l.getExtraJson());
            m.put("operatorId", l.getOperatorId());
            m.put("operatorRole", l.getOperatorRole());
            m.put("createdAt", l.getCreatedAt());
            return m;
        }).toList();
    }

    @Override
    public Map<String, Object> parcelFlowImages(Long parcelId) {
        Parcel parcel = getParcel(parcelId);
        Map<String, Object> result = new HashMap<>();
        result.put("parcelId", parcelId);
        result.put("receivedWeight", parcel.getReceiveWeight());
        result.put("forecastWeight", parcel.getForecastWeight());
        result.put("status", parcel.getStatus());
        List<Map<String, Object>> groups = new ArrayList<>();
        if (parcel.getOutboundTime() != null) {
            List<String> images = outboundPhotos(parcel);
            if (!images.isEmpty()) {
                boolean picked = "PICK".equals(parcel.getOutboundType());
                String title = picked ? "拣货照片 · " + parcel.getTrackingNo() : "出库照片";
                groups.add(buildImageGroup(picked ? "PICK" : "OUTBOUND", title, true, images));
            }
        }
        result.put("groups", groups);
        return result;
    }

    @Override
    public Map<String, Object> orderFlowImages(Long orderId) {
        PackOrder order = getOrder(orderId);
        List<PackOrderItem> items = listOrderItems(orderId);
        List<Long> parcelIds = items.stream().map(PackOrderItem::getParcelId).toList();
        List<Parcel> parcels = parcelIds.isEmpty() ? List.of() : parcelMapper.selectList(new LambdaQueryWrapper<Parcel>().in(Parcel::getId, parcelIds));

        Map<Long, Parcel> parcelById = new HashMap<>();
        parcels.forEach(parcel -> parcelById.put(parcel.getId(), parcel));
        List<OrderPickTask> tasks = orderPickTaskMapper.selectList(new LambdaQueryWrapper<OrderPickTask>()
                .eq(OrderPickTask::getOrderId, orderId).eq(OrderPickTask::getPickStatus, 1)
                .orderByAsc(OrderPickTask::getId));
        Map<Long, List<String>> pickImagesByParcel = new HashMap<>();
        Map<Long, String> pickNumbers = new HashMap<>();
        for (OrderPickTask task : tasks) {
            List<String> images = pickImagesByParcel.computeIfAbsent(task.getParcelId(), id -> new ArrayList<>());
            List<String> taskImages = parseJsonImages(task.getImagesJson());
            taskImages.addAll(parseJsonImages(task.getCameraImagesJson()));
            if (!taskImages.isEmpty() && StringUtils.hasText(task.getTrackingNo())) {
                pickNumbers.put(task.getParcelId(), task.getTrackingNo());
            }
            images.addAll(taskImages);
        }

        List<Map<String, Object>> groups = new ArrayList<>();
        for (PackOrderItem item : items) {
            Long parcelId = item.getParcelId();
            Parcel parcel = parcelById.get(parcelId);
            List<String> images = pickImagesByParcel.getOrDefault(parcelId, List.of());
            // 旧数据可能只在小包裹保存照片。核对归属后再使用。
            if (images.isEmpty() && Integer.valueOf(1).equals(item.getPickStatus()) && parcel != null
                    && "PICK".equals(parcel.getOutboundType()) && StringUtils.hasText(parcel.getOutboundImages())
                    && orderId.equals(packOrderItemMapper.findLatestOrderIdByParcelId(parcelId))) {
                images = parseJsonImages(parcel.getOutboundImages());
            }
            String trackingNo = pickNumbers.getOrDefault(parcelId, parcel == null ? null : parcel.getTrackingNo());
            if (!images.isEmpty()) {
                String title = StringUtils.hasText(trackingNo) ? "拣货照片 · " + trackingNo : "拣货照片";
                groups.add(buildImageGroup("PICK_" + parcelId, title, true, images.stream().distinct().toList()));
            }
        }
        List<PackOrderBox> boxes = packOrderBoxMapper.selectList(new LambdaQueryWrapper<PackOrderBox>()
                .eq(PackOrderBox::getOrderId, orderId).orderByAsc(PackOrderBox::getId));
        for (PackOrderBox box : boxes) {
            List<String> images = parseJsonImages(box.getImagesJson());
            if (!images.isEmpty()) groups.add(buildImageGroup(boxes.size() > 1 ? "PACK_" + box.getId() : "PACK",
                    boxes.size() > 1 ? "打包照片 · " + box.getBoxNo() : "打包照片", true, images));
        }
        Shipment shipment = shipmentMapper.findLatestByOrderId(orderId);
        List<String> shipImages = shipment == null ? List.of() : parseJsonImages(shipment.getShipImages());
        if (!shipImages.isEmpty()) groups.add(buildImageGroup("SHIP", "发货照片", true, shipImages));

        Map<String, Object> result = new HashMap<>();
        result.put("orderId", orderId);
        result.put("status", buildOrderStatus(order));
        result.put("groups", groups);
        return result;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void signPackage(PackageSignRequest request, Long operatorId, String operatorRole) {
        warehouseWorkflow.requirePackageSign();
        Parcel parcel = getParcelByTrackingNo(request.getTrackingNo());
        int updated = parcelMapper.update(null, new LambdaUpdateWrapper<Parcel>()
                .eq(Parcel::getId, parcel.getId())
                .eq(Parcel::getStatus, Parcel.Status.PENDING_SIGN)
                .set(StringUtils.hasText(request.getWarehouseCode()), Parcel::getWarehouseCode, request.getWarehouseCode())
                .set(Parcel::getSignTime, parseDateTime(request.getSignedAt(), LocalDateTime.now()))
                // 签收后必须进入待入库，不能直接变已入库
                .set(Parcel::getStatus, Parcel.Status.PENDING_IN));
        if (updated == 0) throw new BusinessException(ErrorCode.PARCEL_STATUS_ERROR);
        writeLog("PACKAGE_SIGN", "PARCEL", String.valueOf(parcel.getId()), parcel.getTrackingNo(),
                "包裹签收/登记完成", null, operatorId, operatorRole);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public AdminPackageVO createPendingSignPackage(AdminCreatePackageRequest request, Long operatorId, String operatorRole) {
        warehouseWorkflow.requirePackageSign();
        return registerPackage(request, Parcel.Status.PENDING_SIGN, operatorId, operatorRole);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public AdminPackageVO createPendingInboundPackage(AdminCreatePackageRequest request, Long operatorId, String operatorRole) {
        return registerPackage(request, Parcel.Status.PENDING_IN, operatorId, operatorRole);
    }

    private AdminPackageVO registerPackage(AdminCreatePackageRequest request, int status, Long operatorId, String operatorRole) {
        SysUser user = sysUserMapper.selectById(request.getUserId());
        if (user == null) throw new BusinessException(ErrorCode.USER_NOT_FOUND);

        Parcel parcel = new Parcel();
        parcel.setUserId(user.getId());
        parcel.setCustomerCode(resolveCustomerCode(user));
        parcel.setCustomerLevel("STANDARD");
        parcel.setTrackingNo(StringUtils.hasText(request.getTrackingNo()) ? request.getTrackingNo()
                : "TMP" + System.currentTimeMillis());
        parcel.setSystemNo(generateSystemNo());
        parcel.setGoodsName(request.getGoodsName());
        parcel.setCarrier(request.getCarrier());
        parcel.setRemark(request.getRemark());
        parcel.setStatus(status);
        parcel.setIsAbnormal(0);
        parcel.setQuantity(1);

        UserAgentBind bind = userAgentBindMapper.findByUserId(user.getId());
        if (bind != null) parcel.setAgentId(bind.getAgentId());
        else parcel.setAgentId(0L);

        parcelMapper.insert(parcel);
        boolean pendingSign = status == Parcel.Status.PENDING_SIGN;
        writeLog(pendingSign ? "PACKAGE_CREATE_PENDING_SIGN" : "PACKAGE_CREATE_PENDING_IN",
                "PARCEL", String.valueOf(parcel.getId()), parcel.getTrackingNo(),
                pendingSign ? "管理员创建待签收包裹" : "管理员登记待入库包裹", null, operatorId, operatorRole);
        return toPackageVO(parcel);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void confirmSign(Long parcelId, Long operatorId, String operatorRole) {
        warehouseWorkflow.requirePackageSign();
        Parcel parcel = getParcel(parcelId);
        int updated = parcelMapper.update(null, new LambdaUpdateWrapper<Parcel>()
                .eq(Parcel::getId, parcelId)
                .eq(Parcel::getStatus, Parcel.Status.PENDING_SIGN)
                .set(Parcel::getStatus, Parcel.Status.PENDING_IN)
                .set(Parcel::getSignTime, LocalDateTime.now()));
        if (updated == 0) throw new BusinessException(ErrorCode.PARCEL_STATUS_ERROR);
        writeLog("PACKAGE_CONFIRM_SIGN", "PARCEL", String.valueOf(parcelId), parcel.getTrackingNo(),
                "包裹签收确认，状态变更为待入库", null, operatorId, operatorRole);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void submitPickRequest(List<Long> parcelIds, List<String> images, String remark, Long operatorId, String operatorRole) {
        for (Long pid : parcelIds) {
            Parcel parcel = getParcel(pid);
            if (parcel.getStatus() != Parcel.Status.IN_STOCK) continue; // 只有已入库可提交
            // 提交打包申请时必须生成/关联订单，确保订单管理可见
            PackOrder order = ensureOrderForParcel(parcel, PackOrder.SourceType.ADMIN_APPLY, operatorId, operatorRole);
            ensureOrderItem(order.getId(), parcel);
            String imagesJson = (images != null && !images.isEmpty()) ? JSONUtil.toJsonStr(images) : null;
            parcelMapper.update(null, new LambdaUpdateWrapper<Parcel>()
                    .eq(Parcel::getId, pid)
                    .set(Parcel::getStatus, Parcel.Status.PENDING_PICK)
                    .set(Parcel::getOutboundType, "PICK")
                    .set(Parcel::getOutboundTime, LocalDateTime.now())
                    .set(Parcel::getOutboundOperator, operatorId)
                    .set(imagesJson != null, Parcel::getOutboundImages, imagesJson)
                    .set(StringUtils.hasText(remark), Parcel::getOutboundRemark, remark));
            int pkgCount = defaultInt(packOrderItemMapper.countByOrderId(order.getId()), 0);
            packOrderMapper.update(null, new LambdaUpdateWrapper<PackOrder>()
                    .eq(PackOrder::getId, order.getId())
                    .set(PackOrder::getStatus, PackOrder.Status.PENDING_PICK)
                    .set(PackOrder::getPackageCount, pkgCount)
                    .set(PackOrder::getWarehouseCode, defaultString(parcel.getWarehouseCode(), order.getWarehouseCode())));
            writeLog("PICK_REQUEST", "PARCEL", String.valueOf(pid), parcel.getTrackingNo(),
                    "提交拣货请求，状态变更为待拣货，订单: " + order.getOrderNo(), Map.of("remark", defaultString(remark, "")), operatorId, operatorRole);
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void pickOutbound(Long parcelId, OutboundRequest request, Long operatorId, String operatorRole) {
        Parcel parcel = getParcel(parcelId);
        if (parcel.getStatus() != Parcel.Status.IN_STOCK && parcel.getStatus() != Parcel.Status.PENDING_PICK) {
            throw new BusinessException(ErrorCode.PARCEL_STATUS_ERROR);
        }
        // 后台已入库列表拣货：必须创建或关联打包订单，不允许仅包裹级状态变化
        PackOrder order = ensureOrderForParcel(parcel, PackOrder.SourceType.ADMIN_APPLY, operatorId, operatorRole);
        PackOrderItem item = ensureOrderItem(order.getId(), parcel);
        OrderPickScanRequest pickRequest = new OrderPickScanRequest();
        pickRequest.setTrackingNo(parcel.getTrackingNo());
        pickRequest.setImages(request.getImages());
        pickRequest.setPickWeight(request.getPickWeight());
        pickRequest.setRemark(request.getRemark());
        pickScan(order.getId(), pickRequest, operatorId, operatorRole);
        writeLog("PICK_OUTBOUND", "PARCEL", String.valueOf(parcelId), parcel.getTrackingNo(),
                "拣货出库并关联订单: " + order.getOrderNo(), request, operatorId, operatorRole);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void manualOutbound(Long parcelId, OutboundRequest request, Long operatorId, String operatorRole) {
        Parcel parcel = lockBatchPackages(List.of(parcelId)).getFirst();
        if (parcel.getStatus() != Parcel.Status.IN_STOCK && parcel.getStatus() != Parcel.Status.PENDING_PICK) {
            throw new BusinessException(ErrorCode.PARCEL_STATUS_ERROR);
        }
        recordManualOutbound(parcel, request, operatorId, operatorRole, true);
    }

    private void recordManualOutbound(Parcel parcel, OutboundRequest request, Long operatorId, String operatorRole,
                                      boolean appendInternalRemark) {
        Long parcelId = parcel.getId();
        // 释放库位
        releaseSlot(parcel.getWarehouseCode(), parcel.getShelfNo());
        String imagesJson = (request.getImages() != null && !request.getImages().isEmpty())
                ? cn.hutool.json.JSONUtil.toJsonStr(request.getImages()) : null;
        parcelMapper.update(null, new LambdaUpdateWrapper<Parcel>()
                .eq(Parcel::getId, parcelId)
                .set(Parcel::getStatus, Parcel.Status.OUT_STOCK)
                .set(Parcel::getShelfNo, null)
                .set(Parcel::getRepackNo, null)
                .set(Parcel::getOutboundType, "MANUAL")
                .set(Parcel::getOutboundTime, LocalDateTime.now())
                .set(Parcel::getOutboundOperator, operatorId)
                .set(imagesJson != null, Parcel::getOutboundImages, imagesJson)
                .set(StringUtils.hasText(request.getRemark()), Parcel::getOutboundRemark, request.getRemark())
                .set(appendInternalRemark, Parcel::getInternalRemark,
                        appendRemark(parcel.getInternalRemark(), "人工出库" + (StringUtils.hasText(request.getRemark()) ? "：" + request.getRemark() : ""))));
        if (appendInternalRemark) {
            writeLog("MANUAL_OUTBOUND", "PARCEL", String.valueOf(parcelId), parcel.getTrackingNo(),
                    "人工出库，标注出库类型", request, operatorId, operatorRole);
        } else {
            String customerName = Long.valueOf(0).equals(parcel.getUserId()) ? "无人认领"
                    : resolveUserName(sysUserMapper.selectById(parcel.getUserId()));
            writeLog(STOCK_REMOVE, "PARCEL", String.valueOf(parcelId), parcel.getWorkTrackingNo(), "在库包裹下架",
                    Map.of("customerName", customerName, "warehouseCode", defaultString(parcel.getWarehouseCode(), ""),
                            "customerId", parcel.getUserId() == null ? 0L : parcel.getUserId(), "reason", request.getRemark()),
                    operatorId, operatorRole);
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void modifyOutboundPackage(Long parcelId, PackageOutboundModifyRequest request, Long operatorId, String operatorRole) {
        Parcel parcel = getParcel(parcelId);
        Integer beforeStatus = parcel.getStatus();
        String imagesJson = (request.getOutboundImages() != null && !request.getOutboundImages().isEmpty())
                ? JSONUtil.toJsonStr(request.getOutboundImages()) : null;

        LambdaUpdateWrapper<Parcel> uw = new LambdaUpdateWrapper<Parcel>()
                .eq(Parcel::getId, parcelId)
                .set(request.getStatus() != null, Parcel::getStatus, request.getStatus())
                .set(StringUtils.hasText(request.getShelfNo()), Parcel::getShelfNo, request.getShelfNo())
                .set(StringUtils.hasText(request.getOutboundType()), Parcel::getOutboundType, request.getOutboundType())
                .set(imagesJson != null, Parcel::getOutboundImages, imagesJson)
                .set(StringUtils.hasText(request.getOutboundRemark()), Parcel::getOutboundRemark, request.getOutboundRemark())
                .set(Parcel::getOutboundOperator, operatorId)
                .set(Parcel::getOutboundTime, LocalDateTime.now());

        if (request.getStatus() != null && request.getStatus() == Parcel.Status.IN_STOCK) {
            uw.set(Parcel::getOutboundType, null)
                    .set(Parcel::getOutboundImages, null)
                    .set(Parcel::getOutboundRemark, null)
                    .set(Parcel::getOutboundOperator, null)
                    .set(Parcel::getOutboundTime, null);
        }
        parcelMapper.update(null, uw);

        if (request.getStatus() != null && !request.getStatus().equals(beforeStatus)) {
            writeLog("PACKAGE_STATUS_ROLLBACK", "PARCEL", String.valueOf(parcelId), parcel.getTrackingNo(),
                    "包裹状态修正: " + resolveStatusLabel(beforeStatus) + " -> " + resolveStatusLabel(request.getStatus())
                            + (StringUtils.hasText(request.getReason()) ? "，原因: " + request.getReason() : ""),
                    request, operatorId, operatorRole);
        } else {
            writeLog("PACKAGE_OUTBOUND_EDIT", "PARCEL", String.valueOf(parcelId), parcel.getTrackingNo(),
                    "包裹出库信息修改" + (StringUtils.hasText(request.getReason()) ? "，原因: " + request.getReason() : ""),
                    request, operatorId, operatorRole);
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public ScanInboundResult scanInbound(String trackingNo, String warehouseCode, String zoneCode, String rowNo, String shelfNo,
                                          Long operatorId, String operatorRole) {
        return recordInbound(trackingNo, warehouseCode, zoneCode, rowNo, shelfNo, null, operatorId, operatorRole);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public ScanInboundResult queueInbound(Long id, String warehouseCode, String zoneCode, String rowNo, String shelfNo, Long operatorId, String operatorRole) {
        Parcel parcel = getParcel(id);
        return recordInbound(parcel.getTrackingNo(), warehouseCode, zoneCode, rowNo, shelfNo, id, operatorId, operatorRole);
    }

    private ScanInboundResult recordInbound(String trackingNo, String warehouseCode, String zoneCode, String rowNo, String shelfNo,
                                            Long expectedId, Long operatorId, String operatorRole) {
        String code = trackingNo.strip();
        if (!StringUtils.hasText(code) || code.chars().anyMatch(ch -> Character.isWhitespace(ch) || Character.isISOControl(ch))) {
            throw new BusinessException("请输入有效的快递单号");
        }
        boolean packageSignEnabled = warehouseWorkflow.lockPackageSignEnabled();
        Parcel previous = expectedId == null ? parcelMapper.findByWorkTrackingNo(code) : parcelMapper.findByTrackingNo(code);
        String station = StringUtils.hasText(warehouseCode) ? warehouseCode.strip()
                : previous == null ? "WH-A1" : defaultString(previous.getWarehouseCode(), "WH-A1");
        if (!warehouseMapper.exists(new LambdaQueryWrapper<Warehouse>().eq(Warehouse::getCode, station)
                .eq(Warehouse::getStatus, 1))) {
            throw new BusinessException("请选择已启用的入库仓库");
        }
        boolean newParcel = previous == null && expectedId == null;
        if (newParcel) {
            String systemNo = "IN" + java.util.UUID.randomUUID().toString().replace("-", "").substring(0, 20);
            parcelMapper.ensureUnclaimed(code, systemNo, station);
        }
        Parcel parcel = parcelMapper.lockByTrackingNo(previous == null ? code : previous.getTrackingNo());
        if (parcel == null) throw new BusinessException("该快递单号无法入库，请核对历史包裹记录");
        if ((expectedId != null && !expectedId.equals(parcel.getId()))
                || (!code.equalsIgnoreCase(parcel.getTrackingNo()) && !code.equalsIgnoreCase(parcel.getRepackNo()))) {
            throw new BusinessException("包裹记录已变更，请刷新后重试");
        }
        if (parcel.getStatus() == Parcel.Status.IN_STOCK) {
            return new ScanInboundResult("ALREADY_IN_STOCK", toPackageVO(parcel), null);
        }
        if (expectedId != null && parcel.getStatus() != Parcel.Status.PENDING_IN) {
            return new ScanInboundResult("BLOCKED", toPackageVO(parcel), null);
        }
        if ((parcel.getStatus() != Parcel.Status.PENDING_SIGN && parcel.getStatus() != Parcel.Status.PENDING_IN)
                || Integer.valueOf(1).equals(parcel.getIsAbnormal())) {
            return new ScanInboundResult("BLOCKED", toPackageVO(parcel), null);
        }

        boolean customerSelected = StringUtils.hasText(parcel.getPreferredSlotCode());
        String desiredSlot = customerSelected ? parcel.getPreferredSlotCode() : shelfNo;
        String desiredZone = !customerSelected && StringUtils.hasText(zoneCode) ? zoneCode.strip() : null;
        String desiredRow = !customerSelected && StringUtils.hasText(rowNo) ? rowNo.strip() : null;
        boolean exact = StringUtils.hasText(desiredSlot);
        WarehouseConfig slot = warehouseConfigMapper.selectOne(new LambdaQueryWrapper<WarehouseConfig>()
                .eq(WarehouseConfig::getWarehouseCode, station)
                .eq(WarehouseConfig::getStatus, 1)
                .eq(desiredZone != null, WarehouseConfig::getZoneCode, desiredZone)
                .eq(desiredRow != null, WarehouseConfig::getRowNo, desiredRow)
                .eq(exact, WarehouseConfig::getFullSlotCode, exact ? desiredSlot.strip() : null)
                .orderByAsc(WarehouseConfig::getRowNo, WarehouseConfig::getLayerNo,
                        WarehouseConfig::getSlotNo, WarehouseConfig::getId)
                .last("LIMIT 1 FOR UPDATE"));
        if (slot == null) {
            // A failed scan must not leave a newly created unclaimed parcel behind.
            if (newParcel) org.springframework.transaction.interceptor.TransactionAspectSupport
                    .currentTransactionStatus().setRollbackOnly();
            String outcome = customerSelected ? "CUSTOMER_SLOT_UNAVAILABLE"
                    : exact ? "SLOT_REQUIRED" : desiredRow != null ? "ROW_FULL" : desiredZone != null ? "ZONE_FULL" : "NO_FREE_SLOT";
            return new ScanInboundResult(outcome, toPackageVO(parcel), null);
        }

        String reason = customerSelected ? "PREFERENCE_USED"
                : exact ? "MANUALLY_CHOSEN" : desiredRow != null ? "ROW_ASSIGNED" : desiredZone != null ? "ZONE_ASSIGNED" : "NO_PREFERENCE";
        warehouseConfigMapper.update(null, new LambdaUpdateWrapper<WarehouseConfig>()
                .eq(WarehouseConfig::getId, slot.getId()).set(WarehouseConfig::getStatus, 2));
        LocalDateTime now = LocalDateTime.now();
        LocalDateTime signedAt = packageSignEnabled && parcel.getSignTime() == null ? now : parcel.getSignTime();
        parcelMapper.update(null, new LambdaUpdateWrapper<Parcel>()
                .eq(Parcel::getId, parcel.getId())
                .set(Parcel::getStatus, Parcel.Status.IN_STOCK)
                .set(Parcel::getInTime, now)
                .set(Parcel::getInOperator, operatorId)
                .set(signedAt != null, Parcel::getSignTime, signedAt)
                .set(Parcel::getWarehouseCode, slot.getWarehouseCode())
                .set(Parcel::getReceivingOrg, slot.getWarehouseName())
                .set(Parcel::getShelfNo, slot.getFullSlotCode()));
        parcel.setStatus(Parcel.Status.IN_STOCK);
        parcel.setInTime(now);
        parcel.setSignTime(signedAt);
        parcel.setWarehouseCode(slot.getWarehouseCode());
        parcel.setShelfNo(slot.getFullSlotCode());
        String explanation = switch (reason) {
            case "PREFERENCE_USED" -> "使用客户选择的库位";
            case "ROW_ASSIGNED" -> "在指定货架内自动分配";
            case "ZONE_ASSIGNED" -> "在指定分区内自动分配";
            case "MANUALLY_CHOSEN" -> "工作人员选择库位";
            default -> "客户未选库位，自动分配";
        };
        writeLog("PACKAGE_INBOUND", "PARCEL", String.valueOf(parcel.getId()), parcel.getTrackingNo(),
                explanation + "，实际库位 " + slot.getFullSlotCode(),
                Map.of("preferredSlotCode", defaultString(parcel.getPreferredSlotCode(), ""), "assignedSlotCode",
                        slot.getFullSlotCode(), "allocationReason", reason, "unclaimed", Long.valueOf(0).equals(parcel.getUserId())),
                operatorId, operatorRole);
        return new ScanInboundResult("RECORDED", toPackageVO(parcel), reason);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void inboundPackage(InboundPackageRequest request, Long operatorId, String operatorRole) {
        Parcel parcel = parcelMapper.selectOne(new LambdaQueryWrapper<Parcel>()
                .eq(Parcel::getId, request.getParcelId())
                .last("FOR UPDATE"));
        if (parcel == null) throw new BusinessException(ErrorCode.PARCEL_NOT_FOUND);
        if (parcel.getStatus() != Parcel.Status.PENDING_IN) {
            throw new BusinessException(ErrorCode.PARCEL_STATUS_ERROR);
        }

        if (!isWorkMeasurement(request.getWeight(), 3)
                || request.getWeight().compareTo(new BigDecimal("99999.999")) > 0) {
            throw new BusinessException("请填写大于零的入库实重（kg，最多三位小数）");
        }
        if (!StringUtils.hasText(request.getWarehouseCode()) || !StringUtils.hasText(request.getShelfNo())) {
            throw new BusinessException("请先选择仓库和库位");
        }
        if (java.util.stream.Stream.of(request.getLength(), request.getWidth(), request.getHeight())
                .anyMatch(value -> value != null && !isWorkMeasurement(value, 2))) {
            throw new BusinessException("长度、宽度和高度应为大于零的厘米数，最多两位小数");
        }
        if (request.getPhotos()==null) request.setPhotos(List.of());
        requireWorkPhotos(request.getPhotos(), "请拍摄入库包裹和面单");
        if (request.getPhotos().stream().anyMatch(photo -> !photo.matches("data:image/(?:jpeg|png|webp);base64,[A-Za-z0-9+/]+=*"))) {
            throw new BusinessException("请使用 JPEG、PNG 或 WebP 入库照片");
        }

        // 若指定了库位，验证库位存在且空闲（或允许更新已占用的库位）
        String shelfNo = request.getShelfNo();
        if (StringUtils.hasText(shelfNo) && StringUtils.hasText(request.getWarehouseCode())) {
            WarehouseConfig slot = warehouseConfigMapper.selectOne(new LambdaQueryWrapper<WarehouseConfig>()
                    .eq(WarehouseConfig::getWarehouseCode, request.getWarehouseCode())
                    .eq(WarehouseConfig::getFullSlotCode, shelfNo)
                    .last("FOR UPDATE"));
            if (slot == null) {
                throw new BusinessException("库位 " + shelfNo + " 不存在，请先在仓库配置中添加");
            }
            boolean isCurrentSlot = shelfNo.equals(parcel.getShelfNo())
                    && request.getWarehouseCode().equals(parcel.getWarehouseCode());
            if (!Integer.valueOf(1).equals(slot.getStatus()) && !isCurrentSlot) {
                throw new BusinessException("库位 " + shelfNo + " 已占用或停用，请选择空闲库位");
            }
            // 释放旧库位（如果该包裹之前已有库位）
            if (StringUtils.hasText(parcel.getShelfNo()) && StringUtils.hasText(parcel.getWarehouseCode())) {
                releaseSlot(parcel.getWarehouseCode(), parcel.getShelfNo());
            }
            // 占用新库位
            warehouseConfigMapper.update(null, new LambdaUpdateWrapper<WarehouseConfig>()
                    .eq(WarehouseConfig::getId, slot.getId())
                    .set(WarehouseConfig::getStatus, 2));
        }

        parcelMapper.update(null, new LambdaUpdateWrapper<Parcel>()
                .eq(Parcel::getId, request.getParcelId())
                .set(Parcel::getStatus, Parcel.Status.IN_STOCK)
                .set(Parcel::getInTime, LocalDateTime.now())
                .set(Parcel::getInOperator, operatorId)
                .set(StringUtils.hasText(request.getWarehouseCode()), Parcel::getWarehouseCode, request.getWarehouseCode())
                .set(StringUtils.hasText(shelfNo), Parcel::getShelfNo, shelfNo)
                .set(StringUtils.hasText(request.getGoodsType()), Parcel::getGoodsName, request.getGoodsType())
                .set(request.getWeight() != null, Parcel::getReceiveWeight, request.getWeight())
                .set(request.getLength() != null, Parcel::getLengthCm, request.getLength())
                .set(request.getWidth() != null, Parcel::getWidthCm, request.getWidth())
                .set(request.getHeight() != null, Parcel::getHeightCm, request.getHeight())
                .set(request.getPhotos() != null && !request.getPhotos().isEmpty(), Parcel::getInboundImages, JSONUtil.toJsonStr(request.getPhotos()))
                .set(StringUtils.hasText(request.getPreReportRemark()), Parcel::getRemark, request.getPreReportRemark())
                .set(StringUtils.hasText(request.getInboundRemark()), Parcel::getInternalRemark, request.getInboundRemark()));
        writeLog("PACKAGE_INBOUND", "PARCEL", String.valueOf(request.getParcelId()), parcel.getTrackingNo(),
                "包裹入库完成，库位: " + shelfNo, Map.of("weight", request.getWeight(), "photoCount", request.getPhotos().size()), operatorId, operatorRole);
    }

    @Override
    public List<WarehouseConfig> listFreeSlots(String warehouseCode) {
        LambdaQueryWrapper<WarehouseConfig> qw = new LambdaQueryWrapper<WarehouseConfig>()
                .eq(WarehouseConfig::getStatus, 1)
                .orderByAsc(WarehouseConfig::getWarehouseCode)
                .orderByAsc(WarehouseConfig::getRowNo)
                .orderByAsc(WarehouseConfig::getLayerNo)
                .orderByAsc(WarehouseConfig::getSlotNo);
        if (StringUtils.hasText(warehouseCode)) {
            qw.eq(WarehouseConfig::getWarehouseCode, warehouseCode);
        }
        return warehouseConfigMapper.selectList(qw);
    }

    /** 释放库位（将 warehouse_config.status 置为 1=空闲） */
    private void releaseSlot(String warehouseCode, String shelfNo) {
        if (!StringUtils.hasText(warehouseCode) || !StringUtils.hasText(shelfNo)) return;
        warehouseConfigMapper.update(null, new LambdaUpdateWrapper<WarehouseConfig>()
                .eq(WarehouseConfig::getWarehouseCode, warehouseCode)
                .eq(WarehouseConfig::getFullSlotCode, shelfNo)
                .eq(WarehouseConfig::getStatus, 2)
                .set(WarehouseConfig::getStatus, 1));
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void transferPackage(PackageTransferRequest request, Long operatorId, String operatorRole) {
        Parcel parcel = getParcel(request.getParcelId());
        SysUser targetUser = resolveTransferUser(request);
        UserAgentBind bind = userAgentBindMapper.findByUserId(targetUser.getId());
        parcelMapper.update(null, new LambdaUpdateWrapper<Parcel>()
                .eq(Parcel::getId, parcel.getId())
                .set(Parcel::getUserId, targetUser.getId())
                .set(Parcel::getCustomerCode, resolveCustomerCode(targetUser))
                .set(bind != null, Parcel::getAgentId, bind.getAgentId())
                .set(Parcel::getInternalRemark, appendRemark(parcel.getInternalRemark(),
                        "转移客户: " + resolveUserName(targetUser) + (StringUtils.hasText(request.getReason()) ? "，原因: " + request.getReason() : ""))));
        writeLog("PACKAGE_TRANSFER", "PARCEL", String.valueOf(parcel.getId()), parcel.getTrackingNo(),
                "包裹转移客户完成", request, operatorId, operatorRole);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void bulkWaybillAction(BulkWaybillActionRequest request, Long operatorId, String operatorRole) {
        if (request.getIds() == null || request.getIds().isEmpty()) return;
        List<Parcel> parcels = lockBatchPackages(request.getIds());
        if ("delete".equals(request.getAction()) && parcels.stream().anyMatch(parcel ->
                parcel.getStatus() == Parcel.Status.RETURN_PENDING || parcel.getStatus() == Parcel.Status.RESTOCK_PENDING)) {
            throw new BusinessException("退货或回库处理中，不能删除包裹");
        }
        String action = defaultString(request.getAction(), "").toLowerCase();
        switch (request.getAction()) {
            case "receive" -> throw new BusinessException("请在扫码入库页面逐件称重、拍照并确认入库");
            case "delete" -> request.getIds().forEach(parcelMapper::deleteById);
            case "print" -> parcelMapper.update(null, new LambdaUpdateWrapper<Parcel>()
                    .in(Parcel::getId, request.getIds())
                    .set(Parcel::getLabelPrinted, 1));
            case "duplicate" -> parcels.forEach(this::duplicateParcel);
            default -> throw new BusinessException("暂不支持的批量操作: " + request.getAction());
        }
        for (Parcel p : parcels) {
            writeLog("WAYBILL_" + action.toUpperCase(), "PARCEL", String.valueOf(p.getId()), p.getTrackingNo(),
                    "批量运单操作项执行完成", request.getPayload(), operatorId, operatorRole);
        }
        Map<String, Object> extra = new HashMap<>();
        extra.put("ids", request.getIds());
        extra.put("action", request.getAction());
        extra.put("payload", request.getPayload());
        writeLog("WAYBILL_BULK_" + action.toUpperCase(), "BULK", null,
                null, "批量运单操作完成", extra, operatorId, operatorRole);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void updatePendingPackages(List<Long> ids, String field, String value, Long operatorId, String operatorRole) {
        if (!"goodsName".equals(field) && !"internalRemark".equals(field)) {
            throw new BusinessException("请选择可批量修改的字段");
        }
        List<Parcel> parcels = lockBatchPackages(ids);
        if (parcels.stream().anyMatch(parcel -> !Integer.valueOf(Parcel.Status.PENDING_IN).equals(parcel.getStatus()))) {
            throw new BusinessException("仅待入库包裹可批量修改，请刷新后重试");
        }
        for (Parcel parcel : parcels) {
            boolean goodsName = "goodsName".equals(field);
            String oldValue = goodsName ? parcel.getGoodsName() : parcel.getInternalRemark();
            parcelMapper.update(null, new LambdaUpdateWrapper<Parcel>().eq(Parcel::getId, parcel.getId())
                    .set(goodsName, Parcel::getGoodsName, value)
                    .set(!goodsName, Parcel::getInternalRemark, value));
            writeLog("PACKAGE_BATCH_UPDATE", "PARCEL", String.valueOf(parcel.getId()), parcel.getTrackingNo(),
                    "批量修改待入库包裹", Map.of("field", field, "before", defaultString(oldValue, ""), "after", value),
                    operatorId, operatorRole);
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void applyStockAction(StockActionRequest request, Long operatorId, String operatorRole) {
        List<Long> ids = request.packages().stream().map(StockActionRequest.PackageTarget::id).toList();
        if (ids.stream().distinct().count() != ids.size()) throw new BusinessException("同一包裹不能重复操作");
        List<Parcel> parcels = lockBatchPackages(ids);
        if (parcels.stream().anyMatch(parcel -> !Integer.valueOf(Parcel.Status.IN_STOCK).equals(parcel.getStatus()))) {
            throw new BusinessException("部分包裹已离开在库队列，请刷新后重试");
        }
        boolean changesLocationOrOwner = request.customerId() != null
                || request.packages().stream().anyMatch(item -> item.slotId() != null);
        if (request.action() != StockActionRequest.Action.EDIT
                && (request.action() != StockActionRequest.Action.UPDATE_DETAILS || changesLocationOrOwner)
                && ids.stream().anyMatch(packOrderItemMapper::hasActiveOrder)) {
            throw new BusinessException("选中包裹已关联集运订单，请在对应订单处理");
        }
        switch (request.action()) {
            case REMOVE -> {
                if (!StringUtils.hasText(request.reason())) throw new BusinessException("请填写下架去向或原因");
                OutboundRequest outbound = new OutboundRequest();
                outbound.setRemark(request.reason().strip());
                for (Parcel parcel : parcels) recordManualOutbound(parcel, outbound, operatorId, operatorRole, false);
            }
            case MOVE -> moveStockPackages(request, parcels, operatorId, operatorRole);
            case ASSIGN -> assignStockPackages(request, parcels, operatorId, operatorRole);
            case EDIT -> editStockPackages(request, parcels, operatorId, operatorRole);
            case UPDATE_DETAILS -> updateStockDetails(request, parcels, operatorId, operatorRole);
        }
    }

    private void updateStockDetails(StockActionRequest request, List<Parcel> parcels, Long operatorId, String operatorRole) {
        if (parcels.size() != 1) throw new BusinessException("请逐件保存包裹详情");
        Parcel parcel = parcels.getFirst();
        if (request.packages().getFirst().slotId() != null) moveStockPackages(request, parcels, operatorId, operatorRole);
        if (request.customerId() != null) assignStockPackages(request, parcels, operatorId, operatorRole);
        if (request.goodsName() != null || request.internalRemark() != null || request.inTime() != null) {
            editStockPackages(request, parcels, operatorId, operatorRole);
        }
        if (request.abnormalType() != null || request.abnormalDescription() != null) {
            if (Integer.valueOf(1).equals(parcel.getIsAbnormal())) throw new BusinessException("该包裹已标记为问题件");
            if (!StringUtils.hasText(request.abnormalType()) || !StringUtils.hasText(request.abnormalDescription())) {
                throw new BusinessException("请选择问题类型并填写问题描述");
            }
            CreateAbnormalDTO issue = new CreateAbnormalDTO();
            issue.setParcelId(parcel.getId());
            issue.setAbnormalType(request.abnormalType());
            issue.setDescription(request.abnormalDescription());
            issue.setRequireInStock(true);
            abnormalService.create(issue, operatorId);
        }
    }

    private void assignStockPackages(StockActionRequest request, List<Parcel> parcels, Long operatorId, String operatorRole) {
        if (request.customerId() == null || !StringUtils.hasText(request.reason())) {
            throw new BusinessException("请选择目标客户并填写转移原因");
        }
        SysUser customer = sysUserMapper.selectById(request.customerId());
        if (customer == null || !"USER".equals(customer.getRole()) || !Integer.valueOf(1).equals(customer.getStatus())) {
            throw new BusinessException("请选择有效的客户账号");
        }
        UserAgentBind binding = userAgentBindMapper.findByUserId(customer.getId());
        String customerCode = resolveCustomerCode(customer);
        for (Parcel parcel : parcels) {
            parcelMapper.update(null, new LambdaUpdateWrapper<Parcel>().eq(Parcel::getId, parcel.getId())
                    .set(Parcel::getUserId, customer.getId()).set(Parcel::getCustomerCode, customerCode)
                    .set(Parcel::getAgentId, binding == null ? 0L : binding.getAgentId()));
            writeLog("STOCK_ASSIGN", "PARCEL", String.valueOf(parcel.getId()), parcel.getTrackingNo(),
                    "变更在库包裹归属", Map.of("from", parcel.getUserId(), "to", customer.getId(), "reason", request.reason()),
                    operatorId, operatorRole);
        }
    }

    private void editStockPackages(StockActionRequest request, List<Parcel> parcels, Long operatorId, String operatorRole) {
        if (request.goodsName() == null && request.internalRemark() == null && request.inTime() == null) {
            throw new BusinessException("请选择要修改的字段");
        }
        if (request.inTime() != null && (parcels.size() != 1 || !StringUtils.hasText(request.reason())
                || request.inTime().isAfter(LocalDateTime.now()))) {
            throw new BusinessException("请逐件更正入库时间并填写原因，入库时间不能晚于当前时间");
        }
        for (Parcel parcel : parcels) {
            Map<String, Object> changes = new HashMap<>();
            LambdaUpdateWrapper<Parcel> update = new LambdaUpdateWrapper<Parcel>().eq(Parcel::getId, parcel.getId());
            if (request.goodsName() != null) {
                update.set(Parcel::getGoodsName, request.goodsName().strip());
                changes.put("goodsName", Map.of("before", defaultString(parcel.getGoodsName(), ""), "after", request.goodsName().strip()));
            }
            if (request.internalRemark() != null) {
                update.set(Parcel::getInternalRemark, request.internalRemark().strip());
                changes.put("internalRemark", Map.of("before", defaultString(parcel.getInternalRemark(), ""), "after", request.internalRemark().strip()));
            }
            if (request.inTime() != null) {
                update.set(Parcel::getInTime, request.inTime());
                changes.put("inTime", Map.of("before", parcel.getInTime() == null ? "" : parcel.getInTime().toString(),
                        "after", request.inTime().toString(), "reason", request.reason()));
            }
            parcelMapper.update(null, update);
            writeLog("STOCK_EDIT", "PARCEL", String.valueOf(parcel.getId()), parcel.getTrackingNo(),
                    "修改在库包裹资料", changes, operatorId, operatorRole);
        }
    }

    private void moveStockPackages(StockActionRequest request, List<Parcel> parcels, Long operatorId, String operatorRole) {
        List<Long> slotIds = request.packages().stream().map(StockActionRequest.PackageTarget::slotId).toList();
        if (slotIds.contains(null) || slotIds.stream().distinct().count() != slotIds.size()) {
            throw new BusinessException("请逐件选择不同的目标库位");
        }
        Map<Long, Long> targetIds = new HashMap<>();
        request.packages().forEach(item -> targetIds.put(item.id(), item.slotId()));
        Map<Long, WarehouseConfig> slots = new HashMap<>();
        warehouseConfigMapper.selectList(new LambdaQueryWrapper<WarehouseConfig>().in(WarehouseConfig::getId, slotIds)
                .orderByAsc(WarehouseConfig::getId).last("FOR UPDATE")).forEach(slot -> slots.put(slot.getId(), slot));
        if (slots.size() != slotIds.size() || slots.values().stream().anyMatch(slot -> !Integer.valueOf(1).equals(slot.getStatus()))) {
            throw new BusinessException("目标库位已占用或停用，请刷新后重选");
        }
        for (Parcel parcel : parcels) {
            WarehouseConfig target = slots.get(targetIds.get(parcel.getId()));
            boolean occupied = parcelMapper.exists(new LambdaQueryWrapper<Parcel>()
                    .eq(Parcel::getWarehouseCode, target.getWarehouseCode()).eq(Parcel::getShelfNo, target.getFullSlotCode())
                    .in(Parcel::getStatus, Parcel.Status.IN_STOCK, Parcel.Status.PENDING_PICK));
            if (occupied || !warehouseMapper.exists(new LambdaQueryWrapper<Warehouse>().eq(Warehouse::getCode, target.getWarehouseCode())
                    .eq(Warehouse::getStatus, 1))) {
                throw new BusinessException("目标库位当前不可用，请核对仓库和占用状态");
            }
            warehouseConfigMapper.update(null, new LambdaUpdateWrapper<WarehouseConfig>()
                    .eq(WarehouseConfig::getId, target.getId()).set(WarehouseConfig::getStatus, 2));
            releaseSlot(parcel.getWarehouseCode(), parcel.getShelfNo());
            parcelMapper.update(null, new LambdaUpdateWrapper<Parcel>().eq(Parcel::getId, parcel.getId())
                    .set(Parcel::getWarehouseCode, target.getWarehouseCode()).set(Parcel::getReceivingOrg, target.getWarehouseName())
                    .set(Parcel::getShelfNo, target.getFullSlotCode()));
            writeLog("STOCK_MOVE", "PARCEL", String.valueOf(parcel.getId()), parcel.getTrackingNo(),
                    "转移在库包裹库位", Map.of("fromWarehouse", defaultString(parcel.getWarehouseCode(), ""),
                            "fromSlot", defaultString(parcel.getShelfNo(), ""), "toWarehouse", target.getWarehouseCode(), "toSlot", target.getFullSlotCode()),
                    operatorId, operatorRole);
        }
    }

    private List<Parcel> lockBatchPackages(List<Long> ids) {
        List<Parcel> parcels = parcelMapper.selectList(new LambdaQueryWrapper<Parcel>().in(Parcel::getId, ids)
                .orderByAsc(Parcel::getId).last("FOR UPDATE"));
        if (parcels.size() != ids.stream().distinct().count()) {
            throw new BusinessException("部分包裹已不存在，请刷新后重试");
        }
        return parcels;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void batchDeletePackages(PackageBatchDeleteRequest request, Long operatorId, String operatorRole) {
        List<Long> ids = request == null ? List.of() : request.getIds();
        if (ids == null || ids.isEmpty()) {
            throw new BusinessException("请选择要删除的包裹");
        }
        List<Parcel> parcels = lockBatchPackages(ids);
        if (parcels.stream().anyMatch(parcel -> parcel.getStatus() == Parcel.Status.RETURN_PENDING
                || parcel.getStatus() == Parcel.Status.RESTOCK_PENDING)) {
            throw new BusinessException("退货或回库处理中，不能删除包裹");
        }
        if (Boolean.TRUE.equals(request.getPendingOnly()) && parcels.stream()
                .anyMatch(parcel -> !Integer.valueOf(Parcel.Status.PENDING_IN).equals(parcel.getStatus()))) {
            throw new BusinessException("部分包裹已离开待入库队列，请刷新后重试");
        }
        if (Boolean.TRUE.equals(request.getStockOnly()) && parcels.stream()
                .anyMatch(parcel -> !Integer.valueOf(Parcel.Status.IN_STOCK).equals(parcel.getStatus()))) {
            throw new BusinessException("包裹已离开在库队列，请刷新后重试");
        }
        List<String> blocked = new ArrayList<>();
        for (Parcel p : parcels) {
            boolean hasOrderItem = packOrderItemMapper.selectCount(new LambdaQueryWrapper<PackOrderItem>()
                    .eq(PackOrderItem::getParcelId, p.getId())) > 0;
            boolean hasPickTask = orderPickTaskMapper.selectCount(new LambdaQueryWrapper<OrderPickTask>()
                    .eq(OrderPickTask::getParcelId, p.getId())) > 0;
            boolean hasOrderBox = StringUtils.hasText(p.getTrackingNo()) && packOrderBoxMapper.selectCount(new LambdaQueryWrapper<PackOrderBox>()
                    .eq(PackOrderBox::getTrackingNo, p.getTrackingNo())) > 0;
            boolean hasRelation = hasOrderItem || hasPickTask || hasOrderBox;
            String prefix = defaultString(p.getTrackingNo(), "ID:" + p.getId());
            if (hasRelation) {
                blocked.add(prefix + "（已关联订单/拣货任务/箱子，需先走状态回退或取消流程）");
                continue;
            }
            Integer status = p.getStatus();
            if (status == null) {
                blocked.add(prefix + "（状态异常）");
                continue;
            }
            if (status == Parcel.Status.PENDING_SIGN || status == Parcel.Status.PENDING_IN) {
                continue;
            }
            if (status == Parcel.Status.IN_STOCK) {
                continue;
            }
            if (status == Parcel.Status.PENDING_PICK || status == Parcel.Status.PICKED
                    || status == Parcel.Status.PENDING_PACK || status == Parcel.Status.PACKED
                    || status == Parcel.Status.OUT_STOCK || status == Parcel.Status.SHIPPED) {
                blocked.add(prefix + "（当前状态为" + resolveStatusLabel(status) + "，不允许直接删除）");
                continue;
            }
            blocked.add(prefix + "（当前状态不支持删除）");
        }
        if (!blocked.isEmpty()) {
            throw new BusinessException("以下包裹删除被阻塞：\n- " + String.join("\n- ", blocked));
        }

        for (Parcel p : parcels) {
            if (Objects.equals(p.getStatus(), Parcel.Status.IN_STOCK)) {
                releaseSlot(p.getWarehouseCode(), p.getShelfNo());
            }
            parcelMapper.deleteById(p.getId());
            Map<String, Object> extra = new HashMap<>();
            extra.put("reason", request.getReason());
            extra.put("force", request.getForce());
            writeLog("PACKAGE_BATCH_DELETE_ITEM", "PARCEL", String.valueOf(p.getId()), p.getTrackingNo(),
                    "批量删除包裹", extra, operatorId, operatorRole);
        }
        Map<String, Object> summary = new HashMap<>();
        summary.put("ids", ids);
        summary.put("reason", request.getReason());
        summary.put("force", request.getForce());
        writeLog("PACKAGE_BATCH_DELETE", "BULK", null, null, "批量删除包裹完成", summary, operatorId, operatorRole);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public String printWaybill(Long parcelId) {
        Parcel parcel = getParcel(parcelId);
        parcelMapper.update(null, new LambdaUpdateWrapper<Parcel>()
                .eq(Parcel::getId, parcelId)
                .set(Parcel::getLabelPrinted, 1));
        Long orderId = packOrderItemMapper.findLatestOrderIdByParcelId(parcelId);
        if (orderId != null) {
            if (!getOrderForUpdate(orderId).canPrintShipmentLabel()) throw new BusinessException("确认到账后才能打印面单");
            Shipment shipment = shipmentMapper.findLatestByOrderId(orderId);
            if (shipment != null && StringUtils.hasText(shipment.getLabelUrl())) {
                return shipment.getLabelUrl();
            }
        }
        return "/api/admin/ops/waybills/" + parcelId + "/label";
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public String printMark(Long parcelId) {
        Parcel parcel = getParcel(parcelId);
        parcelMapper.update(null, new LambdaUpdateWrapper<Parcel>()
                .eq(Parcel::getId, parcelId)
                .set(Parcel::getLabelPrinted, 1));
        return "MARK-" + defaultString(parcel.getSystemNo(), parcel.getTrackingNo());
    }

    @Override
    public List<WarehouseConfig> listWarehouseConfigs() {
        return warehouseConfigMapper.selectList(new LambdaQueryWrapper<WarehouseConfig>()
                .orderByAsc(WarehouseConfig::getWarehouseCode)
                .orderByAsc(WarehouseConfig::getZoneCode)
                .orderByAsc(WarehouseConfig::getLayerNo)
                .orderByAsc(WarehouseConfig::getSlotNo));
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public WarehouseConfig saveWarehouseConfig(WarehouseConfigSaveRequest request, Long operatorId, String operatorRole) {
        lockSlotWarehouse(request.getWarehouseCode());
        WarehouseConfig config = request.getId() != null ? warehouseConfigMapper.selectById(request.getId()) : new WarehouseConfig();
        if (config == null) {
            throw new BusinessException("仓库配置不存在");
        }
        if (config.getId() != null && !Objects.equals(config.getWarehouseCode(), request.getWarehouseCode()))
            throw new BusinessException("库位不属于所选仓库");
        if (config.getId() == null || !Objects.equals(defaultString(config.getZoneCode(), ""), defaultString(request.getZoneCode(), ""))) {
            requireZone(request.getWarehouseCode(), request.getZoneCode());
        }
        if (!StringUtils.hasText(request.getRowNo()) || request.getLayerNo() == null || request.getLayerNo() < 1
                || request.getSlotNo() == null || request.getSlotNo() < 1)
            throw new BusinessException("请填写排号、正整数层号和位号");
        request.setRowNo(request.getRowNo().strip());
        String fullCode = buildFullSlotCode(request);
        if (warehouseConfigMapper.exists(new LambdaQueryWrapper<WarehouseConfig>()
                .eq(WarehouseConfig::getWarehouseCode, request.getWarehouseCode())
                .eq(WarehouseConfig::getFullSlotCode, fullCode)
                .ne(config.getId() != null, WarehouseConfig::getId, config.getId())))
            throw new BusinessException("本仓库已存在库位 " + fullCode + "，请更换排号、层号或位号");
        config.setWarehouseCode(request.getWarehouseCode());
        if (StringUtils.hasText(request.getWarehouseName())) config.setWarehouseName(request.getWarehouseName());
        config.setZoneCode(request.getZoneCode());
        if (StringUtils.hasText(request.getRowNo())) config.setRowNo(request.getRowNo());
        config.setLayerNo(request.getLayerNo());
        config.setSlotNo(request.getSlotNo());
        config.setFullSlotCode(fullCode);
        config.setPackFee(request.getPackFee());
        config.setMaterialFee(request.getMaterialFee());
        config.setInspectionFee(request.getInspectionFee());
        config.setStatus(request.getStatus() == null ? 1 : request.getStatus());
        config.setRemark(request.getRemark());
        if (config.getId() == null) {
            warehouseConfigMapper.insert(config);
        } else {
            warehouseConfigMapper.updateById(config);
        }
        writeLog("WAREHOUSE_CONFIG_SAVE", "WAREHOUSE_CONFIG", String.valueOf(config.getId()), config.getFullSlotCode(),
                "仓库配置保存完成", request, operatorId, operatorRole);
        return config;
    }

    @Override
    public void deleteWarehouseConfig(Long id) {
        warehouseConfigMapper.deleteById(id);
    }

    @Override
    public List<Map<String, Object>> listSlotsWithOccupancy(String warehouseCode) {
        LambdaQueryWrapper<WarehouseConfig> qw = new LambdaQueryWrapper<WarehouseConfig>()
                .orderByAsc(WarehouseConfig::getWarehouseCode)
                .orderByAsc(WarehouseConfig::getZoneCode)
                .orderByAsc(WarehouseConfig::getRowNo)
                .orderByAsc(WarehouseConfig::getLayerNo)
                .orderByAsc(WarehouseConfig::getSlotNo);
        if (StringUtils.hasText(warehouseCode)) {
            qw.eq(WarehouseConfig::getWarehouseCode, warehouseCode);
        }
        List<WarehouseConfig> slots = warehouseConfigMapper.selectList(qw);

        // 待退货包裹在确认寄出前也可能占用库位
        List<Parcel> inStockParcels = parcelMapper.selectList(new LambdaQueryWrapper<Parcel>()
                .in(Parcel::getStatus, Parcel.Status.IN_STOCK, Parcel.Status.PENDING_PICK, Parcel.Status.RETURN_PENDING)
                .eq(StringUtils.hasText(warehouseCode), Parcel::getWarehouseCode, warehouseCode)
                .isNotNull(Parcel::getShelfNo));
        fillLegacyIssueDescriptions(inStockParcels);
        // slotCode -> parcel 映射
        Map<String, Parcel> slotParcelMap = new java.util.HashMap<>();
        for (Parcel p : inStockParcels) {
            if (StringUtils.hasText(p.getShelfNo())) {
                slotParcelMap.put(p.getWarehouseCode() + "/" + p.getShelfNo(), p);
            }
        }
        // 查询用户信息
        java.util.Set<Long> userIds = inStockParcels.stream()
                .map(Parcel::getUserId).filter(uid -> uid != null && uid > 0)
                .collect(java.util.stream.Collectors.toSet());
        Map<Long, SysUser> userMap = new java.util.HashMap<>();
        if (!userIds.isEmpty()) {
            sysUserMapper.selectList(new LambdaQueryWrapper<SysUser>()
                    .in(SysUser::getId, userIds))
                    .forEach(u -> userMap.put(u.getId(), u));
        }

        List<Map<String, Object>> result = new ArrayList<>();
        for (WarehouseConfig slot : slots) {
            Map<String, Object> row = new java.util.LinkedHashMap<>();
            row.put("id", slot.getId());
            row.put("warehouseCode", slot.getWarehouseCode());
            row.put("warehouseName", slot.getWarehouseName());
            row.put("zoneCode", slot.getZoneCode());
            row.put("rowNo", slot.getRowNo());
            row.put("layerNo", slot.getLayerNo());
            row.put("slotNo", slot.getSlotNo());
            row.put("fullSlotCode", slot.getFullSlotCode());
            row.put("status", slot.getStatus());
            row.put("remark", slot.getRemark());
            // 占用情况
            Parcel occupying = slotParcelMap.get(slot.getWarehouseCode() + "/" + slot.getFullSlotCode());
            if (occupying != null) {
                row.put("occupied", true);
                row.put("parcelId", occupying.getId());
                row.put("userId", occupying.getUserId());
                row.put("parcelStatus", occupying.getStatus());
                row.put("isAbnormal", occupying.getIsAbnormal());
                row.put("abnormalType", occupying.getAbnormalType());
                row.put("abnormalRemark", occupying.getAbnormalRemark());
                row.put("goodsName", occupying.getGoodsName());
                row.put("internalRemark", occupying.getInternalRemark());
                row.put("trackingNo", occupying.getWorkTrackingNo());
                row.put("systemNo", occupying.getSystemNo());
                SysUser u = userMap.get(occupying.getUserId());
                row.put("customerName", u != null ? (u.getRealName() != null ? u.getRealName() : u.getUsername()) : "");
                row.put("customerCode", u != null ? u.getCustomerCode() : "");
                row.put("inTime", occupying.getInTime());
            } else {
                row.put("occupied", false);
            }
            result.add(row);
        }
        return result;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public int batchGenerateSlots(Map<String, Object> body, Long operatorId, String operatorRole) {
        String whCode = (String) body.get("warehouseCode");
        String whName = (String) body.getOrDefault("warehouseName", "");
        String zoneCode = (String) body.getOrDefault("zoneCode", "");
        lockSlotWarehouse(whCode);
        requireZone(whCode, zoneCode);
        String rowNo = (String) body.getOrDefault("rowNo", "");
        int layers = toInt(body.get("layers"), 1);
        int slotsPerLayer = toInt(body.get("slotsPerLayer"), 1);
        if (!StringUtils.hasText(rowNo) || layers < 1 || layers > 20 || slotsPerLayer < 1 || slotsPerLayer > 50)
            throw new BusinessException("请填写排号，层数为 1–20，每层位数为 1–50");
        rowNo = rowNo.strip();
        int count = 0;
        for (int layer = 1; layer <= layers; layer++) {
            for (int slot = 1; slot <= slotsPerLayer; slot++) {
                String code = rowNo + "-" + layer + "-" + slot;
                // 检查是否已存在
                Long exists = warehouseConfigMapper.selectCount(new LambdaQueryWrapper<WarehouseConfig>()
                        .eq(WarehouseConfig::getWarehouseCode, whCode)
                        .eq(WarehouseConfig::getFullSlotCode, code));
                if (exists > 0) continue;
                WarehouseConfig cfg = new WarehouseConfig();
                cfg.setWarehouseCode(whCode);
                cfg.setWarehouseName(whName);
                cfg.setZoneCode(zoneCode);
                cfg.setRowNo(rowNo);
                cfg.setLayerNo(layer);
                cfg.setSlotNo(slot);
                cfg.setFullSlotCode(code);
                cfg.setStatus(1);
                warehouseConfigMapper.insert(cfg);
                count++;
            }
        }
        return count;
    }

    private int toInt(Object v, int def) {
        if (v == null) return def;
        try { return Integer.parseInt(v.toString()); } catch (Exception e) { return def; }
    }

    @Override
    public List<Map<String, Object>> pipelineQueue() {
        List<PackOrder> orders = packOrderMapper.selectList(new LambdaQueryWrapper<PackOrder>()
                .in(PackOrder::getStatus, List.of(PackOrder.Status.PAID, PackOrder.Status.PACKING))
                .orderByAsc(PackOrder::getCreatedAt)
                .last("LIMIT 20"));
        List<Map<String, Object>> rows = new ArrayList<>();
        for (PackOrder order : orders) {
            AdminOrderListVO vo = toOrderVO(order);
            Map<String, Object> row = new HashMap<>();
            row.put("orderId", vo.getId());
            row.put("orderNo", vo.getOrderNo());
            row.put("customerName", vo.getCustomerName());
            row.put("packageCount", vo.getPackageCount());
            row.put("stage", vo.getStatus());
            row.put("nextStep", vo.getNextStep());
            rows.add(row);
        }
        return rows;
    }

    @Override
    public List<Map<String, Object>> containerOutboundList() {
        List<Parcel> parcels = parcelMapper.selectList(new LambdaQueryWrapper<Parcel>()
                .eq(Parcel::getStatus, Parcel.Status.SHIPPED)
                .orderByDesc(Parcel::getUpdatedAt)
                .last("LIMIT 20"));
        List<Map<String, Object>> rows = new ArrayList<>();
        for (Parcel parcel : parcels) {
            Map<String, Object> row = new HashMap<>();
            row.put("parcelId", parcel.getId());
            row.put("systemNo", parcel.getSystemNo());
            row.put("trackingNo", parcel.getTrackingNo());
            row.put("containerNo", parcel.getContainerNo());
            row.put("masterWaybillNo", parcel.getMasterWaybillNo());
            row.put("warehouseCode", parcel.getWarehouseCode());
            row.put("signTime", parcel.getSignTime());
            rows.add(row);
        }
        return rows;
    }

    @Override
    public void writeOperationLog(OperationLogRequest request, Long operatorId, String operatorRole) {
        if (STOCK_REMOVE.equalsIgnoreCase(defaultString(request.getOperationType(), "").strip())) {
            throw new BusinessException("下架记录由下架操作生成");
        }
        writeLog(request.getOperationType(), request.getTargetType(), request.getTargetId(), request.getTargetNo(),
                request.getDescription(), request.getExtra(), operatorId, operatorRole);
    }

    private AdminWaybillVO toWaybillVO(Parcel parcel) {
        AdminWaybillVO vo = new AdminWaybillVO();
        SysUser user = sysUserMapper.selectById(parcel.getUserId());
        BeanUtils.copyProperties(parcel, vo);
        vo.setCustomerName(resolveUserName(user));
        vo.setPostCode(parcel.getReceiverPostCode());

        Long orderId = packOrderItemMapper.findLatestOrderIdByParcelId(parcel.getId());
        if (orderId != null) {
            Shipment shipment = shipmentMapper.findLatestByOrderId(orderId);
            ShipmentTrack track = shipmentTrackMapper.findLatestByOrderId(orderId);
            if (shipment != null) {
                vo.setShipTime(shipment.getShipTime());
                if (!StringUtils.hasText(vo.getProviderWaybillNo())) {
                    vo.setProviderWaybillNo(shipment.getInternationalNo());
                }
            }
            if (track != null) {
                vo.setLatestTracking(track.getTrackContent());
            }
        }
        return vo;
    }

    private void fillLegacyIssueDescriptions(List<Parcel> parcels) {
        var missing = parcels.stream().filter(parcel -> Integer.valueOf(1).equals(parcel.getIsAbnormal())
                && !StringUtils.hasText(parcel.getAbnormalRemark()) && parcel.getAbnormalTicketId() != null).toList();
        if (missing.isEmpty()) return;

        var ticketIds = missing.stream().map(Parcel::getAbnormalTicketId).distinct().toList();
        var tickets = abnormalTicketMapper.selectBatchIds(ticketIds).stream()
                .collect(java.util.stream.Collectors.toMap(AbnormalTicket::getId, ticket -> ticket));
        for (Parcel parcel : missing) {
            var ticket = tickets.get(parcel.getAbnormalTicketId());
            if (ticket != null && parcel.getId().equals(ticket.getParcelId())) {
                parcel.setAbnormalRemark(ticket.getDescription());
            }
        }
    }

    private AdminPackageVO toPackageVO(Parcel parcel) {
        AdminPackageVO vo = new AdminPackageVO();
        SysUser user = parcel.getUserId() != null ? sysUserMapper.selectById(parcel.getUserId()) : null;
        vo.setId(parcel.getId());
        vo.setUserId(parcel.getUserId());
        vo.setTrackingNo(parcel.getWorkTrackingNo());
        vo.setSystemNo(parcel.getSystemNo());
        vo.setCustomerName(Long.valueOf(0).equals(parcel.getUserId()) ? "无主件" : resolveUserName(user));
        vo.setCustomerCode(parcel.getCustomerCode());
        vo.setCustomerLevel(parcel.getCustomerLevel());
        vo.setUserRole(user != null ? user.getRole() : null);
        vo.setCustomerRemark(parcel.getRemark());
        vo.setChineseName(parcel.getGoodsName());
        vo.setGoodsType(parcel.getGoodsName());
        vo.setWarehouseCode(parcel.getWarehouseCode());
        vo.setShelfNo(parcel.getShelfNo());
        vo.setPreferredSlotCode(parcel.getPreferredSlotCode());
        vo.setChannelWaybillNo(parcel.getChannelWaybillNo());
        vo.setStatus(parcel.getStatus());
        vo.setStatusLabel(resolveStatusLabel(parcel.getStatus()));
        vo.setIsAbnormal(parcel.getIsAbnormal());
        vo.setAbnormalType(parcel.getAbnormalType());
        vo.setAbnormalRemark(parcel.getAbnormalRemark());
        vo.setReceivedWeight(parcel.getReceiveWeight());
        vo.setForecastWeight(parcel.getForecastWeight());
        vo.setRemark(parcel.getRemark());
        vo.setInternalRemark(parcel.getInternalRemark());
        vo.setReportedAt(parcel.getCreatedAt());
        vo.setSignTime(parcel.getSignTime());
        vo.setInTime(parcel.getInTime());
        vo.setOutTime(parcel.getOutboundTime() != null ? parcel.getOutboundTime() : parcel.getUpdatedAt());
        vo.setOutboundType(parcel.getOutboundType());
        vo.setOutboundTime(parcel.getOutboundTime());
        vo.setOutboundImages(parcel.getOutboundImages());
        vo.setOutboundRemark(parcel.getOutboundRemark());
        vo.setCarrier(parcel.getCarrier());
        vo.setGoodsName(parcel.getGoodsName());
        return vo;
    }

    private String resolveStatusLabel(Integer status) {
        if (status == null) return "未知";
        return switch (status) {
            case 5  -> "待签收";
            case 10 -> "待入库";
            case 20 -> "已入库";
            case 25 -> "待拣货";
            case 30 -> "待打包";
            case 40 -> "已打包";
            case 45 -> "人工出库";
            case 50 -> "已发货";
            case 60 -> "已退货";
            case 70 -> "已取消";
            default -> "未知";
        };
    }

    private AdminOrderListVO toOrderVO(PackOrder order) {
        AdminOrderListVO vo = new AdminOrderListVO();
        SysUser user = sysUserMapper.selectById(order.getUserId());
        LogisticsChannel channel = channelMapper.selectById(order.getChannelId());
        List<PackOrderItem> progress = packOrderItemMapper.selectList(new LambdaQueryWrapper<PackOrderItem>()
                .select(PackOrderItem::getParcelId, PackOrderItem::getPickStatus)
                .eq(PackOrderItem::getOrderId, order.getId()).orderByAsc(PackOrderItem::getId));
        vo.setPickedCount((int) progress.stream().filter(i -> Integer.valueOf(1).equals(i.getPickStatus())).count());
        List<Long> parcelIds = progress.stream().map(PackOrderItem::getParcelId).toList();
        Parcel firstParcel = parcelIds.isEmpty() ? null : parcelMapper.selectById(parcelIds.getFirst());

        vo.setId(order.getId());
        vo.setOrderNo(order.getOrderNo());
        vo.setSourceType(order.getSourceType());
        vo.setOrderType("集运打包");
        vo.setWarehouseCode(firstParcel != null ? firstParcel.getWarehouseCode() : null);
        vo.setSystemNo(firstParcel != null ? firstParcel.getSystemNo() : null);
        vo.setUserId(order.getUserId());
        vo.setUsername(user != null ? user.getUsername() : null);
        vo.setNickname(user != null ? user.getRealName() : null);
        vo.setCsUserId(order.getCsUserId());
        vo.setCustomerName(resolveUserName(user));
        vo.setCustomerCode(resolveCustomerCode(user));
        vo.setCsName("系统客服");
        vo.setReceiverName(order.getReceiverName());
        vo.setReceiverPassport(order.getReceiverPassport());
        vo.setReceiverPhone(order.getReceiverPhone());
        vo.setReceiverAddress(order.getReceiverAddress());
        vo.setReceiverPostCode(order.getReceiverPostCode());
        vo.setReceiverCountry(order.getReceiverCountry());
        vo.setChannelName(channel != null ? channel.getName() : null);
        vo.setProviderType(channel == null ? null : channel.getProviderType());
        vo.setChannelCode(channel != null ? channel.getCode() : null);
        vo.setPackageCount(defaultInt(order.getPackageCount(), progress.size()));
        vo.setBoxCount(defaultInt(order.getBoxCount(), 0));
        vo.setBillingMethod(order.getBillingMethod());
        vo.setPricingMethod(order.getPricingMethod());
        vo.setSettlementMethod(order.getSettlementMethod());
        vo.setBillingWeight(order.getBillingWeight());
        vo.setQuoteAmount(order.getQuoteAmount());
        vo.setPayableAmount(order.getPayableAmount());
        vo.setPaidAmount(order.getPaidAmount());
        vo.setBalanceAmount(order.getBalanceAmount());
        vo.setFinalAmount(order.getFinalAmount());
        vo.setPayStatus(order.getPayStatus());
        vo.setPaymentStatus(order.getPaymentStatus());
        vo.setPrintStatus(order.getPrintStatus());
        vo.setQuoteStatus(order.getQuoteStatus());
        vo.setQuoteRemark(order.getQuoteRemark());
        vo.setCustomerRemark(order.getCustomerRemark());
        vo.setAdminRemark(order.getAdminRemark());
        vo.setServiceSummary(buildServiceSummary(order));
        vo.setMediaRequirement(buildMediaRequirement(order));
        vo.setStatus(buildOrderStatus(order));
        vo.setNextStep(buildNextStep(order));
        vo.setCreatedAt(order.getCreatedAt());
        vo.setPickTime(order.getPickTime());
        vo.setPackTime(order.getPackTime());
        vo.setQuoteTime(order.getQuoteTime() != null ? order.getQuoteTime() : order.getQuotedAt());
        vo.setPayTime(order.getPayTime());
        vo.setShipTime(order.getShipTime());
        vo.setBookingPending(Boolean.TRUE.equals(order.getBookingPending()));
        if (order.canPrintShipmentLabel()) {
            Shipment shipment = shipmentMapper.findLatestByOrderId(order.getId());
            if (shipment != null) {
                vo.setShippingPrepared(true);
                vo.setInternationalNo(shipment.getInternationalNo());
                vo.setProviderWaybillNo(shipment.getProviderWaybillNo());
                vo.setChannelWaybillNo(shipment.getChannelWaybillNo());
                vo.setHuomcWaybillNo(shipment.getHuomcWaybillNo());
                vo.setCarrier(shipment.getCarrier());
                vo.setLabelUrl(shipment.getLabelUrl());
                vo.setShipTime(shipment.getShipTime());
            }
        }
        vo.setReceiveTime(order.getReceiveTime());
        return vo;
    }

    private List<Integer> resolveOrderStatuses(String status) {
        return switch (status) {
            case "PICK_PACK_QUEUE" -> List.of(PackOrder.Status.PENDING_PICK, PackOrder.Status.PENDING_PACK);
            case "PACKED_ORDERS" -> List.of(PackOrder.Status.PENDING_QUOTE, PackOrder.Status.PENDING_PAY,
                    PackOrder.Status.PENDING_CONFIRM, PackOrder.Status.PENDING_SHIP,
                    PackOrder.Status.SHIPPED, PackOrder.Status.COMPLETED);
            case "PENDING_PICK" -> List.of(PackOrder.Status.PENDING_PICK);
            case "PENDING_PACK" -> List.of(PackOrder.Status.PENDING_PACK);
            case "PENDING_QUOTE" -> List.of(PackOrder.Status.PENDING_QUOTE);
            case "PENDING_PAY" -> List.of(PackOrder.Status.PENDING_PAY);
            case "PENDING_CONFIRM" -> List.of(PackOrder.Status.PENDING_CONFIRM);
            case "PAYMENT_QUEUE" -> List.of(PackOrder.Status.PENDING_PAY, PackOrder.Status.PENDING_CONFIRM);
            case "SHIPMENT_HISTORY" -> List.of(PackOrder.Status.SHIPPED, PackOrder.Status.COMPLETED);
            case "PENDING_SHIP", "READY_TO_SHIP" -> List.of(PackOrder.Status.PENDING_SHIP);
            case "SHIPPED" -> List.of(PackOrder.Status.SHIPPED);
            case "COMPLETED" -> List.of(PackOrder.Status.COMPLETED);
            case "OUTBOUND" -> List.of(PackOrder.Status.OUTBOUND);
            case "CANCELLED" -> List.of(PackOrder.Status.CANCELLED);
            case "REFUNDING" -> List.of(PackOrder.Status.REFUNDING);
            case "REFUNDED" -> List.of(PackOrder.Status.REFUNDED);
            default -> List.of(
                    PackOrder.Status.PENDING_PICK, PackOrder.Status.PENDING_PACK,
                    PackOrder.Status.PENDING_QUOTE, PackOrder.Status.PENDING_PAY,
                    PackOrder.Status.PENDING_CONFIRM, PackOrder.Status.PENDING_SHIP,
                    PackOrder.Status.SHIPPED, PackOrder.Status.COMPLETED,
                    PackOrder.Status.OUTBOUND, PackOrder.Status.CANCELLED,
                    PackOrder.Status.REFUNDING, PackOrder.Status.REFUNDED
            );
        };
    }

    private String buildOrderStatus(PackOrder order) {
        return switch (order.getStatus()) {
            case 10 -> "PENDING_PICK";
            case 20 -> "PENDING_PACK";
            case 30 -> "PENDING_QUOTE";
            case 40 -> "PENDING_PAY";
            case 50 -> "PENDING_CONFIRM";
            case 60 -> "PENDING_SHIP";
            case 70 -> "SHIPPED";
            case 80 -> "COMPLETED";
            case 90 -> "OUTBOUND";
            case 100 -> "CANCELLED";
            case 110 -> "REFUNDING";
            case 120 -> "REFUNDED";
            default -> "UNKNOWN";
        };
    }

    private String buildNextStep(PackOrder order) {
        return switch (order.getStatus()) {
            case 10 -> "订单拣货";
            case 20 -> "订单打包";
            case 30 -> "订单报价";
            case 40 -> "等待用户支付";
            case 50 -> "后台确认";
            case 60 -> "发货出库";
            case 70 -> "跟踪轨迹";
            case 80 -> "已完成";
            case 90 -> "已出库";
            case 100 -> "已取消";
            case 110 -> "退款处理中";
            case 120 -> "退款完成";
            default -> "人工处理";
        };
    }

    private String buildServiceSummary(PackOrder order) {
        List<String> services = new ArrayList<>();
        if (order.getSvcPhoto() != null && order.getSvcPhoto() == 1) {
            services.add("拍照");
        }
        if (order.getSvcReinforce() != null && order.getSvcReinforce() == 1) {
            services.add("加固");
        }
        if (order.getSvcRemovePackage() != null && order.getSvcRemovePackage() == 1) {
            services.add("拆外箱");
        }
        return services.isEmpty() ? "标准处理" : String.join(" / ", services);
    }

    private String buildMediaRequirement(PackOrder order) {
        return order.getSvcPhoto() != null && order.getSvcPhoto() == 1 ? "需要拍照" : "无特殊要求";
    }

    private PackOrder getOrder(Long orderId) {
        PackOrder order = packOrderMapper.selectById(orderId);
        if (order == null || order.getDeleted() == 1) {
            throw new BusinessException(ErrorCode.ORDER_NOT_FOUND);
        }
        return order;
    }

    private PackOrder getOrderForUpdate(Long orderId) {
        PackOrder order = packOrderMapper.selectOne(new LambdaQueryWrapper<PackOrder>()
                .eq(PackOrder::getId, orderId)
                .last("FOR UPDATE"));
        if (order == null) {
            throw new BusinessException(ErrorCode.ORDER_NOT_FOUND);
        }
        return order;
    }

    private List<PackOrderItem> listOrderItems(Long orderId) {
        return packOrderItemMapper.selectList(new LambdaQueryWrapper<PackOrderItem>()
                .eq(PackOrderItem::getOrderId, orderId)
                .orderByAsc(PackOrderItem::getId));
    }

    private List<String> outboundPhotos(Parcel parcel) {
        List<String> photos = parseJsonImages(parcel.getOutboundImages());
        if (photos.isEmpty()) {
            List<OrderPickTask> tasks = orderPickTaskMapper.selectList(new LambdaQueryWrapper<OrderPickTask>()
                    .eq(OrderPickTask::getParcelId, parcel.getId())
                    .eq(OrderPickTask::getPickStatus, 1)
                    .orderByDesc(OrderPickTask::getId));
            for (OrderPickTask task : tasks) {
                photos.addAll(parseJsonImages(task.getImagesJson()));
                photos.addAll(parseJsonImages(task.getCameraImagesJson()));
                if (!photos.isEmpty()) break;
            }
        }
        return photos;
    }

    private List<OrderPickDetailVO.PickItem> buildPickItems(Long orderId) {
        List<PackOrderItem> items = listOrderItems(orderId);
        List<OrderPickDetailVO.PickItem> result = new ArrayList<>();
        for (PackOrderItem item : items) {
            Parcel parcel = parcelMapper.selectById(item.getParcelId());
            if (parcel == null) continue;
            OrderPickDetailVO.PickItem v = new OrderPickDetailVO.PickItem();
            v.setItemId(item.getId());
            v.setParcelId(parcel.getId());
            v.setTrackingNo(parcel.getWorkTrackingNo());
            v.setGoodsName(parcel.getGoodsName());
            v.setItemWeight(item.getItemWeight() != null ? item.getItemWeight() : parcel.getReceiveWeight());
            v.setShelfNo(item.getShelfNoSnapshot() != null ? item.getShelfNoSnapshot() : parcel.getShelfNo());
            v.setRemark(parcel.getInternalRemark());
            v.setPickStatus(defaultInt(item.getPickStatus(), 0));
            v.setPickWeight(item.getPickWeight());
            v.setHasOutboundPhoto(v.getPickStatus() == 1 && !outboundPhotos(parcel).isEmpty());
            v.setPickedAt(item.getPickedAt());
            result.add(v);
        }
        result.sort(Comparator.comparing(OrderPickDetailVO.PickItem::getItemId));
        return result;
    }

    private List<OrderQuoteDetailVO.QuotePackageItemVO> buildQuoteItems(Long orderId) {
        List<PackOrderItem> items = listOrderItems(orderId);
        Map<Long, String> boxNos = packOrderBoxMapper.selectList(new LambdaQueryWrapper<PackOrderBox>()
                        .eq(PackOrderBox::getOrderId, orderId)).stream()
                .collect(java.util.stream.Collectors.toMap(PackOrderBox::getId, PackOrderBox::getBoxNo));
        List<OrderQuoteDetailVO.QuotePackageItemVO> result = new ArrayList<>();
        LocalDateTime now = LocalDateTime.now();
        for (PackOrderItem item : items) {
            Parcel parcel = parcelMapper.selectById(item.getParcelId());
            if (parcel == null || defaultInt(parcel.getDeleted(), 0) == 1) continue;
            OrderQuoteDetailVO.QuotePackageItemVO v = new OrderQuoteDetailVO.QuotePackageItemVO();
            v.setParcelId(parcel.getId());
            v.setTrackingNo(parcel.getWorkTrackingNo());
            v.setPackedBoxNo(boxNos.get(item.getPackedBoxId()));
            v.setShelfNo(defaultString(parcel.getShelfNo(), item.getShelfNoSnapshot()));
            v.setInboundTime(parcel.getInTime());
            int inboundDays = parcel.getInTime() == null ? 0 : Math.max((int) java.time.Duration.between(parcel.getInTime(), now).toDays(), 0);
            v.setInboundDays(inboundDays);
            v.setInspectionStatus("未申请");
            v.setInspectionInfo("-");
            v.setInspectionFee(BigDecimal.ZERO);
            v.setStorageBillingDays(inboundDays);
            v.setStorageDailyFee(BigDecimal.ZERO);
            v.setStorageFee(BigDecimal.ZERO);
            result.add(v);
        }
        return result;
    }

    private PackOrderItem findOrderItemByTrackingNo(Long orderId, String trackingNo) {
        PackOrderItem matched = null;
        for (PackOrderItem item : listOrderItems(orderId)) {
            Parcel parcel = parcelMapper.selectById(item.getParcelId());
            if (parcel != null && trackingNo.strip().equalsIgnoreCase(parcel.getWorkTrackingNo())) {
                if (matched != null) {
                    throw new BusinessException("本订单有重复单号，请先核对包裹");
                }
                matched = item;
            }
        }
        return matched;
    }

    private PackOrder ensureOrderForParcel(Parcel parcel, String sourceType, Long operatorId, String operatorRole) {
        Long latestOrderId = packOrderItemMapper.findLatestOrderIdByParcelId(parcel.getId());
        if (latestOrderId != null) {
            PackOrder latest = packOrderMapper.selectById(latestOrderId);
            if (latest != null && latest.getDeleted() == 0
                    && latest.getStatus() != PackOrder.Status.CANCELLED
                    && latest.getStatus() != PackOrder.Status.COMPLETED) {
                return latest;
            }
        }
        UserAgentBind bind = userAgentBindMapper.findByUserId(parcel.getUserId());
        PackOrder order = new PackOrder();
        order.setOrderNo("PK" + DateTimeFormatter.ofPattern("yyyyMMddHHmmssSSS").format(LocalDateTime.now()));
        order.setSourceType(StringUtils.hasText(sourceType) ? sourceType : PackOrder.SourceType.ADMIN_APPLY);
        order.setUserId(parcel.getUserId());
        order.setAgentId(bind != null ? bind.getAgentId() : 0L);
        order.setChannelId(null);
        order.setReceiverName(parcel.getReceiverName());
        order.setReceiverPhone(parcel.getReceiverPhone());
        order.setReceiverPassport(parcel.getReceiverTaxId());
        order.setReceiverPostCode(parcel.getReceiverPostCode());
        order.setReceiverCountry(parcel.getReceiverNation());
        order.setReceiverAddress(parcel.getReceiverAddress());
        order.setWarehouseCode(parcel.getWarehouseCode());
        order.setPaymentStatus(0);
        order.setPrintStatus(0);
        order.setSettlementMethod("PREPAID");
        order.setPricingMethod("PACKAGE");
        order.setQuoteAmount(BigDecimal.ZERO);
        order.setFinalAmount(BigDecimal.ZERO);
        order.setPackageCount(1);
        order.setBoxCount(0);
        order.setStatus(PackOrder.Status.PENDING_PICK);
        order.setPayStatus(PackOrder.PayStatus.UNPAID);
        packOrderMapper.insert(order);
        writeLog("ORDER_AUTO_CREATE_BY_PICK", "ORDER", String.valueOf(order.getId()), order.getOrderNo(),
                "后台拣货自动创建打包订单", null, operatorId, operatorRole);
        return order;
    }

    private PackOrderItem ensureOrderItem(Long orderId, Parcel parcel) {
        PackOrderItem existed = packOrderItemMapper.selectOne(new LambdaQueryWrapper<PackOrderItem>()
                .eq(PackOrderItem::getOrderId, orderId)
                .eq(PackOrderItem::getParcelId, parcel.getId())
                .last("LIMIT 1"));
        if (existed != null) {
            ensurePickTask(orderId, existed, parcel);
            return existed;
        }
        PackOrderItem item = new PackOrderItem();
        item.setOrderId(orderId);
        item.setParcelId(parcel.getId());
        item.setPickStatus(0);
        item.setPackStatus(0);
        item.setItemWeight(parcel.getReceiveWeight());
        item.setShelfNoSnapshot(parcel.getShelfNo());
        packOrderItemMapper.insert(item);
        ensurePickTask(orderId, item, parcel);
        return item;
    }

    private List<String> pickPhotos(OrderPickScanRequest request) {
        List<String> photos = new ArrayList<>();
        if (request.getImages() != null) photos.addAll(request.getImages());
        if (request.getCameraImages() != null) photos.addAll(request.getCameraImages());
        return photos;
    }

    private void requirePickPhotos(OrderPickScanRequest request) {
        requireWorkPhotos(pickPhotos(request), "请拍摄当前小包裹的拆包留证照片");
    }

    private void requireWorkPhotos(List<String> photos, String missingMessage) {
        if (photos == null || photos.isEmpty() || photos.stream().anyMatch(photo -> !StringUtils.hasText(photo))) {
            throw new BusinessException(missingMessage);
        }
        if (JSONUtil.toJsonStr(photos).getBytes(java.nio.charset.StandardCharsets.UTF_8).length > 50_000) {
            throw new BusinessException("照片过大，请压缩后重试");
        }
    }

    private void validatePickWeight(BigDecimal weight) {
        if (!isWorkMeasurement(weight, 3)) {
            throw new BusinessException("请填写大于零的复称重量（kg，最多三位小数）");
        }
    }

    private boolean isWorkMeasurement(BigDecimal value, int decimalPlaces) {
        if (value == null || value.signum() <= 0) return false;
        BigDecimal normalized = value.stripTrailingZeros();
        return normalized.scale() <= decimalPlaces
                && normalized.precision() - normalized.scale() <= 10 - decimalPlaces;
    }

    private void markItemPicked(PackOrder order, PackOrderItem item, OrderPickScanRequest request, Long operatorId, String operatorRole, String logDesc) {
        Parcel parcel = getParcel(item.getParcelId());
        item.setPickStatus(1);
        item.setPickedAt(LocalDateTime.now());
        item.setPickedBy(operatorId);
        item.setShelfNoSnapshot(parcel.getShelfNo());
        item.setItemWeight(parcel.getReceiveWeight());
        item.setPickWeight(request.getPickWeight());
        packOrderItemMapper.updateById(item);

        releaseSlot(parcel.getWarehouseCode(), parcel.getShelfNo());
        parcelMapper.update(null, new LambdaUpdateWrapper<Parcel>()
                .eq(Parcel::getId, parcel.getId())
                .set(Parcel::getStatus, Parcel.Status.PICKED)
                .set(Parcel::getOutboundType, "PICK")
                .set(Parcel::getOutboundTime, LocalDateTime.now())
                .set(Parcel::getOutboundOperator, operatorId)
                .set(Parcel::getOutboundImages, JSONUtil.toJsonStr(pickPhotos(request)))
                .set(StringUtils.hasText(request.getRemark()), Parcel::getOutboundRemark, request.getRemark())
                .set(Parcel::getShelfNo, null));
        updatePickTaskPicked(order.getId(), parcel, item, request, operatorId);
        Map<String, Object> extra = null;
        if (request != null) {
            extra = new HashMap<>();
            extra.put("trackingNo", request.getTrackingNo());
            extra.put("images", request.getImages());
            extra.put("cameraImages", request.getCameraImages());
            extra.put("remark", request.getRemark());
        }
        writeLog("ORDER_PICK_SCAN", "ORDER", String.valueOf(order.getId()), order.getOrderNo(),
                logDesc + "：" + parcel.getTrackingNo(), extra, operatorId, operatorRole);
        writeLog("ORDER_PICK_SCAN", "PARCEL", String.valueOf(parcel.getId()), parcel.getTrackingNo(),
                "包裹拣货下架完成", extra, operatorId, operatorRole);
    }

    private void ensurePickTask(Long orderId, PackOrderItem item, Parcel parcel) {
        OrderPickTask task = orderPickTaskMapper.selectOne(new LambdaQueryWrapper<OrderPickTask>()
                .eq(OrderPickTask::getOrderId, orderId)
                .eq(OrderPickTask::getParcelId, parcel.getId())
                .last("LIMIT 1"));
        if (task != null) {
            return;
        }
        OrderPickTask create = new OrderPickTask();
        create.setOrderId(orderId);
        create.setParcelId(parcel.getId());
        create.setTrackingNo(parcel.getTrackingNo());
        create.setGoodsName(parcel.getGoodsName());
        create.setShelfNo(item.getShelfNoSnapshot() != null ? item.getShelfNoSnapshot() : parcel.getShelfNo());
        create.setItemWeight(item.getItemWeight() != null ? item.getItemWeight() : parcel.getReceiveWeight());
        create.setPickStatus(defaultInt(item.getPickStatus(), 0));
        create.setPickedAt(item.getPickedAt());
        create.setPickedBy(item.getPickedBy());
        orderPickTaskMapper.insert(create);
    }

    private void updatePickTaskPicked(Long orderId, Parcel parcel, PackOrderItem item, OrderPickScanRequest request, Long operatorId) {
        OrderPickTask task = orderPickTaskMapper.selectOne(new LambdaQueryWrapper<OrderPickTask>()
                .eq(OrderPickTask::getOrderId, orderId)
                .eq(OrderPickTask::getParcelId, parcel.getId())
                .last("LIMIT 1"));
        if (task == null) {
            task = new OrderPickTask();
            task.setOrderId(orderId);
            task.setParcelId(parcel.getId());
            task.setTrackingNo(parcel.getTrackingNo());
            task.setGoodsName(parcel.getGoodsName());
            task.setItemWeight(item.getItemWeight() != null ? item.getItemWeight() : parcel.getReceiveWeight());
            task.setShelfNo(item.getShelfNoSnapshot());
            task.setPickStatus(1);
            task.setPickedAt(LocalDateTime.now());
            task.setPickedBy(operatorId);
            if (request != null && request.getImages() != null && !request.getImages().isEmpty()) {
                task.setImagesJson(JSONUtil.toJsonStr(request.getImages()));
            }
            if (request != null && request.getCameraImages() != null && !request.getCameraImages().isEmpty()) {
                task.setCameraImagesJson(JSONUtil.toJsonStr(request.getCameraImages()));
            }
            if (request != null && StringUtils.hasText(request.getRemark())) {
                task.setRemark(request.getRemark());
            }
            orderPickTaskMapper.insert(task);
            return;
        }
        task.setPickStatus(1);
        task.setPickedAt(LocalDateTime.now());
        task.setPickedBy(operatorId);
        task.setShelfNo(item.getShelfNoSnapshot());
        task.setItemWeight(item.getItemWeight());
        if (request != null && request.getImages() != null && !request.getImages().isEmpty()) {
            task.setImagesJson(JSONUtil.toJsonStr(request.getImages()));
        }
        if (request != null && request.getCameraImages() != null && !request.getCameraImages().isEmpty()) {
            task.setCameraImagesJson(JSONUtil.toJsonStr(request.getCameraImages()));
        }
        if (request != null && StringUtils.hasText(request.getRemark())) {
            task.setRemark(request.getRemark());
        }
        orderPickTaskMapper.updateById(task);
    }

    private boolean allItemsPicked(Long orderId) {
        List<PackOrderItem> items = listOrderItems(orderId);
        return !items.isEmpty() && items.stream().allMatch(i -> defaultInt(i.getPickStatus(), 0) == 1);
    }

    private void moveOrderToPendingPack(PackOrder order, Long operatorId) {
        int pkgCount = defaultInt(packOrderItemMapper.countByOrderId(order.getId()), 0);
        packOrderMapper.update(null, new LambdaUpdateWrapper<PackOrder>()
                .eq(PackOrder::getId, order.getId())
                .set(PackOrder::getPackageCount, pkgCount)
                .set(PackOrder::getStatus, PackOrder.Status.PENDING_PACK)
                .set(PackOrder::getPickTime, LocalDateTime.now())
                .set(PackOrder::getPickOperator, operatorId));
        List<Long> parcelIds = packOrderItemMapper.findParcelIdsByOrderId(order.getId());
        if (!parcelIds.isEmpty()) {
            parcelMapper.update(null, new LambdaUpdateWrapper<Parcel>()
                    .in(Parcel::getId, parcelIds)
                    .set(Parcel::getStatus, Parcel.Status.PENDING_PACK));
        }
    }

    private BigDecimal defaultDecimal(BigDecimal val) {
        return val == null ? BigDecimal.ZERO : val;
    }

    private int defaultInt(Integer val, int fallback) {
        return val == null ? fallback : val;
    }

    private BigDecimal calcVolumeM3(BigDecimal l, BigDecimal w, BigDecimal h) {
        if (l == null || w == null || h == null) return BigDecimal.ZERO;
        return l.multiply(w).multiply(h).divide(new BigDecimal("1000000"), 5, RoundingMode.HALF_UP);
    }

    private BigDecimal calcVolumeWeight(BigDecimal l, BigDecimal w, BigDecimal h) {
        if (l == null || w == null || h == null) return BigDecimal.ZERO;
        return l.multiply(w).multiply(h).divide(new BigDecimal("6000"), 3, RoundingMode.HALF_UP);
    }

    private BigDecimal calcDensity(BigDecimal billingWeight, BigDecimal volumeM3) {
        if (volumeM3 == null || volumeM3.compareTo(BigDecimal.ZERO) <= 0) return BigDecimal.ZERO;
        return defaultDecimal(billingWeight).divide(volumeM3, 3, RoundingMode.HALF_UP);
    }

    private Parcel getParcel(Long parcelId) {
        Parcel parcel = parcelMapper.selectById(parcelId);
        if (parcel == null || parcel.getDeleted() == 1) {
            throw new BusinessException(ErrorCode.PARCEL_NOT_FOUND);
        }
        return parcel;
    }

    private Parcel getParcelByTrackingNo(String trackingNo) {
        Parcel parcel = parcelMapper.findByWorkTrackingNo(trackingNo);
        if (parcel == null) {
            throw new BusinessException(ErrorCode.PARCEL_NOT_FOUND);
        }
        return parcel;
    }

    private SysUser resolveTransferUser(PackageTransferRequest request) {
        SysUser user = request.getNewUserId() != null
                ? sysUserMapper.selectById(request.getNewUserId())
                : sysUserMapper.findByCustomerCode(request.getNewCustomerCode());
        if (user == null) {
            throw new BusinessException(ErrorCode.USER_NOT_FOUND);
        }
        return user;
    }

    private String resolveCustomerCode(SysUser user) {
        if (user == null) {
            return null;
        }
        if (!StringUtils.hasText(user.getCustomerCode())) {
            user.setCustomerCode("CUST" + String.format("%06d", user.getId()));
            sysUserMapper.updateById(user);
        }
        return user.getCustomerCode();
    }

    private String resolveUserName(SysUser user) {
        if (user == null) {
            return "";
        }
        return StringUtils.hasText(user.getRealName()) ? user.getRealName() : user.getUsername();
    }

    private void duplicateParcel(Parcel source) {
        Parcel copy = new Parcel();
        BeanUtils.copyProperties(source, copy);
        copy.setId(null);
        copy.setTrackingNo(source.getTrackingNo() + "-COPY-" + System.currentTimeMillis());
        copy.setSystemNo(generateSystemNo());
        copy.setStatus(Parcel.Status.PENDING_IN);
        copy.setInTime(null);
        copy.setInOperator(null);
        copy.setSignTime(null);
        copy.setCreatedAt(null);
        copy.setUpdatedAt(null);
        copy.setDeleted(0);
        parcelMapper.insert(copy);
    }

    private String generateSystemNo() {
        return "SYS" + DateTimeFormatter.ofPattern("yyyyMMddHHmmssSSS").format(LocalDateTime.now());
    }

    private LocalDateTime parseDateTime(String raw, LocalDateTime fallback) {
        if (!StringUtils.hasText(raw)) {
            return fallback;
        }
        if (raw.contains("T")) {
            return LocalDateTime.parse(raw);
        }
        return LocalDateTime.parse(raw, DATE_TIME_FMT);
    }

    private void lockSlotWarehouse(String code) {
        if (!StringUtils.hasText(code) || warehouseMapper.selectOne(new LambdaQueryWrapper<Warehouse>()
                .eq(Warehouse::getCode, code).last("FOR UPDATE")) == null)
            throw new BusinessException("请选择有效仓库");
    }

    private void requireZone(String warehouse, String zone) {
        if (!StringUtils.hasText(zone) || !warehouseConfigMapper.zones(warehouse).contains(zone))
            throw new BusinessException("请先创建并选择本仓库的分区");
    }

    private String buildFullSlotCode(WarehouseConfigSaveRequest request) {
        // 格式：排号-层-位，如 A1-3-5
        String rowPart = StringUtils.hasText(request.getRowNo()) ? request.getRowNo()
                : (StringUtils.hasText(request.getZoneCode()) ? request.getZoneCode() : "A1");
        return rowPart + "-" + request.getLayerNo() + "-" + request.getSlotNo();
    }

    private BoxSpec getEnabledBoxSpec(Long id, String warehouseCode) {
        if (id == null) return null;
        BoxSpec spec = boxSpecMapper.selectById(id);
        if (spec == null || (StringUtils.hasText(spec.getWarehouseCode()) && !spec.getWarehouseCode().equals(warehouseCode)) || defaultInt(spec.getDeleted(), 0) == 1 || defaultInt(spec.getEnabled(), 0) != 1) {
            throw new BusinessException("箱子型号不可用");
        }
        return spec;
    }

    private void checkPackageLimits(LogisticsChannel channel, ShippingRoute route, BigDecimal weight, BigDecimal... dimensions) {
        if (route.getWeightLimit()!=null && route.getWeightLimit().signum()>0 && weight.compareTo(route.getWeightLimit())>0
                || channel.getMinWeightKg()!=null && weight.compareTo(channel.getMinWeightKg())<0)
            throw new BusinessException("封箱实重不符合线路重量限制");
        if (channel.getLongestSideCm()!=null && channel.getLongestSideCm().signum()>0)
            for (var size : dimensions) if (size==null || size.compareTo(channel.getLongestSideCm())>0)
                throw new BusinessException("请核对封箱尺寸与线路最长边限制");
    }

    private ShippingRoute getEnabledRoute(Long id) {
        if (id == null) return null;
        ShippingRoute route = shippingRouteMapper.selectById(id);
        if (route == null || defaultInt(route.getDeleted(), 0) == 1 || defaultInt(route.getEnabled(), 0) != 1) {
            throw new BusinessException("线路不可用");
        }
        return route;
    }

    private PackServiceFee getEnabledPackServiceFee(Long id, String warehouseCode) {
        if (id == null) return null;
        PackServiceFee fee = packServiceFeeMapper.selectById(id);
        if (fee == null || "MATERIAL".equals(fee.getCategory()) || (StringUtils.hasText(fee.getWarehouseCode()) && !fee.getWarehouseCode().equals(warehouseCode)) || defaultInt(fee.getDeleted(), 0) == 1 || defaultInt(fee.getEnabled(), 0) != 1) {
            throw new BusinessException("打包服务费配置不可用");
        }
        return fee;
    }

    private InsuranceConfig getEnabledInsuranceConfig(Long id) {
        if (id == null) return null;
        InsuranceConfig cfg = insuranceConfigMapper.selectById(id);
        if (cfg == null || defaultInt(cfg.getDeleted(), 0) == 1 || defaultInt(cfg.getEnabled(), 0) != 1) {
            throw new BusinessException("保险配置不可用");
        }
        return cfg;
    }

    private BigDecimal calcVolumeWeightByFactor(BigDecimal lengthCm, BigDecimal widthCm, BigDecimal heightCm, BigDecimal factor) {
        BigDecimal f = factor == null || factor.compareTo(BigDecimal.ZERO) <= 0 ? new BigDecimal("6000") : factor;
        return defaultDecimal(lengthCm).multiply(defaultDecimal(widthCm)).multiply(defaultDecimal(heightCm))
                .divide(f, 3, RoundingMode.HALF_UP);
    }

    private BigDecimal calcBillingWeightByRoute(BigDecimal actualWeight, BigDecimal volumeWeight, ShippingRoute route) {
        BigDecimal base;
        String method = defaultString(route.getBillingMethod(), "FIRST_WEIGHT");
        if ("VOLUME".equalsIgnoreCase(method)) {
            base = volumeWeight;
        } else {
            base = defaultDecimal(actualWeight).max(defaultDecimal(volumeWeight));
        }
        BigDecimal unit = route.getRoundingUnit() == null || route.getRoundingUnit().compareTo(BigDecimal.ZERO) <= 0
                ? new BigDecimal("0.1")
                : route.getRoundingUnit();
        return base.divide(unit, 0, RoundingMode.CEILING).multiply(unit);
    }

    private BigDecimal calcRouteFee(ShippingRoute route, BigDecimal billingWeight) {
        List<com.warehouse.module.adminops.entity.RoutePriceRange> ranges = routePriceRangeMapper.selectList(
                new LambdaQueryWrapper<com.warehouse.module.adminops.entity.RoutePriceRange>()
                        .eq(com.warehouse.module.adminops.entity.RoutePriceRange::getRouteId, route.getId())
                        .eq(com.warehouse.module.adminops.entity.RoutePriceRange::getDeleted, 0)
                        .orderByAsc(com.warehouse.module.adminops.entity.RoutePriceRange::getStartWeight)
        );
        for (com.warehouse.module.adminops.entity.RoutePriceRange r : ranges) {
            BigDecimal s = defaultDecimal(r.getStartWeight());
            BigDecimal e = defaultDecimal(r.getEndWeight());
            if (billingWeight.compareTo(s) >= 0 && billingWeight.compareTo(e) <= 0) {
                return defaultDecimal(r.getPrice()).max(defaultDecimal(route.getMinimumFee()));
            }
        }
        int fw = route.getFirstWeightGram() == null ? 0 : route.getFirstWeightGram();
        int ag = route.getAdditionalGram() == null || route.getAdditionalGram() <= 0 ? 100 : route.getAdditionalGram();
        BigDecimal grams = defaultDecimal(billingWeight).multiply(new BigDecimal("1000"));
        BigDecimal fee = defaultDecimal(route.getFirstWeightPrice());
        if (grams.compareTo(new BigDecimal(fw)) > 0) {
            BigDecimal extraGram = grams.subtract(new BigDecimal(fw));
            BigDecimal steps = extraGram.divide(new BigDecimal(ag), 0, RoundingMode.CEILING);
            fee = fee.add(steps.multiply(defaultDecimal(route.getAdditionalPrice())));
        }
        return fee.max(defaultDecimal(route.getMinimumFee()));
    }

    private BigDecimal calcInsuranceFee(InsuranceConfig cfg, BigDecimal baseAmount) {
        BigDecimal fee;
        if ("FIXED".equalsIgnoreCase(defaultString(cfg.getInsuranceType(), "PERCENT"))) {
            fee = defaultDecimal(cfg.getFixedAmount());
        } else {
            fee = defaultDecimal(baseAmount).multiply(defaultDecimal(cfg.getPercent())).setScale(2, RoundingMode.HALF_UP);
        }
        if (cfg.getMaxAmount() != null && fee.compareTo(cfg.getMaxAmount()) > 0) {
            fee = cfg.getMaxAmount();
        }
        return fee;
    }

    private void insertSystemFee(Long orderId, String feeType, String feeName, BigDecimal amount) {
        if (amount == null || amount.compareTo(BigDecimal.ZERO) == 0) return;
        PackOrderFee fee = new PackOrderFee();
        fee.setOrderId(orderId);
        fee.setFeeType(feeType);
        fee.setFeeName(feeName);
        fee.setAmount(amount);
        packOrderFeeMapper.insert(fee);
    }

    private void writeLog(String operationType, String targetType, String targetId, String targetNo,
                          String description, Object extra, Long operatorId, String operatorRole) {
        OperationLog log = new OperationLog();
        log.setOperationType(defaultString(operationType, "UNKNOWN"));
        log.setTargetType(defaultString(targetType, "UNKNOWN"));
        log.setTargetId(targetId);
        log.setTargetNo(targetNo);
        log.setDescription(description);
        log.setExtraJson(extra == null ? null : JSONUtil.toJsonStr(extra));
        log.setOperatorId(operatorId);
        log.setOperatorRole(operatorRole);
        operationLogMapper.insert(log);

        String normalizedTarget = defaultString(targetType, "UNKNOWN").toUpperCase();
        String extraJson = extra == null ? null : JSONUtil.toJsonStr(extra);
        if ("ORDER".equals(normalizedTarget)) {
            OrderLogEntry orderLog = new OrderLogEntry();
            orderLog.setOrderId(parseLongSafely(targetId));
            orderLog.setOrderNo(targetNo);
            orderLog.setOperationType(defaultString(operationType, "UNKNOWN"));
            orderLog.setDescription(description);
            orderLog.setExtraJson(extraJson);
            orderLog.setOperatorId(operatorId);
            orderLog.setOperatorRole(operatorRole);
            orderLogEntryMapper.insert(orderLog);
        }
        if ("PARCEL".equals(normalizedTarget) || "PACKAGE".equals(normalizedTarget)) {
            PackageLogEntry packageLog = new PackageLogEntry();
            packageLog.setParcelId(parseLongSafely(targetId));
            packageLog.setTrackingNo(targetNo);
            packageLog.setOperationType(defaultString(operationType, "UNKNOWN"));
            packageLog.setDescription(description);
            packageLog.setExtraJson(extraJson);
            packageLog.setOperatorId(operatorId);
            packageLog.setOperatorRole(operatorRole);
            packageLogEntryMapper.insert(packageLog);
        }
    }

    private String appendRemark(String existing, String addition) {
        if (!StringUtils.hasText(existing)) {
            return addition;
        }
        return existing + " | " + addition;
    }

    private String defaultString(String value, String fallback) {
        return StringUtils.hasText(value) ? value : fallback;
    }

    private Long parseLongSafely(String value) {
        if (!StringUtils.hasText(value)) {
            return null;
        }
        try {
            return Long.parseLong(value);
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private Map<String, Object> buildImageGroup(String stage, String title, boolean visible, List<String> images) {
        Map<String, Object> g = new HashMap<>();
        g.put("stage", stage);
        g.put("title", title);
        g.put("visible", visible);
        g.put("images", images == null ? List.of() : images);
        return g;
    }

    private List<String> parseJsonImages(String json) {
        if (!StringUtils.hasText(json)) return new ArrayList<>();
        try {
            Object parsed = JSONUtil.parse(json);
            if (parsed instanceof cn.hutool.json.JSONArray arr) {
                List<String> list = new ArrayList<>();
                for (Object o : arr) {
                    if (o != null) list.add(String.valueOf(o));
                }
                return list;
            }
        } catch (Exception ignored) {
        }
        return new ArrayList<>();
    }
}
