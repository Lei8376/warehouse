package com.warehouse.module.tracking.entity;

import com.baomidou.mybatisplus.annotation.*;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("shipment_track")
@Schema(description = "物流轨迹记录（从货满舱同步）")
public class ShipmentTrack {

    @TableId(type = IdType.AUTO)
    private Long id;

    @Schema(description = "关联集运订单ID")
    private Long orderId;

    @Schema(description = "订单号（冗余）")
    private String orderNo;

    @Schema(description = "货满舱客户参考号")
    private String shipperHawbCode;

    @Schema(description = "轨迹时间")
    private LocalDateTime trackTime;

    @Schema(description = "当前地点")
    private String trackArea;

    @Schema(description = "轨迹描述")
    private String trackContent;

    @Schema(description = "轨迹状态名称")
    private String trackStatus;

    @Schema(description = "轨迹状态码")
    private String trackStatusCode;

    @Schema(description = "同步时间")
    private LocalDateTime syncedAt;
}
