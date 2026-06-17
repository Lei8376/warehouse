package com.warehouse.module.adminops.service.impl;

import cn.hutool.json.JSONUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.warehouse.common.BusinessException;
import com.warehouse.common.ErrorCode;
import com.warehouse.module.adminops.dto.AdminCreatePackageRequest;
import com.warehouse.module.adminops.dto.AdminCreatePackOrderRequest;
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
import com.warehouse.module.adminops.dto.OutboundRequest;
import com.warehouse.module.adminops.dto.PackageOutboundModifyRequest;
import com.warehouse.module.adminops.dto.PackageBatchDeleteRequest;
import com.warehouse.module.adminops.dto.PackageReturnRequest;
import com.warehouse.module.adminops.dto.PackageSignRequest;
import com.warehouse.module.adminops.dto.PackageTransferRequest;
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
import com.warehouse.module.adminops.service.AdminOpsService;
import com.warehouse.module.adminops.vo.AdminOrderListVO;
import com.warehouse.module.adminops.vo.AdminPackOrderCreateResultVO;
import com.warehouse.module.adminops.vo.AdminPackageVO;
import com.warehouse.module.adminops.vo.AdminWaybillVO;
import com.warehouse.module.adminops.vo.InStockUserVO;
import com.warehouse.module.adminops.vo.OrderPackDetailVO;
import com.warehouse.module.adminops.vo.OrderPickDetailVO;
import com.warehouse.module.adminops.vo.OrderQuoteDetailVO;
import com.warehouse.module.agent.entity.UserAgentBind;
import com.warehouse.module.agent.mapper.UserAgentBindMapper;
import com.warehouse.module.address.entity.ReceiverAddress;
import com.warehouse.module.address.mapper.ReceiverAddressMapper;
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
import java.util.Objects;

@Service
@RequiredArgsConstructor
public class AdminOpsServiceImpl implements AdminOpsService {

