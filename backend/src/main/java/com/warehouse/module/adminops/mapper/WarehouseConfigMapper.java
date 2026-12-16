package com.warehouse.module.adminops.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.warehouse.module.adminops.entity.WarehouseConfig;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Select;

import java.util.List;

@Mapper
public interface WarehouseConfigMapper extends BaseMapper<WarehouseConfig> {

    @Select("""
            SELECT zone_code COLLATE utf8mb4_unicode_ci FROM warehouse_config WHERE warehouse_code = #{warehouseCode}
                AND zone_code IS NOT NULL AND zone_code != ''
            UNION SELECT d.dict_code FROM sys_dict d JOIN warehouse w ON d.dict_type = CONCAT('WH_ZONE_', w.id)
                WHERE w.code = #{warehouseCode} AND d.deleted = 0
            ORDER BY 1
            """)
    List<String> zones(String warehouseCode);

    @Select("SELECT * FROM warehouse_config WHERE status = 1 ORDER BY warehouse_code ASC, zone_code ASC, layer_no ASC, slot_no ASC")
    List<WarehouseConfig> findEnabledList();
}
