package com.warehouse.module.adminops.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.warehouse.module.adminops.entity.WarehouseConfig;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Select;

import java.util.List;

@Mapper
public interface WarehouseConfigMapper extends BaseMapper<WarehouseConfig> {

    @Select("SELECT * FROM warehouse_config WHERE status = 1 ORDER BY warehouse_code ASC, zone_code ASC, layer_no ASC, slot_no ASC")
    List<WarehouseConfig> findEnabledList();
}
