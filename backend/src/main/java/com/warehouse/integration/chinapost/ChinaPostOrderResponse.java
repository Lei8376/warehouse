package com.warehouse.integration.chinapost;

import lombok.Data;

/**
 * 中国邮政接口统一响应结构
 */
@Data
public class ChinaPostOrderResponse {

    /** 是否成功（字符串"true"/"false"） */
    private String returnSuccess;

    /** 运单号（模式二：订单交运返回运单号接口才有此字段） */
    private String mailNo;

    /** 错误原因 */
    private String returnReason;

    /** 错误码（S01/S02/B03等） */
    private String returnMsg;
}
