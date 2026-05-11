package com.warehouse.integration.chinapost;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

/**
 * 中国邮政 API 全局配置
 * 各渠道独立的 ecCompanyId/apiSecret/whCode 在 logistics_channel 表中单独存储
 */
@Data
@Component
@ConfigurationProperties(prefix = "china-post")
public class ChinaPostApiConfig {

    /** 测试环境-获取条码接口 */
    private String barcodeUrl = "https://211.156.197.248:443/pcpErp-web/a/pcp/barCodesAssgine/barCodeService";

    /** 测试环境-订单交运（返回运单号）接口 */
    private String orderUrl = "https://211.156.197.248:443/pcpErp-web/a/pcp/orderService/orderAndCode";

    /** 测试环境-获取面单接口 */
    private String labelUrl = "https://211.156.197.248:443/pcpErp-web/a/pcp/labelService/getLabelByBatchNo";

    /** 测试环境-撤单接口 */
    private String cancelUrl = "https://211.156.197.248:443/pcpErp-web/a/pcp/orderService/orderCancel";

    /** 获取收寄信息接口 */
    private String weighInfoUrl = "https://211.156.197.248:443/pcpErp-web/a/pcp/orderService/getReceiveInfo";

    /** HTTP 连接超时（毫秒） */
    private int connectTimeout = 10000;

    /** HTTP 读取超时（毫秒） */
    private int readTimeout = 30000;
}
