package com.warehouse.module.tracking.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.warehouse.module.tracking.entity.ShipmentTrack;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Select;

@Mapper
public interface ShipmentTrackMapper extends BaseMapper<ShipmentTrack> {

    @Select("SELECT * FROM shipment_track WHERE order_id = #{orderId} ORDER BY track_time DESC, id DESC LIMIT 1")
    ShipmentTrack findLatestByOrderId(Long orderId);
}
