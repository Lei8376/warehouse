package com.warehouse.module.order.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.warehouse.module.order.entity.PackOrderItem;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Select;

import java.util.List;

@Mapper
public interface PackOrderItemMapper extends BaseMapper<PackOrderItem> {

    @Select("SELECT parcel_id FROM pack_order_item WHERE order_id = #{orderId}")
    List<Long> findParcelIdsByOrderId(Long orderId);

    @Select("SELECT order_id FROM pack_order_item WHERE parcel_id = #{parcelId} ORDER BY id DESC LIMIT 1")
    Long findLatestOrderIdByParcelId(Long parcelId);

    @Select("SELECT COUNT(*) FROM pack_order_item WHERE order_id = #{orderId}")
    Integer countByOrderId(Long orderId);
}
