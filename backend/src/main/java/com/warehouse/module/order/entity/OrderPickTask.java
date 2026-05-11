package com.warehouse.module.order.entity;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@TableName("order_pick_tasks")
public class OrderPickTask {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long orderId;
    private Long parcelId;
    private String trackingNo;
    private String goodsName;
    private String shelfNo;
    private BigDecimal itemWeight;
    private Integer pickStatus;
    private LocalDateTime pickedAt;
    private Long pickedBy;
    private String imagesJson;
    private String cameraImagesJson;
    private String remark;

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createdAt;

    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updatedAt;
}
