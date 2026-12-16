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

    @Select("""
            SELECT DISTINCT po.id FROM pack_order_item pi
            JOIN pack_order po ON pi.order_id = po.id
            WHERE pi.parcel_id = #{parcelId} AND po.deleted = 0 AND po.status IN (60, 70, 80)
            """)
    List<Long> findShippingOrderIds(Long parcelId);

    @Select("""
            SELECT EXISTS(SELECT 1 FROM pack_order_item item JOIN pack_order orders ON orders.id=item.order_id
                          WHERE item.parcel_id=#{parcelId} AND orders.deleted=0 AND orders.status IN (10,20,30,40,50,60))
            """)
    boolean hasActiveOrder(Long parcelId);

    @Select("SELECT COUNT(*) FROM pack_order_item WHERE order_id = #{orderId}")
    Integer countByOrderId(Long orderId);
}
