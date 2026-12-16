package com.warehouse.module.shipment.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.warehouse.module.shipment.entity.Shipment;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Select;

@Mapper
public interface ShipmentMapper extends BaseMapper<Shipment> {

    @Select("SELECT * FROM shipment WHERE order_id = #{orderId} ORDER BY id DESC LIMIT 1")
    Shipment findLatestByOrderId(Long orderId);

    @Select("SELECT * FROM shipment WHERE order_id = #{orderId} ORDER BY id DESC LIMIT 1 FOR UPDATE")
    Shipment lockLatestByOrderId(Long orderId);
}
