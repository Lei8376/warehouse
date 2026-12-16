package com.warehouse.module.tracking.vo;

import com.warehouse.module.shipment.vo.ShipmentBoxTracking;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.time.LocalDateTime;
import java.util.List;

@Data
@Schema(description = "订单物流轨迹查询结果")
public class TrackingVO {

    @Schema(description = "订单ID")
    private Long orderId;

    @Schema(description = "订单号")
    private String orderNo;

    @Schema(description = "货满舱客户参考号")
    private String shipperHawbCode;

    @Schema(description = "国际运单号")
    private String internationalNo;
    private List<ShipmentBoxTracking> shippingBoxes;
    private String carrier;

    @Schema(description = "最新轨迹同步时间")
    private LocalDateTime trackSyncedAt;

    @Schema(description = "轨迹列表（最新在前）")
    private List<TrackEventVO> trackList;

    @Data
    @Schema(description = "单条轨迹事件")
    public static class TrackEventVO {
        private LocalDateTime trackTime;
        private String trackArea;
        private String trackContent;
        private String trackStatus;
        private String trackStatusCode;
        private LocalDateTime syncedAt;
    }
}
