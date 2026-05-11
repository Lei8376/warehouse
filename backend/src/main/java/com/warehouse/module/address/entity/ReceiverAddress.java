package com.warehouse.module.address.entity;

import com.baomidou.mybatisplus.annotation.*;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 收件人地址簿（对应中国邮政接口 receiver 节点）
 * 用户可以保存常用收件人，预报包裹时直接选择
 */
@Data
@TableName("receiver_address")
@Schema(description = "收件人地址")
public class ReceiverAddress {

    @TableId(type = IdType.AUTO)
    private Long id;

    @Schema(description = "归属用户ID")
    private Long userId;

    @Schema(description = "地址别名（如：家、公司）")
    private String alias;

    @Schema(description = "收件人姓名（对应邮政 name 字段）")
    private String name;

    @Schema(description = "收件人公司")
    private String company;

    @Schema(description = "联系人（通常与姓名相同）")
    private String linker;

    @Schema(description = "手机号")
    private String mobile;

    @Schema(description = "固定电话（含区号）")
    private String phone;

    @Schema(description = "邮箱")
    private String email;

    @Schema(description = "收件国家代码（万国邮联2位，如US/RU/GB）")
    private String nation;

    @Schema(description = "省/州")
    private String province;

    @Schema(description = "城市")
    private String city;

    @Schema(description = "区/县")
    private String county;

    @Schema(description = "详细地址")
    private String address;

    @Schema(description = "邮政编码")
    private String postCode;

    @Schema(description = "收件人税号（部分国家必填，如巴西CPF）")
    private String taxId;

    @Schema(description = "是否默认地址：0=否，1=是")
    private Integer isDefault;

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createdAt;

    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updatedAt;

    @TableLogic
    private Integer deleted;
}
