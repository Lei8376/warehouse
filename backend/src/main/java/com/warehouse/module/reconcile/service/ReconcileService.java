package com.warehouse.module.reconcile.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.warehouse.module.reconcile.dto.CreateBillDTO;
import com.warehouse.module.reconcile.entity.ProviderBill;
import com.warehouse.module.reconcile.entity.ProviderBillItem;
import com.warehouse.module.reconcile.vo.BillReconcileResultVO;

import java.util.List;

public interface ReconcileService {

    ProviderBill createBill(CreateBillDTO dto, Long operatorId);

    BillReconcileResultVO reconcile(Long billId, Long operatorId);

    IPage<ProviderBill> billList(Integer current, Integer size, String providerType, Integer status);

    List<ProviderBillItem> billItems(Long billId);

    BillReconcileResultVO billResult(Long billId);
}
