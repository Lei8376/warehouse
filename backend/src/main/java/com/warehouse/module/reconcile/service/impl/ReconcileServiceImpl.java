package com.warehouse.module.reconcile.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.warehouse.common.BusinessException;
import com.warehouse.module.finance.entity.FinanceLedger;
import com.warehouse.module.finance.mapper.FinanceLedgerMapper;
import com.warehouse.module.order.entity.PackOrder;
import com.warehouse.module.order.mapper.PackOrderMapper;
import com.warehouse.module.reconcile.dto.CreateBillDTO;
import com.warehouse.module.reconcile.entity.ProviderBill;
import com.warehouse.module.reconcile.entity.ProviderBillItem;
import com.warehouse.module.reconcile.mapper.ProviderBillItemMapper;
import com.warehouse.module.reconcile.mapper.ProviderBillMapper;
import com.warehouse.module.reconcile.service.ReconcileService;
import com.warehouse.module.reconcile.vo.BillReconcileResultVO;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class ReconcileServiceImpl implements ReconcileService {

    private final ProviderBillMapper billMapper;
    private final ProviderBillItemMapper itemMapper;
    private final FinanceLedgerMapper ledgerMapper;
    private final PackOrderMapper orderMapper;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public ProviderBill createBill(CreateBillDTO dto, Long operatorId) {
        ProviderBill bill = new ProviderBill();
        bill.setProviderType(dto.getProviderType());
        bill.setBillPeriod(dto.getBillPeriod());
        bill.setBillNo(dto.getBillNo());
        bill.setCurrencyCode(dto.getCurrencyCode() != null ? dto.getCurrencyCode() : "CNY");
        bill.setFileUrl(dto.getFileUrl());
        bill.setRemark(dto.getRemark());
        bill.setStatus(ProviderBill.Status.PENDING);
        bill.setDiffAmount(BigDecimal.ZERO);

        // 计算账单总金额
        BigDecimal total = dto.getItems().stream()
                .map(i -> i.getTotalAmount() != null ? i.getTotalAmount() : BigDecimal.ZERO)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        bill.setTotalAmount(total);
        billMapper.insert(bill);

        // 插入明细
        for (CreateBillDTO.BillItemDTO itemDTO : dto.getItems()) {
            ProviderBillItem item = new ProviderBillItem();
            item.setBillId(bill.getId());
            item.setOurOrderNo(itemDTO.getOurOrderNo());
            item.setProviderWaybill(itemDTO.getProviderWaybill());
            item.setChannelWaybill(itemDTO.getChannelWaybill());
            item.setChargeWeight(itemDTO.getChargeWeight());
            item.setFreightAmount(safeValue(itemDTO.getFreightAmount()));
            item.setFuelSurcharge(safeValue(itemDTO.getFuelSurcharge()));
            item.setRemoteSurcharge(safeValue(itemDTO.getRemoteSurcharge()));
            item.setOtherFee(safeValue(itemDTO.getOtherFee()));
            item.setTotalAmount(safeValue(itemDTO.getTotalAmount()));
            item.setStatus(0);
            itemMapper.insert(item);
        }

        log.info("创建服务商账单 {} 周期={} 总金额={}", bill.getId(), bill.getBillPeriod(), total);
        return bill;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public BillReconcileResultVO reconcile(Long billId, Long operatorId) {
        ProviderBill bill = billMapper.selectById(billId);
        if (bill == null) throw new BusinessException("账单不存在");
        if (bill.getStatus() == ProviderBill.Status.RECONCILED) {
            throw new BusinessException("账单已核对完毕，请勿重复操作");
        }

        billMapper.update(null, new LambdaUpdateWrapper<ProviderBill>()
                .eq(ProviderBill::getId, billId)
                .set(ProviderBill::getStatus, ProviderBill.Status.RECONCILING)
        );

        List<ProviderBillItem> items = itemMapper.findByBillId(billId);

        // 批量加载我方财务记录（用订单号匹配）
        List<String> orderNos = items.stream()
                .map(ProviderBillItem::getOurOrderNo)
                .filter(s -> s != null && !s.isBlank())
                .distinct()
                .toList();

        Map<String, FinanceLedger> ledgerMap = orderNos.isEmpty()
                ? Map.of()
                : buildLedgerMap(orderNos);

        List<BillReconcileResultVO.DiffItemVO> diffItems = new ArrayList<>();
        BigDecimal totalDiff = BigDecimal.ZERO;
        boolean hasDiff = false;

        for (ProviderBillItem item : items) {
            BigDecimal billAmt = safeValue(item.getTotalAmount());
            BigDecimal sysAmt = BigDecimal.ZERO;

            FinanceLedger ledger = ledgerMap.get(item.getOurOrderNo());
            if (ledger != null) {
                // 我方系统预估金额 = 底价运费（发给服务商的成本）
                sysAmt = safeValue(ledger.getBaseFreight());
            }

            BigDecimal diff = billAmt.subtract(sysAmt);
            item.setSystemAmount(sysAmt);
            item.setDiffAmount(diff);

            int itemStatus;
            if (diff.compareTo(BigDecimal.ZERO) == 0) {
                itemStatus = 1; // 已核对
            } else {
                itemStatus = 2; // 有差异
                hasDiff = true;
                BillReconcileResultVO.DiffItemVO diffVO = new BillReconcileResultVO.DiffItemVO();
                diffVO.setOurOrderNo(item.getOurOrderNo());
                diffVO.setProviderWaybill(item.getProviderWaybill());
                diffVO.setBillAmount(billAmt);
                diffVO.setSystemAmount(sysAmt);
                diffVO.setDiffAmount(diff);
                diffVO.setDiffReason(diff.compareTo(BigDecimal.ZERO) > 0
                        ? "服务商多收 " + diff.toPlainString() + " 元"
                        : "服务商少收 " + diff.abs().toPlainString() + " 元");
                item.setDiffReason(diffVO.getDiffReason());
                diffItems.add(diffVO);
            }
            item.setStatus(itemStatus);
            itemMapper.updateById(item);
            totalDiff = totalDiff.add(diff);
        }

        BigDecimal sysTotal = items.stream()
                .map(i -> safeValue(i.getSystemAmount()))
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        int newStatus = hasDiff ? ProviderBill.Status.HAS_DIFF : ProviderBill.Status.RECONCILED;
        billMapper.update(null, new LambdaUpdateWrapper<ProviderBill>()
                .eq(ProviderBill::getId, billId)
                .set(ProviderBill::getStatus, newStatus)
                .set(ProviderBill::getDiffAmount, totalDiff)
                .set(ProviderBill::getReconcileTime, LocalDateTime.now())
                .set(ProviderBill::getReconcileBy, operatorId)
        );

        log.info("账单 {} 核对完成，状态={}，差异总额={}", billId, newStatus, totalDiff);

        BillReconcileResultVO result = new BillReconcileResultVO();
        result.setBillId(billId);
        result.setProviderType(bill.getProviderType());
        result.setBillPeriod(bill.getBillPeriod());
        result.setBillTotalAmount(bill.getTotalAmount());
        result.setSystemTotalAmount(sysTotal);
        result.setTotalDiffAmount(totalDiff);
        result.setStatus(newStatus);
        result.setDiffItems(diffItems);
        return result;
    }

    @Override
    public IPage<ProviderBill> billList(Integer current, Integer size, String providerType, Integer status) {
        LambdaQueryWrapper<ProviderBill> wrapper = new LambdaQueryWrapper<ProviderBill>()
                .eq(providerType != null && !providerType.isBlank(), ProviderBill::getProviderType, providerType)
                .eq(status != null, ProviderBill::getStatus, status)
                .orderByDesc(ProviderBill::getCreatedAt);
        return billMapper.selectPage(new Page<>(current, size), wrapper);
    }

    @Override
    public List<ProviderBillItem> billItems(Long billId) {
        return itemMapper.findByBillId(billId);
    }

    @Override
    public BillReconcileResultVO billResult(Long billId) {
        ProviderBill bill = billMapper.selectById(billId);
        if (bill == null) throw new BusinessException("账单不存在");

        List<ProviderBillItem> items = itemMapper.findByBillId(billId);
        List<BillReconcileResultVO.DiffItemVO> diffItems = items.stream()
                .filter(i -> i.getStatus() != null && i.getStatus() == 2)
                .map(i -> {
                    BillReconcileResultVO.DiffItemVO v = new BillReconcileResultVO.DiffItemVO();
                    v.setOurOrderNo(i.getOurOrderNo());
                    v.setProviderWaybill(i.getProviderWaybill());
                    v.setBillAmount(i.getTotalAmount());
                    v.setSystemAmount(i.getSystemAmount());
                    v.setDiffAmount(i.getDiffAmount());
                    v.setDiffReason(i.getDiffReason());
                    return v;
                }).collect(Collectors.toList());

        BigDecimal sysTotal = items.stream()
                .map(i -> safeValue(i.getSystemAmount()))
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        BillReconcileResultVO result = new BillReconcileResultVO();
        result.setBillId(billId);
        result.setProviderType(bill.getProviderType());
        result.setBillPeriod(bill.getBillPeriod());
        result.setBillTotalAmount(bill.getTotalAmount());
        result.setSystemTotalAmount(sysTotal);
        result.setTotalDiffAmount(bill.getDiffAmount());
        result.setStatus(bill.getStatus());
        result.setDiffItems(diffItems);
        return result;
    }

    private Map<String, FinanceLedger> buildLedgerMap(List<String> orderNos) {
        List<PackOrder> orders = orderMapper.selectList(
                new LambdaQueryWrapper<PackOrder>().in(PackOrder::getOrderNo, orderNos)
        );
        Map<Long, String> orderIdToNo = orders.stream()
                .collect(Collectors.toMap(PackOrder::getId, PackOrder::getOrderNo));

        if (orderIdToNo.isEmpty()) return Map.of();

        List<FinanceLedger> ledgers = ledgerMapper.selectList(
                new LambdaQueryWrapper<FinanceLedger>().in(FinanceLedger::getOrderId, orderIdToNo.keySet())
        );
        return ledgers.stream().collect(Collectors.toMap(
                l -> orderIdToNo.getOrDefault(l.getOrderId(), ""),
                l -> l,
                (a, b) -> a
        ));
    }

    private BigDecimal safeValue(BigDecimal v) {
        return v != null ? v : BigDecimal.ZERO;
    }
}
