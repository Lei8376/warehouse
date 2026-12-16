package com.warehouse.module.order.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@TableName("pack_order_item")
public class PackOrderItem {

    @TableId(type = IdType.AUTO)
    private Long id;
    private Long orderId;
    private Long parcelId;
    private Long packedBoxId;
    private Integer pickStatus;
    private LocalDateTime pickedAt;
    private Long pickedBy;
    private Integer packStatus;
    private LocalDateTime packedAt;
    private BigDecimal itemWeight;
    private BigDecimal pickWeight;
    private String shelfNoSnapshot;
}
