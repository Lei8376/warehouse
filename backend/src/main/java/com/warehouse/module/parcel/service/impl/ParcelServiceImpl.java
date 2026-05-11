package com.warehouse.module.parcel.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.warehouse.common.BusinessException;
import com.warehouse.common.ErrorCode;
import com.warehouse.module.agent.entity.UserAgentBind;
import com.warehouse.module.agent.mapper.UserAgentBindMapper;
import com.warehouse.module.parcel.dto.ParcelForecastDTO;
import com.warehouse.module.parcel.dto.ParcelItemDTO;
import com.warehouse.module.parcel.entity.Parcel;
import com.warehouse.module.parcel.entity.ParcelItem;
import com.warehouse.module.parcel.mapper.ParcelItemMapper;
import com.warehouse.module.parcel.mapper.ParcelMapper;
import com.warehouse.module.parcel.service.ParcelService;
import com.warehouse.module.parcel.vo.ParcelVO;
import com.warehouse.module.user.entity.SysUser;
import com.warehouse.module.user.mapper.SysUserMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.CollectionUtils;
import org.springframework.util.StringUtils;

import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class ParcelServiceImpl implements ParcelService {

    private final ParcelMapper parcelMapper;
    private final ParcelItemMapper parcelItemMapper;
    private final UserAgentBindMapper userAgentBindMapper;
    private final SysUserMapper sysUserMapper;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void forecast(Long userId, ParcelForecastDTO dto) {
        // 检查快递单号是否重复
        Parcel existing = parcelMapper.findByTrackingNo(dto.getTrackingNo());
        if (existing != null) {
            throw new BusinessException(ErrorCode.PARCEL_TRACKING_EXISTS);
        }

        // 当前阶段不强制绑定货代，未绑定时使用默认 agentId=0
        UserAgentBind bind = userAgentBindMapper.findByUserId(userId);

        // 构建包裹主记录
        Parcel parcel = new Parcel();
        parcel.setUserId(userId);
        parcel.setAgentId(bind != null ? bind.getAgentId() : 0L);
        SysUser user = sysUserMapper.selectById(userId);
        parcel.setCustomerCode(resolveCustomerCode(user));
        parcel.setCustomerLevel("STANDARD");
        parcel.setTrackingNo(dto.getTrackingNo());
        parcel.setCarrier(dto.getCarrier());
        parcel.setGoodsName(dto.getGoodsName());
        parcel.setDeclaredValue(dto.getDeclaredValue());
        parcel.setSystemNo(generateSystemNo());
        parcel.setWarehouseCode("WH-A1");
        parcel.setReceivingOrg("广州仓");
        parcel.setQuantity(dto.getQuantity() != null ? dto.getQuantity() : 1);
        parcel.setRemark(dto.getRemark());

        // 清关申报字段
        parcel.setBatteryFlag(dto.getBatteryFlag() != null ? dto.getBatteryFlag() : 0);
        parcel.setMailFlag(dto.getMailFlag() != null ? dto.getMailFlag() : 0);
        parcel.setPrepaymentOfVat(dto.getPrepaymentOfVat());
        parcel.setValuableFlag(dto.getValuableFlag() != null ? dto.getValuableFlag() : 0);
        parcel.setUndeliveryOption(dto.getUndeliveryOption() != null ? dto.getUndeliveryOption() : 2);
        parcel.setDeclareSource(dto.getDeclareSource() != null ? dto.getDeclareSource() : "2");
        parcel.setDeclareType(dto.getDeclareType() != null ? dto.getDeclareType() : "1");
        parcel.setDeclareCurrCode(dto.getDeclareCurrCode() != null ? dto.getDeclareCurrCode() : "USD");

        // 用户预报后直接进入待入库，签收功能保留给人工登记/特殊复核场景。
        parcel.setStatus(Parcel.Status.PENDING_IN);
        parcel.setIsAbnormal(0);
        parcelMapper.insert(parcel);

        // 保存商品明细（对应邮政接口 cargo 节点）
        if (!CollectionUtils.isEmpty(dto.getItems())) {
            for (int i = 0; i < dto.getItems().size(); i++) {
                ParcelItemDTO itemDTO = dto.getItems().get(i);
                // 预报阶段允许不传商品；即使传了空行，也直接忽略避免触发后续异常
                if (itemDTO == null
                        || (!StringUtils.hasText(itemDTO.getCargoName()) && !StringUtils.hasText(itemDTO.getCargoNameEn()))) {
                    continue;
                }
                ParcelItem item = new ParcelItem();
                item.setParcelId(parcel.getId());
                item.setCargoName(itemDTO.getCargoName());
                item.setCargoNameEn(itemDTO.getCargoNameEn());
                item.setCargoTypeName(itemDTO.getCargoTypeName());
                item.setCargoTypeNameEn(itemDTO.getCargoTypeNameEn());
                item.setCargoOriginName(itemDTO.getCargoOriginName() != null ? itemDTO.getCargoOriginName() : "CN");
                item.setCargoSerial(itemDTO.getCargoSerial());
                item.setCargoQuantity(itemDTO.getCargoQuantity());
                item.setCargoValue(itemDTO.getCargoValue());
                item.setCost(itemDTO.getCost() != null ? itemDTO.getCost() : itemDTO.getCargoValue());
                item.setCargoCurrency(itemDTO.getCargoCurrency() != null ? itemDTO.getCargoCurrency() : "USD");
                item.setCarogoWeight(itemDTO.getCarogoWeight());
                item.setCargoDescription(itemDTO.getCargoDescription());
                item.setUnit(itemDTO.getUnit() != null ? itemDTO.getUnit() : "个");
                // 货满舱必填字段
                item.setIsBattery(Boolean.TRUE.equals(itemDTO.getIsBattery()));
                item.setIsMagnet(Boolean.TRUE.equals(itemDTO.getIsMagnet()));
                item.setIsLiquid(Boolean.TRUE.equals(itemDTO.getIsLiquid()));
                item.setIsPowder(Boolean.TRUE.equals(itemDTO.getIsPowder()));
                item.setBatteryDescription(itemDTO.getBatteryDescription());
                item.setImageUrl(itemDTO.getImageUrl());
                item.setMaterial(itemDTO.getMaterial());
                item.setBrand(itemDTO.getBrand());
                item.setSpec(itemDTO.getSpec());
                item.setAsinCode(itemDTO.getAsinCode());
                item.setOriginCountryCode(itemDTO.getOriginCountryCode() != null ? itemDTO.getOriginCountryCode() : "CN");
                // 申报总价：优先取传入值，否则自动计算
                if (itemDTO.getTotalPrice() != null) {
                    item.setTotalPrice(itemDTO.getTotalPrice());
                } else if (itemDTO.getCargoValue() != null && itemDTO.getCargoQuantity() != null) {
                    item.setTotalPrice(itemDTO.getCargoValue().multiply(
                            java.math.BigDecimal.valueOf(itemDTO.getCargoQuantity())));
                }
                parcelItemMapper.insert(item);
            }
        }

        log.info("用户 {} 预报包裹成功，单号：{}，商品明细：{}条", userId, dto.getTrackingNo(),
                dto.getItems() != null ? dto.getItems().size() : 0);
    }

    @Override
    public IPage<ParcelVO> myParcelList(Long userId, Integer current, Integer size, Integer status) {
        Page<Parcel> page = new Page<>(current, size);
        LambdaQueryWrapper<Parcel> wrapper = new LambdaQueryWrapper<Parcel>()
                .eq(Parcel::getUserId, userId)
                .eq(status != null, Parcel::getStatus, status)
                .eq(Parcel::getDeleted, 0)
                .orderByDesc(Parcel::getCreatedAt);

        Page<Parcel> parcelPage = parcelMapper.selectPage(page, wrapper);

        Page<ParcelVO> voPage = new Page<>(parcelPage.getCurrent(), parcelPage.getSize(), parcelPage.getTotal());
        voPage.setRecords(parcelPage.getRecords().stream().map(this::toVO).toList());
        return voPage;
    }

    @Override
    public ParcelVO getParcelDetail(Long parcelId, Long userId) {
        Parcel parcel = parcelMapper.selectById(parcelId);
        if (parcel == null || parcel.getDeleted() == 1) {
            throw new BusinessException(ErrorCode.PARCEL_NOT_FOUND);
        }
        if (!parcel.getUserId().equals(userId)) {
            throw new BusinessException(ErrorCode.FORBIDDEN);
        }
        ParcelVO vo = toVO(parcel);
        // 携带商品明细
        vo.setItems(parcelItemMapper.findByParcelId(parcelId));
        return vo;
    }

    private ParcelVO toVO(Parcel parcel) {
        ParcelVO vo = new ParcelVO();
        vo.setId(parcel.getId());
        vo.setUserId(parcel.getUserId());
        vo.setAgentId(parcel.getAgentId());
        vo.setCustomerCode(parcel.getCustomerCode());
        vo.setCustomerLevel(parcel.getCustomerLevel());
        vo.setTrackingNo(parcel.getTrackingNo());
        vo.setSystemNo(parcel.getSystemNo());
        vo.setCarrier(parcel.getCarrier());
        vo.setGoodsName(parcel.getGoodsName());
        vo.setDeclaredValue(parcel.getDeclaredValue());
        vo.setForecastWeight(parcel.getForecastWeight());
        vo.setReceiveWeight(parcel.getReceiveWeight());
        vo.setShipWeight(parcel.getShipWeight());
        vo.setChargeableWeight(parcel.getChargeableWeight());
        vo.setReceivableAmount(parcel.getReceivableAmount());
        vo.setPayableAmount(parcel.getPayableAmount());
        vo.setProfitAmount(parcel.getProfitAmount());
        vo.setQuantity(parcel.getQuantity());
        vo.setShelfNo(parcel.getShelfNo());
        vo.setWarehouseCode(parcel.getWarehouseCode());
        vo.setStatus(parcel.getStatus());
        vo.setTransportMode(parcel.getTransportMode());
        vo.setServiceChannel(parcel.getServiceChannel());
        vo.setReceivingOrg(parcel.getReceivingOrg());
        vo.setInTime(parcel.getInTime());
        vo.setSignTime(parcel.getSignTime());
        vo.setIsAbnormal(parcel.getIsAbnormal());
        vo.setAbnormalType(parcel.getAbnormalType());
        vo.setAbnormalRemark(parcel.getAbnormalRemark());
        vo.setPhotoUrls(parcel.getPhotoUrls());
        vo.setRemark(parcel.getRemark());
        vo.setInternalRemark(parcel.getInternalRemark());
        vo.setProviderWaybillNo(parcel.getProviderWaybillNo());
        vo.setChannelWaybillNo(parcel.getChannelWaybillNo());
        vo.setMasterWaybillNo(parcel.getMasterWaybillNo());
        vo.setFbaNo(parcel.getFbaNo());
        vo.setVatNo(parcel.getVatNo());
        vo.setContainerNo(parcel.getContainerNo());
        vo.setExtraService(parcel.getExtraService());
        vo.setLabelPrinted(parcel.getLabelPrinted());
        vo.setReturnType(parcel.getReturnType());
        vo.setReceiverName(parcel.getReceiverName());
        vo.setReceiverNation(parcel.getReceiverNation());
        vo.setReceiverCity(parcel.getReceiverCity());
        vo.setCreatedAt(parcel.getCreatedAt());
        return vo;
    }

    private String generateSystemNo() {
        return "SYS" + java.time.format.DateTimeFormatter.ofPattern("yyyyMMddHHmmssSSS")
                .format(java.time.LocalDateTime.now());
    }

    private String resolveCustomerCode(SysUser user) {
        if (user == null) {
            return null;
        }
        if (user.getCustomerCode() == null || user.getCustomerCode().isBlank()) {
            user.setCustomerCode("CUST" + String.format("%06d", user.getId()));
            sysUserMapper.updateById(user);
        }
        return user.getCustomerCode();
    }
}
