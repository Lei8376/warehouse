package com.warehouse.module.abnormal.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.warehouse.module.abnormal.dto.CreateAbnormalDTO;
import com.warehouse.module.abnormal.dto.ResolveAbnormalDTO;
import com.warehouse.module.abnormal.vo.AbnormalTicketVO;

public interface AbnormalService {

    AbnormalTicketVO create(CreateAbnormalDTO dto, Long operatorId);

    void resolve(ResolveAbnormalDTO dto, Long operatorId);

    IPage<AbnormalTicketVO> pageList(Integer current, Integer size, Integer status, String keyword);

    IPage<AbnormalTicketVO> myList(Long userId, Integer current, Integer size);

    AbnormalTicketVO detail(Long ticketId);
}
