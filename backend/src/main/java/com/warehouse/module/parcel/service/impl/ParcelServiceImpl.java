package com.warehouse.module.parcel.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.warehouse.common.BusinessException;
import com.warehouse.common.ErrorCode;
import com.warehouse.module.adminops.entity.WarehouseConfig;
import com.warehouse.module.adminops.mapper.WarehouseConfigMapper;
import com.warehouse.module.adminops.service.WarehouseWorkflow;
import com.warehouse.module.agent.entity.UserAgentBind;
import com.warehouse.module.agent.mapper.UserAgentBindMapper;
import com.warehouse.module.order.entity.PackageLogEntry;
import com.warehouse.module.order.mapper.PackageLogEntryMapper;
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
import org.springframework.dao.DuplicateKeyException;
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
    private final WarehouseConfigMapper warehouseConfigMapper;
    private final PackageLogEntryMapper packageLogEntryMapper;
    private final WarehouseWorkflow warehouseWorkflow;

    @Override
    public List<ParcelService.AvailableSlot> availableSlots() {
        return warehouseConfigMapper.selectList(new LambdaQueryWrapper<WarehouseConfig>()
                        .eq(WarehouseConfig::getStatus, 1)
                        .orderByAsc(WarehouseConfig::getWarehouseCode, WarehouseConfig::getFullSlotCode))
                .stream().filter(slot -> slot.getFullSlotCode().length() <= 32)
                .map(slot -> new ParcelService.AvailableSlot(slot.getFullSlotCode(), slot.getWarehouseCode(), slot.getWarehouseName()))
                .toList();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public ForecastResult forecast(Long userId, ParcelForecastDTO dto) {
        int forecastStatus = warehouseWorkflow.forecastStatus();
        // 检查快递单号是否重复
        String trackingNo = dto.getTrackingNo().strip();
        if (trackingNo.chars().anyMatch(ch -> Character.isWhitespace(ch) || Character.isISOControl(ch))) {
            throw new BusinessException("快递单号不能含空格或换行，请核对面单");
        }
        Parcel existing = parcelMapper.findByTrackingNo(trackingNo);
        if (existing != null && !Long.valueOf(0).equals(existing.getUserId())) {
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
        parcel.setTrackingNo(trackingNo);
        parcel.setCarrier(dto.getCarrier());
        parcel.setGoodsName(dto.getGoodsName());
        parcel.setDeclaredValue(dto.getDeclaredValue());
        parcel.setSystemNo(generateSystemNo());
        parcel.setWarehouseCode("WH-A1");
        parcel.setReceivingOrg("广州仓");
        if (StringUtils.hasText(dto.getPreferredSlotCode())
                && (existing == null || existing.getStatus() != Parcel.Status.IN_STOCK)) {
            String slotCode = dto.getPreferredSlotCode().strip();
            WarehouseConfig slot = warehouseConfigMapper.selectOne(new LambdaQueryWrapper<WarehouseConfig>()
                    .eq(WarehouseConfig::getFullSlotCode, slotCode).eq(WarehouseConfig::getStatus, 1));
            if (slot == null) throw new BusinessException("该库位已不可用，请重新选择");
            parcel.setPreferredSlotCode(slot.getFullSlotCode());
            parcel.setWarehouseCode(slot.getWarehouseCode());
            parcel.setReceivingOrg(slot.getWarehouseName());
        }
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

        parcel.setStatus(forecastStatus);
        parcel.setIsAbnormal(0);
        if (existing == null) {
            try {
                parcelMapper.insert(parcel);
            } catch (DuplicateKeyException e) {
                if (e.getMostSpecificCause().getMessage() == null
                        || !e.getMostSpecificCause().getMessage().contains("uk_tracking_no")) throw e;
                existing = parcelMapper.lockByTrackingNo(trackingNo);
                if (existing == null) throw new BusinessException(ErrorCode.PARCEL_TRACKING_EXISTS);
            }
        }
        boolean claimed = existing != null;
        if (claimed) claimUnassigned(existing, parcel, userId);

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
        return new ForecastResult(claimed, parcel.getStatus() == Parcel.Status.IN_STOCK, parcel.getStatus());
    }

    private void claimUnassigned(Parcel existing, Parcel draft, Long userId) {
        Parcel current = parcelMapper.lockByTrackingNo(existing.getTrackingNo());
        if (current == null || !Long.valueOf(0).equals(current.getUserId())) {
            throw new BusinessException(ErrorCode.PARCEL_TRACKING_EXISTS);
        }
        boolean inStock = current.getStatus() == Parcel.Status.IN_STOCK;
        if (!inStock && current.getStatus() != Parcel.Status.PENDING_SIGN && current.getStatus() != Parcel.Status.PENDING_IN) {
            throw new BusinessException("该包裹当前无法关联，请联系仓库核对");
        }
        boolean skipPendingSign = current.getStatus() == Parcel.Status.PENDING_SIGN
                && draft.getStatus() == Parcel.Status.PENDING_IN;
        parcelMapper.update(null, new LambdaUpdateWrapper<Parcel>()
                .eq(Parcel::getId, current.getId()).eq(Parcel::getUserId, 0L)
                .set(skipPendingSign, Parcel::getStatus, Parcel.Status.PENDING_IN)
                .set(Parcel::getUserId, userId)
                .set(Parcel::getAgentId, draft.getAgentId())
                .set(Parcel::getCustomerCode, draft.getCustomerCode())
                .set(Parcel::getCustomerLevel, draft.getCustomerLevel())
                .set(draft.getCarrier() != null, Parcel::getCarrier, draft.getCarrier())
                .set(draft.getGoodsName() != null, Parcel::getGoodsName, draft.getGoodsName())
                .set(draft.getDeclaredValue() != null, Parcel::getDeclaredValue, draft.getDeclaredValue())
                .set(draft.getRemark() != null, Parcel::getRemark, draft.getRemark())
                .set(!inStock && draft.getPreferredSlotCode() != null, Parcel::getPreferredSlotCode, draft.getPreferredSlotCode())
                .set(Parcel::getQuantity, draft.getQuantity())
                .set(Parcel::getBatteryFlag, draft.getBatteryFlag())
                .set(Parcel::getMailFlag, draft.getMailFlag())
                .set(Parcel::getPrepaymentOfVat, draft.getPrepaymentOfVat())
                .set(Parcel::getValuableFlag, draft.getValuableFlag())
                .set(Parcel::getUndeliveryOption, draft.getUndeliveryOption())
                .set(Parcel::getDeclareSource, draft.getDeclareSource())
                .set(Parcel::getDeclareType, draft.getDeclareType())
                .set(Parcel::getDeclareCurrCode, draft.getDeclareCurrCode()));
        draft.setId(current.getId());
        draft.setStatus(skipPendingSign ? Parcel.Status.PENDING_IN : current.getStatus());
        PackageLogEntry entry = new PackageLogEntry();
        entry.setParcelId(current.getId());
        entry.setTrackingNo(current.getTrackingNo());
        entry.setOperationType("PACKAGE_CLAIM_BY_FORECAST");
        entry.setDescription("用户预报单号，关联已登记的无主件");
        entry.setOperatorId(userId);
        entry.setOperatorRole("USER");
        packageLogEntryMapper.insert(entry);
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
        if (!userId.equals(parcel.getUserId())) {
            throw new BusinessException(ErrorCode.FORBIDDEN);
        }
        ParcelVO vo = toVO(parcel);
        // 携带商品明细
        vo.setItems(parcelItemMapper.findByParcelId(parcelId));
        vo.setInboundImages(parcel.getInboundImages());
        return vo;
    }

    private ParcelVO toVO(Parcel parcel) {
        ParcelVO vo = new ParcelVO();
        vo.setId(parcel.getId());
        vo.setUserId(parcel.getUserId());
        vo.setAgentId(parcel.getAgentId());
        vo.setCustomerCode(parcel.getCustomerCode());
        vo.setCustomerLevel(parcel.getCustomerLevel());
        vo.setTrackingNo(parcel.getWorkTrackingNo());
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
        vo.setPreferredSlotCode(parcel.getPreferredSlotCode());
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
