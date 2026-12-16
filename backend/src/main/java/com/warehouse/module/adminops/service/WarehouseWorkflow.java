package com.warehouse.module.adminops.service;

import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.warehouse.common.BusinessException;
import com.warehouse.module.adminops.mapper.WarehouseWorkflowMapper;
import com.warehouse.module.parcel.entity.Parcel;
import com.warehouse.module.parcel.mapper.ParcelMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class WarehouseWorkflow {
    private final WarehouseWorkflowMapper settings;
    private final ParcelMapper parcels;

    public boolean isPackageSignEnabled() {
        return settings.isPackageSignEnabled();
    }

    // Called inside the parcel transaction so closing sign-off cannot leave a new parcel in the old queue.
    public int forecastStatus() {
        return lockPackageSignEnabled() ? Parcel.Status.PENDING_SIGN : Parcel.Status.PENDING_IN;
    }

    public boolean lockPackageSignEnabled() {
        return settings.lockPackageSignEnabled();
    }

    public void requirePackageSign() {
        if (!lockPackageSignEnabled()) throw new BusinessException("包裹签收已关闭，请使用扫码入库");
    }

    @Transactional
    public void updatePackageSign(boolean enabled) {
        settings.setPackageSignEnabled(enabled);
        if (!enabled) {
            parcels.update(null, new LambdaUpdateWrapper<Parcel>()
                    .eq(Parcel::getStatus, Parcel.Status.PENDING_SIGN)
                    .set(Parcel::getStatus, Parcel.Status.PENDING_IN));
        }
    }
}
