package com.warehouse.integration.provider;

import com.warehouse.module.channel.entity.LogisticsChannel;
import com.warehouse.module.order.entity.PackOrder;
import com.warehouse.module.parcel.entity.Parcel;
import com.warehouse.module.parcel.entity.ParcelItem;

import java.util.List;

/**
 * 物流供应商统一接口（可插拔架构核心）
 *
 * 设计原则：
 *   - 当前实现：HuoMcLogisticsProvider（对接货满舱平台）
 *   - 备用实现：ChinaPostLogisticsProvider（直连中国邮政）
 *   - 未来扩展：自研物流系统只需新增实现类，无需修改 WmsServiceImpl
 *
 * 使用方式：
 *   WmsServiceImpl 通过 LogisticsProviderFactory 根据 channel.providerType
 *   动态选择对应的实现，实现零侵入切换。
 */
public interface LogisticsProvider {

    /**
     * 该提供商对应的 providerType 标识（与 LogisticsChannel.ProviderType 常量对应）
     */
    String getProviderType();

    /**
     * 提交运单，获取运单号和面单
     *
     * @param order     集运订单
     * @param channel   物流渠道配置（含供应商密钥等）
     * @param parcels   订单包含的所有包裹（取收件人信息）
     * @param items     所有包裹的商品明细（用于清关申报）
     * @return 下单结果，包含运单号和面单 URL/Base64
     */
    ShipmentResult submitShipment(PackOrder order,
                                  LogisticsChannel channel,
                                  List<Parcel> parcels,
                                  List<ParcelItem> items);

    /**
     * 撤单（可选实现，默认返回 false）
     *
     * @param waybillNo 供应商运单号
     * @param channel   物流渠道配置
     * @return true=撤单成功
     */
    default boolean cancelShipment(String waybillNo, LogisticsChannel channel) {
        return false;
    }
}
