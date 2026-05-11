package com.warehouse.module.address.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.warehouse.module.address.entity.ReceiverAddress;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import java.util.List;

@Mapper
public interface ReceiverAddressMapper extends BaseMapper<ReceiverAddress> {

    @Select("SELECT * FROM receiver_address WHERE user_id = #{userId} AND deleted = 0 ORDER BY is_default DESC, created_at DESC")
    List<ReceiverAddress> findByUserId(Long userId);

    @Select("SELECT * FROM receiver_address WHERE user_id = #{userId} AND is_default = 1 AND deleted = 0 LIMIT 1")
    ReceiverAddress findDefaultByUserId(Long userId);

    @Update("UPDATE receiver_address SET is_default = 0 WHERE user_id = #{userId} AND deleted = 0")
    void clearDefault(Long userId);
}
