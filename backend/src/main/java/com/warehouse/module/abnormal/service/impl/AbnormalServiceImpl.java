package com.warehouse.module.abnormal.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.warehouse.common.BusinessException;
import com.warehouse.module.abnormal.dto.CreateAbnormalDTO;
import com.warehouse.module.abnormal.dto.ResolveAbnormalDTO;
import com.warehouse.module.abnormal.entity.AbnormalTicket;
import com.warehouse.module.abnormal.mapper.AbnormalTicketMapper;
import com.warehouse.module.abnormal.service.AbnormalService;
import com.warehouse.module.abnormal.vo.AbnormalTicketVO;
import com.warehouse.module.dict.entity.SysDict;
import com.warehouse.module.dict.mapper.SysDictMapper;
import com.warehouse.module.parcel.entity.Parcel;
import com.warehouse.module.parcel.mapper.ParcelMapper;
import com.warehouse.module.user.entity.SysUser;
import com.warehouse.module.user.mapper.SysUserMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class AbnormalServiceImpl implements AbnormalService {

    private final AbnormalTicketMapper ticketMapper;
    private final ParcelMapper parcelMapper;
    private final SysUserMapper userMapper;
    private final SysDictMapper dictMapper;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public AbnormalTicketVO create(CreateAbnormalDTO dto, Long operatorId) {
        Parcel parcel = parcelMapper.selectOne(new LambdaQueryWrapper<Parcel>()
                .eq(Parcel::getId, dto.getParcelId()).last("FOR UPDATE"));
        if (parcel == null) {
            throw new BusinessException("包裹不存在");
        }

        if (dto.isRequireInStock() && !Integer.valueOf(Parcel.Status.IN_STOCK).equals(parcel.getStatus())) {
            throw new BusinessException("包裹已不在库存中，请刷新列表");
        }

        Long existCount = ticketMapper.selectCount(
                new LambdaQueryWrapper<AbnormalTicket>()
                        .eq(AbnormalTicket::getParcelId, dto.getParcelId())
                        .in(AbnormalTicket::getStatus, AbnormalTicket.Status.PENDING, AbnormalTicket.Status.WAITING_CONFIRM)
        );
        if (existCount > 0) {
            throw new BusinessException("该包裹已有未处理的异常工单，请先处理完毕");
        }

        AbnormalTicket ticket = new AbnormalTicket();
        ticket.setTicketNo(generateTicketNo());
        ticket.setParcelId(dto.getParcelId());
        ticket.setOrderNo(dto.getOrderNo());
        ticket.setAbnormalType(dto.getAbnormalType());
        ticket.setDescription(dto.getDescription().strip());
        ticket.setStatus(AbnormalTicket.Status.WAITING_CONFIRM);
        ticket.setHandlerId(operatorId);
        ticketMapper.insert(ticket);

        // 更新包裹的异常工单关联
        parcelMapper.update(null, new LambdaUpdateWrapper<Parcel>()
                .eq(Parcel::getId, dto.getParcelId())
                .set(Parcel::getIsAbnormal, 1)
                .set(Parcel::getAbnormalType, dto.getAbnormalType())
                .set(Parcel::getAbnormalRemark, ticket.getDescription())
                .set(Parcel::getAbnormalTicketId, ticket.getId())
        );

        log.info("创建异常件工单 {} 包裹ID={} 类型={}", ticket.getTicketNo(), dto.getParcelId(), dto.getAbnormalType());
        return toVO(ticket);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void resolve(ResolveAbnormalDTO dto, Long operatorId) {
        AbnormalTicket ticket = ticketMapper.selectById(dto.getTicketId());
        if (ticket == null) {
            throw new BusinessException("工单不存在");
        }
        if (ticket.getStatus() == AbnormalTicket.Status.RESOLVED
                || ticket.getStatus() == AbnormalTicket.Status.RETURNED
                || ticket.getStatus() == AbnormalTicket.Status.CANCELLED) {
            throw new BusinessException("工单已处理，不可重复操作");
        }

        int newStatus = switch (dto.getCustomerAction()) {
            case AbnormalTicket.CustomerAction.RESEND  -> AbnormalTicket.Status.RESOLVED;
            case AbnormalTicket.CustomerAction.ABANDON -> AbnormalTicket.Status.CANCELLED;
            case AbnormalTicket.CustomerAction.RETURN  -> AbnormalTicket.Status.RETURNED;
            default -> throw new BusinessException("无效的处置方式：" + dto.getCustomerAction());
        };

        ticketMapper.update(null, new LambdaUpdateWrapper<AbnormalTicket>()
                .eq(AbnormalTicket::getId, dto.getTicketId())
                .set(AbnormalTicket::getStatus, newStatus)
                .set(AbnormalTicket::getCustomerAction, dto.getCustomerAction())
                .set(AbnormalTicket::getResolution, dto.getResolution())
                .set(AbnormalTicket::getHandlerId, operatorId)
                .set(AbnormalTicket::getResolvedAt, LocalDateTime.now())
        );

        // RESEND：将包裹状态恢复为待入库，等待重新预报
        if (AbnormalTicket.CustomerAction.RESEND.equals(dto.getCustomerAction())) {
            parcelMapper.update(null, new LambdaUpdateWrapper<Parcel>()
                    .eq(Parcel::getId, ticket.getParcelId())
                    .set(Parcel::getStatus, Parcel.Status.PENDING_IN)
                    .set(Parcel::getIsAbnormal, 0)
            );
        }
        // ABANDON/RETURN：释放货架（将包裹标记为特殊状态，不再占用货架流转）
        else {
            parcelMapper.update(null, new LambdaUpdateWrapper<Parcel>()
                    .eq(Parcel::getId, ticket.getParcelId())
                    .set(Parcel::getIsAbnormal, 1)
                    .set(Parcel::getShelfNo, null)
            );
        }
        log.info("处理异常件工单 {} action={}", ticket.getTicketNo(), dto.getCustomerAction());
    }

    @Override
    public IPage<AbnormalTicketVO> pageList(Integer current, Integer size, Integer status, String keyword) {
        LambdaQueryWrapper<AbnormalTicket> wrapper = new LambdaQueryWrapper<AbnormalTicket>()
                .eq(status != null, AbnormalTicket::getStatus, status)
                .and(keyword != null && !keyword.isBlank(), w -> w
                        .like(AbnormalTicket::getTicketNo, keyword)
                        .or().like(AbnormalTicket::getOrderNo, keyword))
                .orderByDesc(AbnormalTicket::getCreatedAt);
        Page<AbnormalTicket> page = new Page<>(current, size);
        IPage<AbnormalTicket> entityPage = ticketMapper.selectPage(page, wrapper);
        return entityPage.convert(this::toVO);
    }

    @Override
    public IPage<AbnormalTicketVO> myList(Long userId, Integer current, Integer size) {
        List<Parcel> parcels = parcelMapper.selectList(
                new LambdaQueryWrapper<Parcel>().eq(Parcel::getUserId, userId)
        );
        if (parcels.isEmpty()) {
            return new Page<>(current, size);
        }
        List<Long> parcelIds = parcels.stream().map(Parcel::getId).toList();
        LambdaQueryWrapper<AbnormalTicket> wrapper = new LambdaQueryWrapper<AbnormalTicket>()
                .in(AbnormalTicket::getParcelId, parcelIds)
                .orderByDesc(AbnormalTicket::getCreatedAt);
        Page<AbnormalTicket> page = new Page<>(current, size);
        IPage<AbnormalTicket> entityPage = ticketMapper.selectPage(page, wrapper);
        return entityPage.convert(this::toVO);
    }

    @Override
    public AbnormalTicketVO detail(Long ticketId) {
        AbnormalTicket ticket = ticketMapper.selectById(ticketId);
        if (ticket == null) {
            throw new BusinessException("工单不存在");
        }
        return toVO(ticket);
    }

    private AbnormalTicketVO toVO(AbnormalTicket ticket) {
        AbnormalTicketVO vo = new AbnormalTicketVO();
        vo.setId(ticket.getId());
        vo.setTicketNo(ticket.getTicketNo());
        vo.setParcelId(ticket.getParcelId());
        vo.setOrderNo(ticket.getOrderNo());
        vo.setAbnormalType(ticket.getAbnormalType());
        vo.setDescription(ticket.getDescription());
        vo.setStatus(ticket.getStatus());
        vo.setStatusName(resolveStatusName(ticket.getStatus()));
        vo.setCustomerAction(ticket.getCustomerAction());
        vo.setResolution(ticket.getResolution());
        vo.setHandlerId(ticket.getHandlerId());
        vo.setResolvedAt(ticket.getResolvedAt());
        vo.setCreatedAt(ticket.getCreatedAt());

        // 查包裹追踪号和用户名
        Parcel parcel = parcelMapper.selectById(ticket.getParcelId());
        if (parcel != null) {
            vo.setTrackingNo(parcel.getTrackingNo());
            SysUser user = userMapper.selectById(parcel.getUserId());
            if (user != null) vo.setUsername(user.getUsername());
        }

        // 查字典名称
        SysDict dictItem = dictMapper.selectOne(
                new LambdaQueryWrapper<SysDict>()
                        .eq(SysDict::getDictType, "ABNORMAL_TYPE")
                        .eq(SysDict::getDictCode, ticket.getAbnormalType())
                        .eq(SysDict::getDeleted, 0)
        );
        if (dictItem != null) vo.setAbnormalTypeName(dictItem.getDictName());

        // 查处理人
        if (ticket.getHandlerId() != null) {
            SysUser handler = userMapper.selectById(ticket.getHandlerId());
            if (handler != null) vo.setHandlerName(handler.getUsername());
        }
        return vo;
    }

    private String resolveStatusName(Integer status) {
        if (status == null) return "";
        return switch (status) {
            case 0 -> "待处理";
            case 1 -> "客户确认中";
            case 2 -> "已处理";
            case 3 -> "已退件";
            case 4 -> "已销单";
            default -> "未知";
        };
    }

    private String generateTicketNo() {
        String ts = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMddHHmmss"));
        int rand = new Random().nextInt(9000) + 1000;
        return "AB" + ts + rand;
    }
}
