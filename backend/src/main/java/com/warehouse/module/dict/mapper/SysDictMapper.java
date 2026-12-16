package com.warehouse.module.dict.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.warehouse.module.dict.entity.SysDict;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Update;

@Mapper
public interface SysDictMapper extends BaseMapper<SysDict> {
    @Update("""
            UPDATE sys_dict
            SET dict_name = #{dictName}, dict_name_en = #{dictNameEn}, sort_order = #{sortOrder},
                remark = #{remark}, deleted = 0
            WHERE dict_type = 'COUNTRY' AND dict_code = #{dictCode} AND deleted = 1 AND is_system = 0
            """)
    int restoreCountry(SysDict country);

    default boolean hasCountry(String code) {
        return exists(new LambdaQueryWrapper<SysDict>()
                .eq(SysDict::getDictType, "COUNTRY")
                .eq(SysDict::getDictCode, code));
    }
}
