package com.warehouse.module.adminops.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class WarehouseSaveRequest {

    private Long id;
    private String senderName;
    private String senderPhone;
    private String senderAddress;
    private String senderPostCode;


    @NotBlank(message = "仓库代码不能为空")
    private String code;

    @NotBlank(message = "仓库名称不能为空")
    private String name;

    private String province;
    private String city;
    private String district;
    private String address;
    private String managerName;
    private String managerPhone;
    private Integer capacity;
    private Integer status;
    private String remark;
}
