package com.warehouse.module.order.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.warehouse.module.order.entity.PackOrder;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Select;

@Mapper
public interface PackOrderMapper extends BaseMapper<PackOrder> {

    @Select("SELECT * FROM pack_order WHERE order_no = #{orderNo} AND deleted = 0 LIMIT 1")
    PackOrder findByOrderNo(String orderNo);
}
