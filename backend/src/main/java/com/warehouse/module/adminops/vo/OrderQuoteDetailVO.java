package com.warehouse.module.adminops.vo;

import com.warehouse.module.order.entity.PackOrderBox;
import com.warehouse.module.order.entity.PackOrderFee;
import com.warehouse.integration.huomc.HuoMcShipmentDetails;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

@Data
public class OrderQuoteDetailVO {
    private Long orderId;
    private String orderNo;
    private String receiverName;
    private String receiverPhone;
    private String receiverPostCode;
    private String receiverPassport;
    private String receiverAddress;
    private String receiverCountry;
    private String receiverProvince;
    private String receiverCity;
    private String receiverDistrict;
    private boolean customerAddressConfirmed;
    private boolean customerDeclarationConfirmed;
    private Long channelId;
    private Long linkedRouteId;
    private String warehouseCode;
    private HuoMcShipmentDetails shipmentDetails;
    private List<QuoteChannel> channels;

    public record QuoteChannel(Long id, String name, String providerType) {}
    private String billingMethod;
    private BigDecimal packageTotalAmount;
    private BigDecimal routeFeeTotal;
    private BigDecimal boxFeeTotal;
    private BigDecimal packServiceFeeTotal;
    private BigDecimal insuranceFeeTotal;
    private BigDecimal orderTotalAmount;
    private BigDecimal actualQuoteAmount;
    private BigDecimal remoteFee;
    private BigDecimal overweightFee;
    private BigDecimal oversizeFee;
    private BigDecimal extraFee;
    private BigDecimal storageFee;
    private BigDecimal inspectionFee;
    private String quoteRemark;
    private List<QuotePackageItemVO> items;
    private List<PackOrderBox> boxes;
    private List<PackOrderFee> fees;

    @Data
    public static class QuotePackageItemVO {
        private Long parcelId;
        private String trackingNo;
        private String packedBoxNo;
        private String shelfNo;
        private LocalDateTime inboundTime;
        private Integer inboundDays;
        private String inspectionStatus;
        private String inspectionInfo;
        private BigDecimal inspectionFee;
        private Integer storageBillingDays;
        private BigDecimal storageDailyFee;
        private BigDecimal storageFee;
    }
}
