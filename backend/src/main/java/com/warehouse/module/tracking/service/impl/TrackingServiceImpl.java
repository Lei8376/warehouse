package com.warehouse.module.tracking.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.warehouse.common.BusinessException;
import com.warehouse.integration.huomc.HuoMcApiService;
import com.warehouse.integration.huomc.HuoMcOrderResponse;
import com.warehouse.module.order.entity.PackOrder;
import com.warehouse.module.order.mapper.PackOrderMapper;
import com.warehouse.module.order.mapper.PackOrderBoxMapper;
import com.warehouse.module.shipment.entity.Shipment;
import com.warehouse.module.shipment.mapper.ShipmentMapper;
import com.warehouse.module.tracking.entity.ShipmentTrack;
import com.warehouse.module.tracking.mapper.ShipmentTrackMapper;
import com.warehouse.module.tracking.service.TrackingService;
import com.warehouse.module.tracking.vo.TrackingVO;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class TrackingServiceImpl implements TrackingService {

    private final ShipmentTrackMapper trackMapper;
    private final ShipmentMapper shipmentMapper;
    private final PackOrderMapper orderMapper;
    private final PackOrderBoxMapper orderBoxMapper;
    private final HuoMcApiService huoMcApiService;
    private final PlatformTransactionManager transactionManager;

    private static final DateTimeFormatter TRACK_TIME_FMT =
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    @Override
    public TrackingVO queryByOrderId(Long orderId) {
        Shipment shipment = getShipmentByOrderId(orderId);
        List<ShipmentTrack> tracks = loadTracks(orderId);
        return buildVO(orderId, shipment, tracks);
    }

    @Override
    public TrackingVO syncByOrderId(Long orderId) {
        Shipment shipment = getShipmentByOrderId(orderId);
        if (shipment.getShipperHawbCode() == null || shipment.getShipperHawbCode().isBlank()) {
            throw new BusinessException("该订单未绑定货满舱客户参考号，无法同步轨迹");
        }
        doSync(orderId, shipment);
        return buildVO(orderId, getShipmentByOrderId(orderId), loadTracks(orderId));
    }

    @Override
    public TrackingVO queryForUser(Long orderId, Long userId) {
        requireOrderOwner(orderId, userId);
        return queryByOrderId(orderId);
    }

    @Override
    public TrackingVO syncForUser(Long orderId, Long userId) {
        requireOrderOwner(orderId, userId);
        return syncByOrderId(orderId);
    }

    private void requireOrderOwner(Long orderId, Long userId) {
        PackOrder order = orderMapper.selectById(orderId);
        if (order == null || !userId.equals(order.getUserId())) {
            throw new BusinessException("订单不存在或不属于当前账户");
        }
    }

    @Override
    public List<TrackingVO> myTrackingSummary(Long userId) {
        List<PackOrder> orders = orderMapper.selectList(
                new LambdaQueryWrapper<PackOrder>()
                        .eq(PackOrder::getUserId, userId)
                        .in(PackOrder::getStatus, PackOrder.Status.SHIPPED, PackOrder.Status.COMPLETED)
                        .orderByDesc(PackOrder::getCreatedAt)
        );
        if (orders.isEmpty()) return Collections.emptyList();

        List<TrackingVO> result = new ArrayList<>();
        for (PackOrder order : orders) {
            try {
                Shipment shipment = shipmentMapper.findLatestByOrderId(order.getId());
                if (shipment == null) continue;
                List<ShipmentTrack> tracks = loadTracks(order.getId());
                // 只返回最新一条轨迹作为摘要
                List<ShipmentTrack> latest = tracks.isEmpty() ? Collections.emptyList()
                        : Collections.singletonList(tracks.get(0));
                result.add(buildVO(order.getId(), shipment, latest));
            } catch (Exception e) {
                log.warn("获取订单 {} 轨迹摘要失败: {}", order.getId(), e.getMessage());
            }
        }
        return result;
    }

    /**
     * 每6小时定时同步所有已发货且有货满舱单号的订单轨迹
     */
    @Scheduled(fixedDelay = 6 * 60 * 60 * 1000L)
    public void scheduledBatchSync() {
        batchSync();
    }

    @Override
    public void batchSync() {
        List<Shipment> pendingShipments = shipmentMapper.selectList(
                new LambdaQueryWrapper<Shipment>()
                        .ne(Shipment::getStatus, Shipment.PREPARED)
                        .isNotNull(Shipment::getShipperHawbCode)
                        .ne(Shipment::getShipperHawbCode, "")
        );
        if (pendingShipments.isEmpty()) return;

        log.info("开始批量同步轨迹，共 {} 条发货记录", pendingShipments.size());
        int success = 0;
        for (Shipment shipment : pendingShipments) {
            try {
                doSync(shipment.getOrderId(), shipment);
                success++;
            } catch (Exception e) {
                log.warn("同步订单 {} 轨迹失败: {}", shipment.getOrderId(), e.getMessage());
            }
        }
        log.info("批量轨迹同步完成，成功 {}/{}", success, pendingShipments.size());
    }

    // ===================== 私有方法 =====================

    private void doSync(Long orderId, Shipment shipment) {
        LocalDateTime requestedAt = LocalDateTime.now();
        List<HuoMcOrderResponse.TrackingData> trackDataList =
                huoMcApiService.queryTracking(List.of(shipment.getShipperHawbCode()));

        if (trackDataList == null || trackDataList.isEmpty()) return;

        HuoMcOrderResponse.TrackingData data = trackDataList.stream()
                .filter(item -> item != null && shipment.getShipperHawbCode().equals(item.getShipperHawbCode()))
                .findFirst().orElse(null);
        if (data == null || data.getTrackList() == null || data.getTrackList().isEmpty()) return;
        LocalDateTime syncedAt = LocalDateTime.now();

        PackOrder order = orderMapper.selectById(orderId);
        String orderNo = order != null ? order.getOrderNo() : null;

        List<ShipmentTrack> newTracks = data.getTrackList().stream().filter(java.util.Objects::nonNull).map(event -> {
            ShipmentTrack track = new ShipmentTrack();
            track.setOrderId(orderId);
            track.setOrderNo(orderNo);
            track.setShipperHawbCode(shipment.getShipperHawbCode());
            track.setTrackArea(event.getTrackArea());
            track.setTrackContent(event.getTrackContent());
            track.setTrackStatus(event.getTrackStatus());
            track.setTrackStatusCode(event.getTrackStatusCode());
            track.setSyncedAt(syncedAt);
            if (event.getTrackTime() != null && !event.getTrackTime().isBlank()) {
                try {
                    track.setTrackTime(LocalDateTime.parse(event.getTrackTime(), TRACK_TIME_FMT));
                } catch (java.time.format.DateTimeParseException ignored) {
                    // Keep the event without inventing a time the carrier did not report.
                }
            }
            return track;
        }).collect(Collectors.toList());

        if (newTracks.isEmpty()) return;
        new TransactionTemplate(transactionManager).executeWithoutResult(status -> {
            Shipment current = shipmentMapper.lockLatestByOrderId(orderId);
            if (current == null || !shipment.getId().equals(current.getId())
                    || current.getTrackSyncedAt() != null && current.getTrackSyncedAt().isAfter(requestedAt)) return;
            trackMapper.delete(new LambdaQueryWrapper<ShipmentTrack>().eq(ShipmentTrack::getOrderId, orderId));
            newTracks.forEach(trackMapper::insert);
            shipmentMapper.update(null, new LambdaUpdateWrapper<Shipment>()
                    .eq(Shipment::getId, shipment.getId())
                    .set(Shipment::getTrackSyncedAt, syncedAt));
        });

    }

    private Shipment getShipmentByOrderId(Long orderId) {
        Shipment shipment = shipmentMapper.findLatestByOrderId(orderId);
        if (shipment == null || Integer.valueOf(Shipment.PREPARED).equals(shipment.getStatus())) throw new BusinessException("订单尚未发货");
        return shipment;
    }

    private List<ShipmentTrack> loadTracks(Long orderId) {
        return trackMapper.selectList(
                new LambdaQueryWrapper<ShipmentTrack>()
                        .eq(ShipmentTrack::getOrderId, orderId)
                        .orderByDesc(ShipmentTrack::getTrackTime)
        );
    }

    private TrackingVO buildVO(Long orderId, Shipment shipment, List<ShipmentTrack> tracks) {
        PackOrder order = orderMapper.selectById(orderId);

        TrackingVO vo = new TrackingVO();
        vo.setOrderId(orderId);
        vo.setOrderNo(order != null ? order.getOrderNo() : null);
        vo.setShipperHawbCode(shipment.getShipperHawbCode());
        vo.setInternationalNo(shipment.getInternationalNo());
        vo.setShippingBoxes(orderBoxMapper.findTrackingByOrderId(orderId));
        vo.setCarrier(shipment.getCarrier());
        vo.setTrackSyncedAt(shipment.getTrackSyncedAt());

        List<TrackingVO.TrackEventVO> eventVOs = tracks.stream().map(t -> {
            TrackingVO.TrackEventVO e = new TrackingVO.TrackEventVO();
            e.setTrackTime(t.getTrackTime());
            e.setTrackArea(t.getTrackArea());
            e.setTrackContent(t.getTrackContent());
            e.setTrackStatus(t.getTrackStatus());
            e.setTrackStatusCode(t.getTrackStatusCode());
            e.setSyncedAt(t.getSyncedAt());
            return e;
        }).collect(Collectors.toList());
        vo.setTrackList(eventVOs);
        return vo;
    }
}
