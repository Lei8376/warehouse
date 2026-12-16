package com.warehouse.module.order.mapper;

import com.warehouse.module.shipment.vo.ShipmentBoxTracking;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.warehouse.module.order.entity.PackOrderBox;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Select;

import java.util.List;

@Mapper
public interface PackOrderBoxMapper extends BaseMapper<PackOrderBox> {
    @Select("""
            SELECT box_no AS boxNo, carrier_track_no AS trackNo
            FROM pack_order_box
            WHERE order_id = #{orderId} AND carrier_track_no IS NOT NULL
            ORDER BY id
            """)
    List<ShipmentBoxTracking> findTrackingByOrderId(Long orderId);

}
