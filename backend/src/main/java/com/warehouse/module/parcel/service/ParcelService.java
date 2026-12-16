package com.warehouse.module.parcel.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.warehouse.module.parcel.dto.ParcelForecastDTO;
import com.warehouse.module.parcel.vo.ParcelVO;

public interface ParcelService {

    record AvailableSlot(String code, String warehouseCode, String warehouseName) {}

    java.util.List<AvailableSlot> availableSlots();

    record ForecastResult(boolean claimed, boolean inStock, int status) {}

    ForecastResult forecast(Long userId, ParcelForecastDTO dto);

    IPage<ParcelVO> myParcelList(Long userId, Integer current, Integer size, Integer status);

    ParcelVO getParcelDetail(Long parcelId, Long userId);
}
