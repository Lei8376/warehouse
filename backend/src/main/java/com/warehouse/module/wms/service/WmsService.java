package com.warehouse.module.wms.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.warehouse.module.parcel.vo.ParcelVO;
import com.warehouse.module.wms.dto.AssignShipmentRequest;
import com.warehouse.module.wms.dto.ScanInStockRequest;
import com.warehouse.module.wms.dto.WeighPackRequest;
import com.warehouse.module.wms.vo.ScanResultVO;
import com.warehouse.module.wms.vo.WeighResultVO;

public interface WmsService {

    /**
     * 扫码入库（支持高并发扩展，TODO: 后期引入消息队列削峰）
     */
    ScanResultVO scanInStock(ScanInStockRequest request, Long operatorId);

    /**
     * 称重录入并触发计费快照（快照一经写入不可修改）
     */
    WeighResultVO weighAndSnapshot(WeighPackRequest request, Long operatorId);

    /**
     * 分配国际干线单号，等待扫码出库
     */
    void assignShipment(AssignShipmentRequest request, Long operatorId);

    ShipScanResult scanShipment(String trackingNo, Long operatorId);

    record ShipScanResult(String orderNo, String internationalNo, boolean alreadyShipped, String boxNo, boolean orderShipped) {}

    /**
     * 分页查询包裹列表（管理员视角）
     */
    IPage<ParcelVO> pageParcelList(Integer current, Integer size, Integer status, String keyword);

    /**
     * 导出面单（返回面单URL，实际生成逻辑可对接OSS）
     */
    String exportLabel(Long orderId);
}
