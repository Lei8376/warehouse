package com.warehouse.module.reconcile.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.warehouse.module.reconcile.entity.ProviderBillItem;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

@Mapper
public interface ProviderBillItemMapper extends BaseMapper<ProviderBillItem> {

    @Select("SELECT * FROM provider_bill_item WHERE bill_id = #{billId}")
    List<ProviderBillItem> findByBillId(@Param("billId") Long billId);
}
