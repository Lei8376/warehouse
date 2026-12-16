package com.warehouse.module.parcel.vo;

import com.warehouse.module.parcel.entity.ParcelItem;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

@Data
@Schema(description = "包裹响应VO")
public class ParcelVO {

    private Long id;
    private Long userId;
    private String username;
    private String realName;
    private Long agentId;
    private String customerCode;
    private String customerLevel;
    private String trackingNo;
    private String systemNo;
    private String carrier;
    private String goodsName;
    private BigDecimal declaredValue;
    private BigDecimal forecastWeight;
    private BigDecimal receiveWeight;
    private BigDecimal shipWeight;
    private BigDecimal chargeableWeight;
    private BigDecimal receivableAmount;
    private BigDecimal payableAmount;
    private BigDecimal profitAmount;
    private Integer quantity;
    private String shelfNo;
    private String preferredSlotCode;
    private String warehouseCode;
    private Integer status;
    private String statusDesc;
    private String transportMode;
    private String serviceChannel;
    private String receivingOrg;
    private LocalDateTime inTime;
    private LocalDateTime shipTime;
    private LocalDateTime signTime;
    private Integer isAbnormal;
    private String abnormalType;
    private String abnormalRemark;
    private String photoUrls;
    private String inboundImages;
    private String remark;
    private String internalRemark;
    private String providerWaybillNo;
    private String channelWaybillNo;
    private String masterWaybillNo;
    private String fbaNo;
    private String vatNo;
    private String containerNo;
    private String extraService;
    private Integer labelPrinted;
    private String returnType;

    @Schema(description = "收件人姓名")
    private String receiverName;

    @Schema(description = "目的国代码")
    private String receiverNation;

    @Schema(description = "目的城市")
    private String receiverCity;

    @Schema(description = "商品明细列表（含清关信息）")
    private List<ParcelItem> items;

    private LocalDateTime createdAt;

    public String getStatusDesc() {
        if (status == null) return "";
        return switch (status) {
            case 10 -> "待入库";
            case 20 -> "已入库";
            case 30 -> "待打包";
            case 40 -> "打包中";
            case 50 -> "已发货";
            default -> "未知";
        };
    }
}
