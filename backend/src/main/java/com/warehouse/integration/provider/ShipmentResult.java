package com.warehouse.integration.provider;

import lombok.Builder;
import lombok.Data;

import java.util.List;

/**
 * 物流供应商下单结果（统一数据结构）
 * 屏蔽各供应商 API 的差异，向上层业务层提供统一视图
 */
@Data
@Builder
public class ShipmentResult {

    /** 我方订单号（原样返回） */
    private String ourOrderNo;

    /** 供应商系统运单号（如货满舱的 serverHawbCode，中邮的 mailNo） */
    private String providerWaybillNo;

    /** 末端渠道运单号（如实际邮政/快递公司的单号，可用于消费者查询） */
    private String channelWaybillNo;

    /** 面单 URL（货满舱返回 PDF URL，可直接打印） */
    private String labelUrl;

    /** 面单 Base64（中邮接口返回，可解码后打印） */
    private String labelBase64;

    /** 供应商类型标识（如 HUOMC / CHINA_POST） */
    private String providerType;

    private String huomcWaybillNo;
    private List<BoxShipping> boxes;

    public record BoxShipping(String boxNo, String trackNo, String labelUrl) {}

}
