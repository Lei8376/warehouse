package com.warehouse.module.order.vo;

import com.warehouse.module.shipment.vo.ShipmentBoxTracking;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

@Data
@Schema(description = "订单详情VO")
public class OrderVO {

    private Long id;
    private String orderNo;
    private Long userId;
    private Long agentId;
    private Long channelId;
    private String channelName;
    private String receiverName;
    private String receiverPhone;
    private String receiverAddressLabel;
    private List<String> parcelTrackingNos;
    private Integer boxCount;
    private BigDecimal paidAmount;
    private String internationalNo;
    private List<ShipmentBoxTracking> shippingBoxes;
    private String carrier;

    @Schema(description = "增值服务：去外包装")
    private Integer svcRemovePackage;

    @Schema(description = "增值服务：加固")
    private Integer svcReinforce;

    @Schema(description = "增值服务：拍照")
    private Integer svcPhoto;

    @Schema(description = "预估运费（下单时计算，单位元）")
    private BigDecimal estimatedFreight;

    @Schema(description = "实际计费重量（称重后快照）")
    private BigDecimal billingWeight;

    @Schema(description = "订单总金额")
    private BigDecimal totalAmount;
    private BigDecimal payableAmount;

    @Schema(description = "订单状态")
    private Integer status;

    private String statusDesc;

    @Schema(description = "支付状态")
    private Integer payStatus;

    private boolean warehouseCancellationRequired;

    private LocalDateTime payTime;
    private LocalDateTime createdAt;

    @Schema(description = "包裹ID列表")
    private List<Long> parcelIds;

    public String getStatusDesc() {
        if (status == null) return "";
        return switch (status) {
            case 10 -> "待拣货";
            case 20 -> "待打包";
            case 30 -> "待报价";
            case 40 -> "待支付";
            case 50 -> "待确认到账";
            case 60 -> "待发货";
            case 70 -> "已发货";
            case 80 -> "已完成";
            case 90 -> "已出库";
            case 100 -> "已取消";
            case 110 -> "退款中";
            case 120 -> "退款完成";
            default -> "未知";
        };
    }
}
