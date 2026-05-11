package com.warehouse.module.adminops.vo;

import com.warehouse.module.order.entity.PackOrderBox;
import lombok.Data;

import java.util.List;

@Data
public class OrderPackDetailVO {
    private Long orderId;
    private String orderNo;
    private String billingMethod;
    private String receiverName;
    private String receiverPhone;
    private String receiverPostCode;
    private String receiverPassport;
    private String receiverAddress;
    private List<OrderPickDetailVO.PickItem> items;
    private List<PackOrderBox> boxes;
}
