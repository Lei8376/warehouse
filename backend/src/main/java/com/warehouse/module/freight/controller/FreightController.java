package com.warehouse.module.freight.controller;

import com.warehouse.common.Result;
import com.warehouse.integration.huomc.HuoMcApiService;
import com.warehouse.integration.huomc.HuoMcOrderRequest;
import com.warehouse.integration.huomc.HuoMcOrderResponse;
import com.warehouse.module.freight.dto.FreightTrialDTO;
import com.warehouse.module.freight.vo.FreightQuoteVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

import java.math.BigDecimal;
import java.util.Collections;
import java.util.List;
import java.util.stream.Collectors;

@Tag(name = "运费试算", description = "集运下单前预估各渠道运费，调用货满舱 TrialChargeWeight 接口")
@Slf4j
@RestController
@RequiredArgsConstructor
public class FreightController {

    private final HuoMcApiService huoMcApiService;

    @Operation(
        summary = "运费试算（用户/货代/管理员均可调用）",
        description = "根据目的国、重量、尺寸查询各可用渠道的报价，返回运费、附加费和计费公式。" +
                      "productCode 为空时返回所有渠道报价。"
    )
    @PostMapping("/common/freight/trial")
    public Result<List<FreightQuoteVO>> trial(@Valid @RequestBody FreightTrialDTO dto) {
        try {
            HuoMcOrderRequest request = buildTrialRequest(dto);
            List<HuoMcOrderResponse.TrialFeeData> feeDataList = huoMcApiService.trialFee(request);
            if (feeDataList == null || feeDataList.isEmpty()) {
                return Result.success(Collections.emptyList());
            }
            List<FreightQuoteVO> quotes = feeDataList.stream()
                    .filter(f -> dto.getProductCode() == null
                            || dto.getProductCode().isBlank()
                            || dto.getProductCode().equals(f.getProductCode()))
                    .map(this::toVO)
                    .collect(Collectors.toList());
            return Result.success(quotes);
        } catch (Exception e) {
            log.error("运费试算失败: {}", e.getMessage(), e);
            return Result.fail(500, "运费试算失败：" + e.getMessage());
        }
    }

    private HuoMcOrderRequest buildTrialRequest(FreightTrialDTO dto) {
        HuoMcOrderRequest.ConsigneeInfo consignee = HuoMcOrderRequest.ConsigneeInfo.builder()
                .consigneeCountryCode(dto.getCountryCode().trim().toUpperCase(java.util.Locale.ROOT))
                .consigneeProvince(dto.getProvince())
                .consigneeCity(dto.getCity())
                .consigneePostCode(dto.getPostCode())
                .consigneeName("TRIAL")
                .consigneeTelephone("00000000000")
                .build();

        HuoMcOrderRequest.BoxInvoice box = HuoMcOrderRequest.BoxInvoice.builder()
                .boxNo("TRIAL-001")
                .grossWeight(dto.getWeightKg())
                .length(dto.getLengthCm())
                .width(dto.getWidthCm())
                .height(dto.getHeightCm())
                .quantity(BigDecimal.ONE)
                .isBattery(Boolean.TRUE.equals(dto.getHasBattery()))
                .isMagnet(Boolean.TRUE.equals(dto.getHasMagnet()))
                .isLiquid(Boolean.TRUE.equals(dto.getHasLiquid()))
                .isPowder(Boolean.TRUE.equals(dto.getHasPowder()))
                .cnName("试算商品")
                .enName("Trial Goods")
                .unitPrice(BigDecimal.ONE)
                .toTalPrice(BigDecimal.ONE)
                .build();

        return HuoMcOrderRequest.builder()
                .productCode(dto.getProductCode())
                .cargoTypeCode("WPX")
                .invoiceCurrencyCode("USD")
                .consigneeInfo(consignee)
                .boxInvoiceList(List.of(box))
                .build();
    }

    private FreightQuoteVO toVO(HuoMcOrderResponse.TrialFeeData data) {
        FreightQuoteVO vo = new FreightQuoteVO();
        vo.setProductCode(data.getProductCode());
        vo.setProductName(data.getProductName());
        vo.setAging(data.getProductAging());
        vo.setRemark(data.getProductRemark());
        vo.setFreightAmount(data.getFreightAmount());
        vo.setFreightCurrencyCode(data.getFreightCurrencyCode());
        vo.setTotalAmount(data.getTotalAmount());
        vo.setChargeValue(data.getChargeValue());
        vo.setChargeUnit(data.getChargeUnit());
        vo.setUnitPrice(data.getUnitPrice());
        vo.setVolumeCoefficient(data.getVolumeCoefficient());
        vo.setFormula(data.getFormula());

        if (data.getOtherFee() != null) {
            List<FreightQuoteVO.OtherFeeVO> otherFees = data.getOtherFee().stream().map(f -> {
                FreightQuoteVO.OtherFeeVO fee = new FreightQuoteVO.OtherFeeVO();
                fee.setFeeKindName(f.getFeeKindName());
                fee.setAmount(f.getAmount());
                fee.setCurrencyCode(f.getCurrencyCode());
                return fee;
            }).collect(Collectors.toList());
            vo.setOtherFees(otherFees);
        }
        return vo;
    }
}
