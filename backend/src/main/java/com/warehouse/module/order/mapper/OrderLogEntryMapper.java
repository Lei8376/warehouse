package com.warehouse.module.order.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.warehouse.module.order.entity.OrderLogEntry;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface OrderLogEntryMapper extends BaseMapper<OrderLogEntry> {
}