    private static final DateTimeFormatter DATE_TIME_FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    private final ParcelMapper parcelMapper;
    private final ReceiverAddressMapper receiverAddressMapper;
    private final SysUserMapper sysUserMapper;
    private final UserAgentBindMapper userAgentBindMapper;
    private final PackOrderMapper packOrderMapper;
    private final PackOrderItemMapper packOrderItemMapper;
    private final PackOrderBoxMapper packOrderBoxMapper;
    private final PackOrderFeeMapper packOrderFeeMapper;
    private final OrderPickTaskMapper orderPickTaskMapper;
    private final OrderLogEntryMapper orderLogEntryMapper;
    private final PackageLogEntryMapper packageLogEntryMapper;
    private final ShipmentMapper shipmentMapper;
    private final ShipmentTrackMapper shipmentTrackMapper;
    private final LogisticsChannelMapper channelMapper;
    private final WarehouseConfigMapper warehouseConfigMapper;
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
                        .or().like(Parcel::getSystemNo, keyword)
                        .or().like(Parcel::getCustomerCode, keyword)
                        .or().like(Parcel::getProviderWaybillNo, keyword)
                        .or().like(Parcel::getChannelWaybillNo, keyword)
                        .or().like(Parcel::getReceiverName, keyword))
                .orderByDesc(Parcel::getCreatedAt);

        Page<Parcel> parcelPage = parcelMapper.selectPage(page, wrapper);
        Page<AdminWaybillVO> result = new Page<>(parcelPage.getCurrent(), parcelPage.getSize(), parcelPage.getTotal());
        result.setRecords(parcelPage.getRecords().stream().map(this::toWaybillVO).toList());
        return result;
    }

    @Override
    public IPage<AdminPackageVO> pagePackages(Integer current, Integer size, Integer status, boolean outboundOnly, String keyword, String searchType, LocalDate dateFrom, LocalDate dateTo) {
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
                case "tracking" -> wrapper.and(q -> q
                        .like(Parcel::getTrackingNo, keyword)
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
                if (dateTo != null) wrapper.le(Parcel::getInTime, dateTo.atTime(23, 59, 59));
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
    public IPage<AdminOrderListVO> pageOrders(Integer current, Integer size, String status, String keyword, Long userId, String customerCode, LocalDate dateFrom, LocalDate dateTo) {
        Page<PackOrder> page = new Page<>(current, size);
        LambdaQueryWrapper<PackOrder> wrapper = new LambdaQueryWrapper<PackOrder>()
                .orderByDesc(PackOrder::getCreatedAt);
        if (userId != null) {
            wrapper.eq(PackOrder::getUserId, userId);
        }
        List<Long> keywordOrderIds = List.of();
        if (StringUtils.hasText(keyword)) {
            List<Parcel> matchedParcels = parcelMapper.selectList(new LambdaQueryWrapper<Parcel>()
                    .like(Parcel::getTrackingNo, keyword)
                    .eq(Parcel::getDeleted, 0)
                    .last("LIMIT 50"));
            if (matchedParcels != null && !matchedParcels.isEmpty()) {
                keywordOrderIds = matchedParcels.stream()
                        .map(Parcel::getId)
                        .map(packOrderItemMapper::findLatestOrderIdByParcelId)
                        .filter(Objects::nonNull)
                        .distinct()
                        .toList();
            }
        }
        if (StringUtils.hasText(keyword)) {
            List<Long> finalKeywordOrderIds = keywordOrderIds;
            wrapper.and(w -> w.like(PackOrder::getOrderNo, keyword)
                    .or().like(PackOrder::getReceiverName, keyword)
                    .or().like(PackOrder::getReceiverPhone, keyword)
                    .or().like(PackOrder::getReceiverAddress, keyword)
                    .or(finalKeywordOrderIds != null && !finalKeywordOrderIds.isEmpty(), x -> x.in(PackOrder::getId, finalKeywordOrderIds)));
        }
        if (StringUtils.hasText(status) && !"ALL".equalsIgnoreCase(status)) {
            wrapper.in(PackOrder::getStatus, resolveOrderStatuses(status));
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
        result.setRecords(orderPage.getRecords().stream().map(this::toOrderVO).toList());
        return result;
    }

    @Override
    public IPage<InStockUserVO> pageInStockUsers(Integer current, Integer size, String keyword, LocalDate dateFrom, LocalDate dateTo) {
        LambdaQueryWrapper<Parcel> wrapper = new LambdaQueryWrapper<Parcel>()
                .eq(Parcel::getStatus, Parcel.Status.IN_STOCK)
                .eq(Parcel::getDeleted, 0)
                .orderByDesc(Parcel::getInTime);
        if (dateFrom != null) wrapper.ge(Parcel::getInTime, dateFrom.atStartOfDay());
        if (dateTo != null) wrapper.le(Parcel::getInTime, dateTo.atTime(23, 59, 59));
        if (StringUtils.hasText(keyword)) {
            wrapper.and(w -> w.like(Parcel::getTrackingNo, keyword)
                    .or().like(Parcel::getGoodsName, keyword)
                    .or().like(Parcel::getCustomerCode, keyword));
        }

        List<Parcel> parcels = parcelMapper.selectList(wrapper);
        Map<Long, InStockUserVO> grouped = new HashMap<>();
        for (Parcel parcel : parcels) {
            if (parcel.getUserId() == null) continue;
            SysUser user = sysUserMapper.selectById(parcel.getUserId());
            if (StringUtils.hasText(keyword) && user != null) {
                String userText = defaultString(user.getUsername(), "") + " " + defaultString(user.getRealName(), "") + " " + defaultString(user.getCustomerCode(), "");
                String parcelText = defaultString(parcel.getTrackingNo(), "") + " " + defaultString(parcel.getGoodsName(), "") + " " + defaultString(parcel.getCustomerCode(), "");
                if (!userText.toLowerCase().contains(keyword.toLowerCase()) && !parcelText.toLowerCase().contains(keyword.toLowerCase())) {
                    continue;
                }
            }
            InStockUserVO vo = grouped.computeIfAbsent(parcel.getUserId(), id -> {
                InStockUserVO x = new InStockUserVO();
                x.setUserId(id);
                x.setUsername(resolveUserName(user));
                x.setCustomerCode(resolveCustomerCode(user));
                x.setPhone(user != null ? user.getPhone() : null);
                x.setAvailableParcelCount(0);
                x.setTotalWeight(BigDecimal.ZERO);
                return x;
            });
            vo.setAvailableParcelCount(defaultInt(vo.getAvailableParcelCount(), 0) + 1);
            vo.setTotalWeight(defaultDecimal(vo.getTotalWeight()).add(defaultDecimal(parcel.getReceiveWeight())));
            LocalDateTime inTime = parcel.getInTime();
            if (inTime != null && (vo.getFirstInTime() == null || inTime.isBefore(vo.getFirstInTime()))) vo.setFirstInTime(inTime);
            if (inTime != null && (vo.getLastInTime() == null || inTime.isAfter(vo.getLastInTime()))) vo.setLastInTime(inTime);
            vo.setWarehouseSummary(appendUnique(vo.getWarehouseSummary(), parcel.getWarehouseCode()));
            vo.setShelfSummary(appendUnique(vo.getShelfSummary(), parcel.getShelfNo()));
            vo.setRemark(appendUnique(vo.getRemark(), parcel.getRemark()));
        }

        List<InStockUserVO> rows = grouped.values().stream()
                .sorted(Comparator.comparing(InStockUserVO::getLastInTime, Comparator.nullsLast(Comparator.reverseOrder())))
                .toList();
        int from = Math.max(0, (current - 1) * size);
        int to = Math.min(rows.size(), from + size);
        Page<InStockUserVO> result = new Page<>(current, size, rows.size());
        result.setRecords(from >= rows.size() ? List.of() : rows.subList(from, to));
        return result;
    }

    @Override
    public List<AdminPackageVO> listUserInStockParcels(Long userId, String keyword, String warehouseCode, LocalDate dateFrom, LocalDate dateTo) {
        LambdaQueryWrapper<Parcel> wrapper = new LambdaQueryWrapper<Parcel>()
                .eq(Parcel::getUserId, userId)
                .eq(Parcel::getStatus, Parcel.Status.IN_STOCK)
                .eq(Parcel::getDeleted, 0)
                .orderByDesc(Parcel::getInTime);
        if (StringUtils.hasText(keyword)) {
            wrapper.and(w -> w.like(Parcel::getTrackingNo, keyword)
                    .or().like(Parcel::getGoodsName, keyword)
                    .or().like(Parcel::getShelfNo, keyword));
        }
        if (StringUtils.hasText(warehouseCode)) wrapper.eq(Parcel::getWarehouseCode, warehouseCode);
        if (dateFrom != null) wrapper.ge(Parcel::getInTime, dateFrom.atStartOfDay());
        if (dateTo != null) wrapper.le(Parcel::getInTime, dateTo.atTime(23, 59, 59));
        return parcelMapper.selectList(wrapper).stream().map(this::toPackageVO).toList();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public AdminPackOrderCreateResultVO createAdminPackOrder(AdminCreatePackOrderRequest request, Long operatorId, String operatorRole) {
        if (request == null || request.getUserId() == null) throw new BusinessException("请选择用户");
        if (request.getParcelIds() == null || request.getParcelIds().isEmpty()) throw new BusinessException("请至少选择一个包裹");
        SysUser user = sysUserMapper.selectById(request.getUserId());
        if (user == null || defaultInt(user.getDeleted(), 0) == 1) throw new BusinessException("用户不存在");

        List<Parcel> parcels = parcelMapper.selectList(new LambdaQueryWrapper<Parcel>()
                .in(Parcel::getId, request.getParcelIds())
                .eq(Parcel::getUserId, request.getUserId())
                .eq(Parcel::getStatus, Parcel.Status.IN_STOCK)
                .eq(Parcel::getDeleted, 0));
        if (parcels.size() != request.getParcelIds().size()) {
            throw new BusinessException("请选择该用户名下的已入库包裹");
        }

        PackOrder order = new PackOrder();
        order.setOrderNo("PK" + DateTimeFormatter.ofPattern("yyyyMMddHHmmssSSS").format(LocalDateTime.now()));
        order.setSourceType(PackOrder.SourceType.ADMIN_APPLY);
        order.setUserId(request.getUserId());
        UserAgentBind bind = userAgentBindMapper.findByUserId(request.getUserId());
        order.setAgentId(bind != null ? bind.getAgentId() : 0L);
        order.setWarehouseCode(parcels.getFirst().getWarehouseCode());
        order.setAdminRemark(request.getRemark());
        order.setPaymentStatus(0);
        order.setPrintStatus(0);
        order.setSettlementMethod("PREPAID");
        order.setPricingMethod("PACKAGE");
        order.setQuoteAmount(BigDecimal.ZERO);
        order.setFinalAmount(BigDecimal.ZERO);
        order.setPackageCount(parcels.size());
        order.setBoxCount(0);
        order.setStatus(PackOrder.Status.PENDING_PICK);
        order.setPayStatus(PackOrder.PayStatus.UNPAID);

        if (request.getAddressId() != null) {
            ReceiverAddress addr = receiverAddressMapper.selectById(request.getAddressId());
            if (addr != null && request.getUserId().equals(addr.getUserId()) && defaultInt(addr.getDeleted(), 0) == 0) {
                order.setReceiverName(addr.getName());
                order.setReceiverPhone(StringUtils.hasText(addr.getMobile()) ? addr.getMobile() : addr.getPhone());
                order.setReceiverPostCode(addr.getPostCode());
                order.setReceiverCountry(addr.getNation());
                order.setReceiverAddress(addr.getAddress());
                order.setReceiverPassport(addr.getTaxId());
            }
        }
        packOrderMapper.insert(order);

        for (Parcel parcel : parcels) {
            PackOrderItem item = new PackOrderItem();
            item.setOrderId(order.getId());
            item.setParcelId(parcel.getId());
            item.setPickStatus(0);
            item.setPackStatus(0);
            item.setItemWeight(parcel.getReceiveWeight());
            item.setShelfNoSnapshot(parcel.getShelfNo());
            packOrderItemMapper.insert(item);
            parcel.setStatus(Parcel.Status.PENDING_PICK);
            parcelMapper.updateById(parcel);
        }

        writeLog("ADMIN_CREATE_PACK_ORDER", "ORDER", String.valueOf(order.getId()), order.getOrderNo(),
                "后台代客提交打包申请", request, operatorId, operatorRole);

        AdminPackOrderCreateResultVO result = new AdminPackOrderCreateResultVO();
        result.setOrderId(order.getId());
        result.setOrderNo(order.getOrderNo());
        result.setStatus(buildOrderStatus(order));
        return result;
    }

    @Override
    public List<Map<String, Object>> listUserAddresses(Long userId) {
        return receiverAddressMapper.findByUserId(userId).stream().map(addr -> {
            Map<String, Object> row = new HashMap<>();
            row.put("id", addr.getId());
            row.put("receiverName", addr.getName());
            row.put("receiverPhone", StringUtils.hasText(addr.getMobile()) ? addr.getMobile() : addr.getPhone());
            row.put("receiverNation", addr.getNation());
            row.put("receiverProvince", addr.getProvince());
            row.put("receiverCity", addr.getCity());
            row.put("receiverAddress", addr.getAddress());
            row.put("receiverPostCode", addr.getPostCode());
            row.put("receiverPassport", addr.getTaxId());
            row.put("isDefault", addr.getIsDefault());
            return row;
        }).toList();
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
    public OrderPickDetailVO getOrderPickDetail(Long orderId) {
        PackOrder order = getOrder(orderId);
        OrderPickDetailVO vo = new OrderPickDetailVO();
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
        PackOrder order = getOrder(orderId);
        PackOrderItem item = findOrderItemByTrackingNo(orderId, request.getTrackingNo());
        if (item == null) {
            throw new BusinessException("该包裹不在当前订单中");
        }
        if (item.getPickStatus() != null && item.getPickStatus() == 1) {
            return;
        }
        markItemPicked(order, item, request, operatorId, operatorRole, "订单拣货扫码");
        if (allItemsPicked(orderId)) {
            moveOrderToPendingPack(order, operatorId);
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void addPickItem(Long orderId, OrderPickAddRequest request, Long operatorId, String operatorRole) {
        PackOrder order = getOrder(orderId);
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
        PackOrder order = getOrder(orderId);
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

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void deletePickOrder(Long orderId, Long operatorId, String operatorRole) {
        PackOrder order = getOrder(orderId);
        List<PackOrderItem> items = listOrderItems(orderId);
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
            PackOrder order = packOrderMapper.selectById(orderId);
            if (order == null || defaultInt(order.getDeleted(), 0) == 1) continue;
            int status = defaultInt(order.getStatus(), 0);
            if (status == PackOrder.Status.PENDING_PICK) {
                List<PackOrderItem> items = listOrderItems(orderId);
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
        PackOrder order = getOrder(orderId);
        List<PackOrderItem> items = listOrderItems(orderId);
        for (PackOrderItem item : items) {
            if (item.getPickStatus() != null && item.getPickStatus() == 1) continue;
            markItemPicked(order, item, null, operatorId, operatorRole, "订单一键下架全部");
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
        PackOrder order = getOrder(orderId);
        if (order.getStatus() != PackOrder.Status.PENDING_PACK) {
            throw new BusinessException("当前订单状态不可打包");
        }
        if (request == null || request.getBoxes() == null || request.getBoxes().isEmpty()) {
            throw new BusinessException("请至少新增一个件包");
        }
        if ("ORDER".equalsIgnoreCase(request.getBillingMethod()) && request.getBoxes().size() > 1) {
            throw new BusinessException("订单计费模式仅允许一个件包");
        }
        packOrderBoxMapper.delete(new LambdaQueryWrapper<PackOrderBox>().eq(PackOrderBox::getOrderId, orderId));

        BigDecimal totalBillingWeight = BigDecimal.ZERO;
        for (int i = 0; i < request.getBoxes().size(); i++) {
            OrderPackCompleteRequest.BoxItem boxItem = request.getBoxes().get(i);
            PackOrderBox box = new PackOrderBox();
            box.setOrderId(orderId);
            box.setBoxNo(StringUtils.hasText(boxItem.getBoxNo()) ? boxItem.getBoxNo() : order.getOrderNo() + "-" + (i + 1));
            box.setTrackingNo(boxItem.getTrackingNo());
            box.setBoxSpecId(boxItem.getBoxSpecId());
            box.setRouteId(boxItem.getRouteId());
            box.setServiceFeeId(boxItem.getServiceFeeId());
            box.setInsuranceConfigId(boxItem.getInsuranceConfigId());
            box.setChannelId(boxItem.getChannelId());
            box.setActualWeight(defaultDecimal(boxItem.getActualWeight()));
            box.setWeight(defaultDecimal(boxItem.getWeight()));
            // 箱子型号优先自动带出尺寸和箱费
            BoxSpec spec = getEnabledBoxSpec(boxItem.getBoxSpecId());
            if (spec != null) {
                box.setLengthCm(defaultDecimal(spec.getLength()));
                box.setWidthCm(defaultDecimal(spec.getWidth()));
                box.setHeightCm(defaultDecimal(spec.getHeight()));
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
            PackServiceFee serviceFee = getEnabledPackServiceFee(boxItem.getServiceFeeId());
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
            totalBillingWeight = totalBillingWeight.add(billingWeight);
        }

        // 标记订单包裹打包状态
        List<PackOrderItem> items = listOrderItems(orderId);
        for (PackOrderItem item : items) {
            item.setPackStatus(1);
            item.setPackedAt(LocalDateTime.now());
            packOrderItemMapper.updateById(item);
            Parcel parcel = getParcel(item.getParcelId());
            parcelMapper.update(null, new LambdaUpdateWrapper<Parcel>()
                    .eq(Parcel::getId, item.getParcelId())
                    .set(Parcel::getStatus, Parcel.Status.PACKED));
            writeLog("ORDER_PACK_COMPLETE_ITEM", "PARCEL", String.valueOf(parcel.getId()), parcel.getTrackingNo(),
                    "包裹完成打包处理", request, operatorId, operatorRole);
        }

        packOrderMapper.update(null, new LambdaUpdateWrapper<PackOrder>()
                .eq(PackOrder::getId, orderId)
                .set(PackOrder::getBillingMethod, request.getBillingMethod())
                .set(PackOrder::getBoxCount, request.getBoxes().size())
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
        vo.setOrderId(order.getId());
        vo.setOrderNo(order.getOrderNo());
        vo.setReceiverName(order.getReceiverName());
        vo.setReceiverPhone(order.getReceiverPhone());
        vo.setReceiverPostCode(order.getReceiverPostCode());
        vo.setReceiverPassport(order.getReceiverPassport());
        vo.setReceiverAddress(order.getReceiverAddress());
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
        PackOrder order = getOrder(orderId);
        if (order.getStatus() != PackOrder.Status.PENDING_QUOTE) {
            throw new BusinessException("当前订单状态不可报价");
        }
        if (request.getBoxes() != null && !request.getBoxes().isEmpty()) {
            for (OrderQuoteConfirmRequest.BoxEditItem edit : request.getBoxes()) {
                applyQuoteBoxEdit(orderId, edit);
            }
        }
        List<PackOrderBox> boxes = packOrderBoxMapper.selectList(new LambdaQueryWrapper<PackOrderBox>()
                .eq(PackOrderBox::getOrderId, orderId));
        String billingMethod = defaultString(request.getBillingMethod(), order.getBillingMethod());
        if ("ORDER".equalsIgnoreCase(billingMethod) && boxes.size() > 1) {
            throw new BusinessException("订单计费模式只能有1个件包");
        }
        BigDecimal packageTotal = boxes.stream().map(PackOrderBox::getTotalAmount).filter(v -> v != null)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        BigDecimal remoteFee = defaultDecimal(request.getRemoteFee());
        BigDecimal overweightFee = defaultDecimal(request.getOverweightFee());
        BigDecimal oversizeFee = defaultDecimal(request.getOversizeFee());
        BigDecimal extraFee = defaultDecimal(request.getExtraFee());
        BigDecimal storageFee = defaultDecimal(request.getStorageFee());
        BigDecimal inspectionFee = defaultDecimal(request.getInspectionFee());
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
                fee.setAmount(defaultDecimal(feeItem.getAmount()));
                fee.setRemark(feeItem.getRemark());
                customFeeTotal = customFeeTotal.add(fee.getAmount());
                packOrderFeeMapper.insert(fee);
            }
        }

        BigDecimal total = packageTotal.add(remoteFee).add(overweightFee).add(oversizeFee).add(extraFee)
                .add(storageFee).add(inspectionFee).add(customFeeTotal);
        BigDecimal actualQuote = defaultDecimal(request.getActualQuoteAmount());
        if (actualQuote.compareTo(BigDecimal.ZERO) <= 0) {
            actualQuote = total;
        }

        packOrderMapper.update(null, new LambdaUpdateWrapper<PackOrder>()
                .eq(PackOrder::getId, orderId)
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

        writeLog("ORDER_QUOTE_CONFIRM", "ORDER", String.valueOf(orderId), order.getOrderNo(),
                "订单报价确认，进入待支付", request, operatorId, operatorRole);
    }

    private void applyQuoteBoxEdit(Long orderId, OrderQuoteConfirmRequest.BoxEditItem edit) {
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

        box.setBoxNo(defaultString(edit.getBoxNo(), box.getBoxNo()));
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
                BigDecimal itemBillingWeight = itemWeight.max(itemVolumeWeight);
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
            box.setBoxSpecId(null);
            box.setBoxFee(defaultDecimal(edit.getBoxFee()));
        } else {
            box.setActualWeight(defaultDecimal(edit.getActualWeight()));
            box.setWeight(defaultDecimal(edit.getWeight()));
            BoxSpec spec = getEnabledBoxSpec(edit.getBoxSpecId());
            if (spec != null) {
                box.setLengthCm(defaultDecimal(spec.getLength()));
                box.setWidthCm(defaultDecimal(spec.getWidth()));
                box.setHeightCm(defaultDecimal(spec.getHeight()));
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

        if (route != null) {
            box.setRouteName(route.getRouteName());
            box.setRouteFee(calcRouteFee(route, defaultDecimal(box.getBillingWeight())));
        } else {
            box.setRouteFee(defaultDecimal(edit.getRouteFee()));
            box.setRouteName(null);
        }

        PackServiceFee serviceFee = getEnabledPackServiceFee(edit.getServiceFeeId());
        if (serviceFee != null) box.setOperationFee(defaultDecimal(serviceFee.getPrice()));
        else box.setOperationFee(defaultDecimal(edit.getOperationFee()));
        InsuranceConfig insuranceConfig = getEnabledInsuranceConfig(edit.getInsuranceConfigId());
        if (insuranceConfig != null) {
            box.setInsuranceFee(calcInsuranceFee(insuranceConfig, defaultDecimal(box.getRouteFee()).add(defaultDecimal(box.getBoxFee())).add(defaultDecimal(box.getOperationFee()))));
        } else {
            box.setInsuranceFee(defaultDecimal(edit.getInsuranceFee()));
        }

        box.setCustomFee(defaultDecimal(edit.getCustomFee()));
        box.setTotalAmount(defaultDecimal(box.getRouteFee())
                .add(defaultDecimal(box.getOperationFee()))
                .add(defaultDecimal(box.getBoxFee()))
                .add(defaultDecimal(box.getInsuranceFee()))
                .add(defaultDecimal(box.getCustomFee())));
        box.setImagesJson(edit.getImages() == null ? box.getImagesJson() : JSONUtil.toJsonStr(edit.getImages()));
        if (StringUtils.hasText(edit.getRemark())) box.setRemark(edit.getRemark());
        if (isNew) {
            packOrderBoxMapper.insert(box);
        } else {
            packOrderBoxMapper.updateById(box);
        }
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
        result.put("status", parcel.getStatus());
        List<Map<String, Object>> groups = new ArrayList<>();

        groups.add(buildImageGroup("PRE_DECLARE", "预报图片", true, parseJsonImages(parcel.getPhotoUrls())));
        boolean inboundVisible = parcel.getStatus() != null && parcel.getStatus() >= Parcel.Status.IN_STOCK;
        groups.add(buildImageGroup("INBOUND", "入库照片", inboundVisible, parseJsonImages(parcel.getInboundImages())));
        boolean outboundVisible = parcel.getStatus() != null
                && (parcel.getStatus() == Parcel.Status.OUT_STOCK || parcel.getStatus() >= Parcel.Status.SHIPPED
                || parcel.getOutboundTime() != null);
        groups.add(buildImageGroup("OUTBOUND", "出库照片", outboundVisible, parseJsonImages(parcel.getOutboundImages())));

        result.put("groups", groups);
        return result;
    }

    @Override
    public Map<String, Object> orderFlowImages(Long orderId) {
        PackOrder order = getOrder(orderId);
        List<PackOrderItem> items = listOrderItems(orderId);
        List<Long> parcelIds = items.stream().map(PackOrderItem::getParcelId).toList();
        List<Parcel> parcels = parcelIds.isEmpty() ? List.of() : parcelMapper.selectList(new LambdaQueryWrapper<Parcel>().in(Parcel::getId, parcelIds));

        List<String> inboundImages = new ArrayList<>();
        List<String> preDeclareImages = new ArrayList<>();
        List<String> outboundImages = new ArrayList<>();
        for (Parcel p : parcels) {
            inboundImages.addAll(parseJsonImages(p.getInboundImages()));
            preDeclareImages.addAll(parseJsonImages(p.getPhotoUrls()));
            outboundImages.addAll(parseJsonImages(p.getOutboundImages()));
        }

        List<OrderPickTask> tasks = orderPickTaskMapper.selectList(new LambdaQueryWrapper<OrderPickTask>().eq(OrderPickTask::getOrderId, orderId));
        List<String> pickImages = new ArrayList<>();
        for (OrderPickTask t : tasks) {
            pickImages.addAll(parseJsonImages(t.getImagesJson()));
            pickImages.addAll(parseJsonImages(t.getCameraImagesJson()));
        }

        List<PackOrderBox> boxes = packOrderBoxMapper.selectList(new LambdaQueryWrapper<PackOrderBox>().eq(PackOrderBox::getOrderId, orderId));
        List<String> packImages = new ArrayList<>();
        for (PackOrderBox b : boxes) packImages.addAll(parseJsonImages(b.getImagesJson()));

        Shipment shipment = shipmentMapper.findLatestByOrderId(orderId);
        List<String> shipImages = shipment == null ? List.of() : parseJsonImages(shipment.getShipImages());
        List<String> signImages = order.getStatus() != null && order.getStatus() >= PackOrder.Status.COMPLETED ? preDeclareImages : List.of();

        List<Map<String, Object>> groups = new ArrayList<>();
        if (!inboundImages.isEmpty()) groups.add(buildImageGroup("INBOUND", "入库照片", true, inboundImages));
        if ((order.getStatus() <= PackOrder.Status.PENDING_PACK || !pickImages.isEmpty()) && !pickImages.isEmpty()) groups.add(buildImageGroup("PICK", "拣货照片", true, pickImages));
        if ((order.getStatus() >= PackOrder.Status.PENDING_QUOTE || !packImages.isEmpty()) && !packImages.isEmpty()) groups.add(buildImageGroup("PACK", "打包照片", true, packImages));
        if ((order.getStatus() >= PackOrder.Status.SHIPPED || !shipImages.isEmpty()) && !shipImages.isEmpty()) groups.add(buildImageGroup("SHIP", "发货照片", true, shipImages));
        if ((order.getStatus() >= PackOrder.Status.COMPLETED || !signImages.isEmpty()) && !signImages.isEmpty()) groups.add(buildImageGroup("SIGN", "签收凭证", true, signImages));
        if (groups.isEmpty()) groups.add(buildImageGroup("INBOUND", "入库照片", true, List.of()));

        Map<String, Object> result = new HashMap<>();
        result.put("orderId", orderId);
        result.put("status", buildOrderStatus(order));
        result.put("groups", groups);
        return result;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void signPackage(PackageSignRequest request, Long operatorId, String operatorRole) {
        Parcel parcel = getParcelByTrackingNo(request.getTrackingNo());
        parcelMapper.update(null, new LambdaUpdateWrapper<Parcel>()
                .eq(Parcel::getId, parcel.getId())
                .set(StringUtils.hasText(request.getWarehouseCode()), Parcel::getWarehouseCode, request.getWarehouseCode())
                .set(Parcel::getSignTime, parseDateTime(request.getSignedAt(), LocalDateTime.now()))
                // 签收后必须进入待入库，不能直接变已入库
                .set(Parcel::getStatus, Parcel.Status.PENDING_IN));
        writeLog("PACKAGE_SIGN", "PARCEL", String.valueOf(parcel.getId()), parcel.getTrackingNo(),
                "包裹签收/登记完成", null, operatorId, operatorRole);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public AdminPackageVO createPendingSignPackage(AdminCreatePackageRequest request, Long operatorId, String operatorRole) {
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
        parcel.setStatus(Parcel.Status.PENDING_SIGN);
        parcel.setIsAbnormal(0);
        parcel.setQuantity(1);

        UserAgentBind bind = userAgentBindMapper.findByUserId(user.getId());
        if (bind != null) parcel.setAgentId(bind.getAgentId());
        else parcel.setAgentId(0L);

        parcelMapper.insert(parcel);
        writeLog("PACKAGE_CREATE_PENDING_SIGN", "PARCEL", String.valueOf(parcel.getId()), parcel.getTrackingNo(),
                "管理员创建待签收包裹", null, operatorId, operatorRole);
        return toPackageVO(parcel);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void confirmSign(Long parcelId, Long operatorId, String operatorRole) {
        Parcel parcel = getParcel(parcelId);
        if (parcel.getStatus() != Parcel.Status.PENDING_SIGN) {
            throw new BusinessException(ErrorCode.PARCEL_STATUS_ERROR);
        }
        parcelMapper.update(null, new LambdaUpdateWrapper<Parcel>()
                .eq(Parcel::getId, parcelId)
                .set(Parcel::getStatus, Parcel.Status.PENDING_IN)
                .set(Parcel::getSignTime, LocalDateTime.now()));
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
        markItemPicked(order, item, null, operatorId, operatorRole, "包裹拣货出库");
        if (request.getImages() != null && !request.getImages().isEmpty()) {
            parcelMapper.update(null, new LambdaUpdateWrapper<Parcel>()
                    .eq(Parcel::getId, parcelId)
                    .set(Parcel::getOutboundImages, JSONUtil.toJsonStr(request.getImages()))
                    .set(StringUtils.hasText(request.getRemark()), Parcel::getOutboundRemark, request.getRemark()));
        }
        moveOrderToPendingPack(order, operatorId);
        writeLog("PICK_OUTBOUND", "PARCEL", String.valueOf(parcelId), parcel.getTrackingNo(),
                "拣货出库并关联订单: " + order.getOrderNo(), request, operatorId, operatorRole);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void manualOutbound(Long parcelId, OutboundRequest request, Long operatorId, String operatorRole) {
        Parcel parcel = getParcel(parcelId);
        if (parcel.getStatus() != Parcel.Status.IN_STOCK && parcel.getStatus() != Parcel.Status.PENDING_PICK) {
            throw new BusinessException(ErrorCode.PARCEL_STATUS_ERROR);
        }
        // 释放库位
        releaseSlot(parcel.getWarehouseCode(), parcel.getShelfNo());
        String imagesJson = (request.getImages() != null && !request.getImages().isEmpty())
                ? cn.hutool.json.JSONUtil.toJsonStr(request.getImages()) : null;
        parcelMapper.update(null, new LambdaUpdateWrapper<Parcel>()
                .eq(Parcel::getId, parcelId)
                .set(Parcel::getStatus, Parcel.Status.OUT_STOCK)
                .set(Parcel::getOutboundType, "MANUAL")
                .set(Parcel::getOutboundTime, LocalDateTime.now())
                .set(Parcel::getOutboundOperator, operatorId)
                .set(imagesJson != null, Parcel::getOutboundImages, imagesJson)
                .set(StringUtils.hasText(request.getRemark()), Parcel::getOutboundRemark, request.getRemark())
                .set(Parcel::getInternalRemark,
                        appendRemark(parcel.getInternalRemark(), "人工出库" + (StringUtils.hasText(request.getRemark()) ? "：" + request.getRemark() : ""))));
        writeLog("MANUAL_OUTBOUND", "PARCEL", String.valueOf(parcelId), parcel.getTrackingNo(),
                "人工出库，标注出库类型", request, operatorId, operatorRole);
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
    public void inboundPackage(InboundPackageRequest request, Long operatorId, String operatorRole) {
        Parcel parcel = getParcel(request.getParcelId());
        if (parcel.getStatus() != Parcel.Status.PENDING_IN) {
            throw new BusinessException(ErrorCode.PARCEL_STATUS_ERROR);
        }

        // 未手动指定库位时，按仓库配置自动分配第一个空闲库位，减少扫码入库点击步骤。
        String warehouseCode = StringUtils.hasText(request.getWarehouseCode())
                ? request.getWarehouseCode()
                : defaultString(parcel.getWarehouseCode(), "WH-A1");
        String shelfNo = StringUtils.hasText(request.getShelfNo())
                ? request.getShelfNo()
                : allocateFirstFreeSlot(warehouseCode);
        request.setWarehouseCode(warehouseCode);
        request.setShelfNo(shelfNo);

        // 验证库位存在且空闲（或允许更新已占用的库位）
        if (StringUtils.hasText(shelfNo) && StringUtils.hasText(request.getWarehouseCode())) {
            WarehouseConfig slot = warehouseConfigMapper.selectOne(new LambdaQueryWrapper<WarehouseConfig>()
                    .eq(WarehouseConfig::getWarehouseCode, request.getWarehouseCode())
                    .eq(WarehouseConfig::getFullSlotCode, shelfNo));
            if (slot == null) {
                throw new BusinessException("库位 " + shelfNo + " 不存在，请先在仓库配置中添加");
            }
            if (slot.getStatus() != null && slot.getStatus() == 2 && !Boolean.TRUE.equals(request.getForceOccupy())) {
                throw new BusinessException("库位 " + shelfNo + " 已被占用，请选择空闲库位或勾选强制覆盖");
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
                "包裹入库完成，库位: " + defaultString(shelfNo, "未分配"), request, operatorId, operatorRole);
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

    private String allocateFirstFreeSlot(String warehouseCode) {
        WarehouseConfig slot = warehouseConfigMapper.selectOne(new LambdaQueryWrapper<WarehouseConfig>()
                .eq(StringUtils.hasText(warehouseCode), WarehouseConfig::getWarehouseCode, warehouseCode)
                .eq(WarehouseConfig::getStatus, 1)
                .orderByAsc(WarehouseConfig::getWarehouseCode)
                .orderByAsc(WarehouseConfig::getRowNo)
                .orderByAsc(WarehouseConfig::getLayerNo)
                .orderByAsc(WarehouseConfig::getSlotNo)
                .last("LIMIT 1"));
        if (slot == null) {
            throw new BusinessException("暂无空闲库位，请先在仓库配置中新增或释放库位");
        }
        return slot.getFullSlotCode();
    }

    /** 释放库位（将 warehouse_config.status 置为 1=空闲） */
    private void releaseSlot(String warehouseCode, String shelfNo) {
        if (!StringUtils.hasText(warehouseCode) || !StringUtils.hasText(shelfNo)) return;
        warehouseConfigMapper.update(null, new LambdaUpdateWrapper<WarehouseConfig>()
                .eq(WarehouseConfig::getWarehouseCode, warehouseCode)
                .eq(WarehouseConfig::getFullSlotCode, shelfNo)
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
    public void returnPackage(PackageReturnRequest request, Long operatorId, String operatorRole) {
        Parcel parcel = getParcel(request.getParcelId());
        // 释放库位
        releaseSlot(parcel.getWarehouseCode(), parcel.getShelfNo());
        parcelMapper.update(null, new LambdaUpdateWrapper<Parcel>()
                .eq(Parcel::getId, parcel.getId())
                .set(Parcel::getReturnType, "RETURN_TO_SENDER")
                .set(Parcel::getInternalRemark, appendRemark(parcel.getInternalRemark(),
                        "退件预约号: " + defaultString(request.getReservationNo(), "N/A")
                                + "，退件地址: " + defaultString(request.getReturnAddress(), "N/A")
                                + (StringUtils.hasText(request.getRemark()) ? "，备注: " + request.getRemark() : ""))));
        writeLog("PACKAGE_RETURN", "PARCEL", String.valueOf(parcel.getId()), parcel.getTrackingNo(),
                "包裹退件完成", request, operatorId, operatorRole);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void bulkWaybillAction(BulkWaybillActionRequest request, Long operatorId, String operatorRole) {
        List<Parcel> parcels = parcelMapper.selectBatchIds(request.getIds());
        if (parcels.isEmpty()) {
            return;
        }
        String action = defaultString(request.getAction(), "").toLowerCase();
        switch (request.getAction()) {
            case "receive" -> parcelMapper.update(null, new LambdaUpdateWrapper<Parcel>()
                    .in(Parcel::getId, request.getIds())
                    .set(Parcel::getStatus, Parcel.Status.IN_STOCK)
                    .set(Parcel::getInTime, LocalDateTime.now()));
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
    public void batchDeletePackages(PackageBatchDeleteRequest request, Long operatorId, String operatorRole) {
        List<Long> ids = request == null ? List.of() : request.getIds();
        if (ids == null || ids.isEmpty()) {
            throw new BusinessException("请选择要删除的包裹");
        }
        List<Parcel> parcels = parcelMapper.selectBatchIds(ids);
        if (parcels.isEmpty()) {
            return;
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
        WarehouseConfig config = request.getId() != null ? warehouseConfigMapper.selectById(request.getId()) : new WarehouseConfig();
        if (config == null) {
            throw new BusinessException("仓库配置不存在");
        }
        config.setWarehouseCode(request.getWarehouseCode());
        if (StringUtils.hasText(request.getWarehouseName())) config.setWarehouseName(request.getWarehouseName());
        config.setZoneCode(request.getZoneCode());
        if (StringUtils.hasText(request.getRowNo())) config.setRowNo(request.getRowNo());
        config.setLayerNo(request.getLayerNo());
        config.setSlotNo(request.getSlotNo());
        config.setFullSlotCode(buildFullSlotCode(request));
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

        // 查询占用库位的包裹（已入库且有 shelf_no）
        List<Parcel> inStockParcels = parcelMapper.selectList(new LambdaQueryWrapper<Parcel>()
                .eq(Parcel::getStatus, Parcel.Status.IN_STOCK)
                .isNotNull(Parcel::getShelfNo));
        // slotCode -> parcel 映射
        Map<String, Parcel> slotParcelMap = new java.util.HashMap<>();
        for (Parcel p : inStockParcels) {
            if (StringUtils.hasText(p.getShelfNo())) {
                slotParcelMap.put(p.getShelfNo(), p);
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
            Parcel occupying = slotParcelMap.get(slot.getFullSlotCode());
            if (occupying != null) {
                row.put("occupied", true);
                row.put("parcelId", occupying.getId());
                row.put("trackingNo", occupying.getTrackingNo());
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
        String rowNo = (String) body.getOrDefault("rowNo", "");
        int layers = toInt(body.get("layers"), 1);
        int slotsPerLayer = toInt(body.get("slotsPerLayer"), 1);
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

    private AdminPackageVO toPackageVO(Parcel parcel) {
        AdminPackageVO vo = new AdminPackageVO();
        SysUser user = parcel.getUserId() != null ? sysUserMapper.selectById(parcel.getUserId()) : null;
        vo.setId(parcel.getId());
        vo.setUserId(parcel.getUserId());
        vo.setTrackingNo(parcel.getTrackingNo());
        vo.setSystemNo(parcel.getSystemNo());
        vo.setCustomerName(resolveUserName(user));
        vo.setCustomerCode(parcel.getCustomerCode());
        vo.setCustomerLevel(parcel.getCustomerLevel());
        vo.setUserRole(user != null ? user.getRole() : null);
        vo.setCustomerRemark(parcel.getRemark());
        vo.setChineseName(parcel.getGoodsName());
        vo.setGoodsType(parcel.getGoodsName());
        vo.setWarehouseCode(parcel.getWarehouseCode());
        vo.setShelfNo(parcel.getShelfNo());
        vo.setChannelWaybillNo(parcel.getChannelWaybillNo());
        vo.setStatus(parcel.getStatus());
        vo.setStatusLabel(resolveStatusLabel(parcel.getStatus()));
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
        List<Long> parcelIds = packOrderItemMapper.findParcelIdsByOrderId(order.getId());
        Parcel firstParcel = parcelIds.isEmpty() ? null : parcelMapper.selectById(parcelIds.getFirst());
        List<OrderPickDetailVO.PickItem> pickItems = buildPickItems(order.getId());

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
        vo.setChannelCode(channel != null ? channel.getCode() : null);
        vo.setPackageCount(defaultInt(order.getPackageCount(), packOrderItemMapper.countByOrderId(order.getId())));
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
        vo.setPackages(pickItems.stream().map(this::toPackageSummary).toList());
        vo.setStatus(buildOrderStatus(order));
        vo.setNextStep(buildNextStep(order));
        vo.setCreatedAt(order.getCreatedAt());
        vo.setPickTime(order.getPickTime());
        vo.setPackTime(order.getPackTime());
        vo.setQuoteTime(order.getQuoteTime());
        vo.setPayTime(order.getPayTime());
        vo.setShipTime(order.getShipTime());
        vo.setReceiveTime(order.getReceiveTime());
        return vo;
    }

    private AdminOrderListVO.PackageSummary toPackageSummary(OrderPickDetailVO.PickItem item) {
        AdminOrderListVO.PackageSummary summary = new AdminOrderListVO.PackageSummary();
        summary.setParcelId(item.getParcelId());
        summary.setTrackingNo(item.getTrackingNo());
        summary.setGoodsName(item.getGoodsName());
        summary.setWeight(item.getItemWeight());
        summary.setShelfNo(item.getShelfNo());
        summary.setPickStatus(item.getPickStatus());
        return summary;
    }

    private List<Integer> resolveOrderStatuses(String status) {
        return switch (status) {
            case "PENDING_PICK" -> List.of(PackOrder.Status.PENDING_PICK);
            case "PENDING_PACK" -> List.of(PackOrder.Status.PENDING_PACK);
            case "PENDING_QUOTE" -> List.of(PackOrder.Status.PENDING_QUOTE);
            case "PENDING_PAY" -> List.of(PackOrder.Status.PENDING_PAY);
            case "PENDING_CONFIRM" -> List.of(PackOrder.Status.PENDING_CONFIRM);
            case "PENDING_SHIP" -> List.of(PackOrder.Status.PENDING_SHIP);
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

    private List<PackOrderItem> listOrderItems(Long orderId) {
        return packOrderItemMapper.selectList(new LambdaQueryWrapper<PackOrderItem>()
                .eq(PackOrderItem::getOrderId, orderId)
                .orderByAsc(PackOrderItem::getId));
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
            v.setTrackingNo(parcel.getTrackingNo());
            v.setGoodsName(parcel.getGoodsName());
            v.setItemWeight(item.getItemWeight() != null ? item.getItemWeight() : parcel.getReceiveWeight());
            v.setShelfNo(item.getShelfNoSnapshot() != null ? item.getShelfNoSnapshot() : parcel.getShelfNo());
            v.setRemark(parcel.getInternalRemark());
            v.setPickStatus(defaultInt(item.getPickStatus(), 0));
            v.setPickedAt(item.getPickedAt());
            result.add(v);
        }
        result.sort(Comparator.comparing(OrderPickDetailVO.PickItem::getItemId));
        return result;
    }

    private List<OrderQuoteDetailVO.QuotePackageItemVO> buildQuoteItems(Long orderId) {
        List<PackOrderItem> items = listOrderItems(orderId);
        List<OrderQuoteDetailVO.QuotePackageItemVO> result = new ArrayList<>();
        LocalDateTime now = LocalDateTime.now();
        for (PackOrderItem item : items) {
            Parcel parcel = parcelMapper.selectById(item.getParcelId());
            if (parcel == null || defaultInt(parcel.getDeleted(), 0) == 1) continue;
            OrderQuoteDetailVO.QuotePackageItemVO v = new OrderQuoteDetailVO.QuotePackageItemVO();
            v.setParcelId(parcel.getId());
            v.setTrackingNo(parcel.getTrackingNo());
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
        List<PackOrderItem> items = listOrderItems(orderId);
        for (PackOrderItem item : items) {
            Parcel parcel = parcelMapper.selectById(item.getParcelId());
            if (parcel != null && trackingNo.equalsIgnoreCase(parcel.getTrackingNo())) {
                return item;
            }
        }
        return null;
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

    private void markItemPicked(PackOrder order, PackOrderItem item, OrderPickScanRequest request, Long operatorId, String operatorRole, String logDesc) {
        Parcel parcel = getParcel(item.getParcelId());
        item.setPickStatus(1);
        item.setPickedAt(LocalDateTime.now());
        item.setPickedBy(operatorId);
        item.setShelfNoSnapshot(parcel.getShelfNo());
        item.setItemWeight(parcel.getReceiveWeight());
        packOrderItemMapper.updateById(item);

        releaseSlot(parcel.getWarehouseCode(), parcel.getShelfNo());
        parcelMapper.update(null, new LambdaUpdateWrapper<Parcel>()
                .eq(Parcel::getId, parcel.getId())
                .set(Parcel::getStatus, Parcel.Status.PICKED)
                .set(Parcel::getOutboundType, "PICK")
                .set(Parcel::getOutboundTime, LocalDateTime.now())
                .set(Parcel::getOutboundOperator, operatorId)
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
        return listOrderItems(orderId).stream().allMatch(i -> defaultInt(i.getPickStatus(), 0) == 1);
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

    private String appendUnique(String existing, String value) {
        if (!StringUtils.hasText(value)) return existing;
        if (!StringUtils.hasText(existing)) return value;
        for (String item : existing.split(" / ")) {
            if (value.equals(item)) return existing;
        }
        return existing + " / " + value;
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
        Parcel parcel = parcelMapper.findByTrackingNo(trackingNo);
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

    private String buildFullSlotCode(WarehouseConfigSaveRequest request) {
        // 格式：排号-层-位，如 A1-3-5
        String rowPart = StringUtils.hasText(request.getRowNo()) ? request.getRowNo()
                : (StringUtils.hasText(request.getZoneCode()) ? request.getZoneCode() : "A1");
        return rowPart + "-" + request.getLayerNo() + "-" + request.getSlotNo();
    }

    private BoxSpec getEnabledBoxSpec(Long id) {
        if (id == null) return null;
        BoxSpec spec = boxSpecMapper.selectById(id);
        if (spec == null || defaultInt(spec.getDeleted(), 0) == 1 || defaultInt(spec.getEnabled(), 0) != 1) {
            throw new BusinessException("箱子型号不可用");
        }
        return spec;
    }

    private ShippingRoute getEnabledRoute(Long id) {
        if (id == null) return null;
        ShippingRoute route = shippingRouteMapper.selectById(id);
        if (route == null || defaultInt(route.getDeleted(), 0) == 1 || defaultInt(route.getEnabled(), 0) != 1) {
            throw new BusinessException("线路不可用");
        }
        return route;
    }

    private PackServiceFee getEnabledPackServiceFee(Long id) {
        if (id == null) return null;
        PackServiceFee fee = packServiceFeeMapper.selectById(id);
        if (fee == null || defaultInt(fee.getDeleted(), 0) == 1 || defaultInt(fee.getEnabled(), 0) != 1) {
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
                return defaultDecimal(r.getPrice());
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
        return fee;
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
