package com.warehouse.module.shipment.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;

import java.time.LocalDate;
import java.time.LocalDateTime;

@Data
@TableName("shipment")
public class Shipment {

    public static final int PREPARED = 0;
    public static final int DISPATCHED = 1;

    @TableId(type = IdType.AUTO)
    private Long id;
    private Long orderId;
    private String internationalNo;
    private String providerWaybillNo;
    private String channelWaybillNo;
    private String huomcWaybillNo;
    private String carrier;
    private LocalDateTime shipTime;
    private LocalDate estimatedArrival;
    private String trackingUrl;
    private String labelUrl;

    /** 面单PDF Base64内容（从邮政接口获取后存储，用于前端直接打印，避免二次调用接口） */
    private String labelBase64;

    /** 货满舱客户参考号，用于轨迹查询 */
    private String shipperHawbCode;

    /** 最后一次轨迹同步时间 */
    private LocalDateTime trackSyncedAt;

    private String customsDocUrl;
    private String shipImages;
    private Integer status;
    private Long operatorId;
    private String remark;

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createdAt;

    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updatedAt;
}
