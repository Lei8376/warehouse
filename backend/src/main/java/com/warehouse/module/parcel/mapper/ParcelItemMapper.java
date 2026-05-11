package com.warehouse.module.parcel.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.warehouse.module.parcel.entity.ParcelItem;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Select;

import java.util.List;

@Mapper
public interface ParcelItemMapper extends BaseMapper<ParcelItem> {

    @Select("SELECT * FROM parcel_item WHERE parcel_id = #{parcelId}")
    List<ParcelItem> findByParcelId(Long parcelId);
}
