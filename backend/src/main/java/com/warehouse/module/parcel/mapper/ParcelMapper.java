package com.warehouse.module.parcel.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.warehouse.module.parcel.entity.Parcel;
import com.warehouse.module.parcel.vo.ParcelVO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import java.time.LocalDateTime;
import java.util.List;

@Mapper
public interface ParcelMapper extends BaseMapper<Parcel> {

    @Select("SELECT * FROM parcel WHERE tracking_no = #{trackingNo} AND deleted = 0 LIMIT 1")
    Parcel findByTrackingNo(@Param("trackingNo") String trackingNo);

    @Update("UPDATE parcel SET status = #{status}, shelf_no = #{shelfNo}, in_time = #{inTime}, " +
            "in_operator = #{operatorId}, updated_at = NOW() WHERE id = #{id}")
    int updateInStock(@Param("id") Long id, @Param("status") int status,
                      @Param("shelfNo") String shelfNo, @Param("inTime") LocalDateTime inTime,
                      @Param("operatorId") Long operatorId);

    @Select("SELECT p.*, u.username, u.real_name FROM parcel p LEFT JOIN sys_user u ON p.user_id = u.id " +
            "WHERE p.agent_id = #{agentId} AND p.deleted = 0 ORDER BY p.created_at DESC")
    IPage<ParcelVO> pageByAgent(Page<ParcelVO> page, @Param("agentId") Long agentId);

    @Select("SELECT id FROM parcel WHERE id IN (${ids}) AND status = 20 AND deleted = 0 AND is_abnormal = 0")
    List<Long> findValidParcelIds(@Param("ids") String ids);
}
