package com.warehouse.module.tracking.service;

import com.warehouse.module.tracking.vo.TrackingVO;

import java.util.List;

public interface TrackingService {

    /**
     * 查询单个订单的轨迹（先从 DB 返回缓存，同时异步触发货满舱同步）
     */
    TrackingVO queryByOrderId(Long orderId);

    TrackingVO queryForUser(Long orderId, Long userId);

    TrackingVO syncForUser(Long orderId, Long userId);

    /**
     * 强制同步单个订单的轨迹（调用货满舱 QueryOrderTracking 接口）
     */
    TrackingVO syncByOrderId(Long orderId);

    /**
     * 批量同步所有已发货订单的轨迹（定时任务调用）
     */
    void batchSync();

    /**
     * 通过用户ID查询该用户所有已发货订单的最新轨迹摘要
     */
    List<TrackingVO> myTrackingSummary(Long userId);
}
