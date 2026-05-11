package com.warehouse.module.address.service.impl;

import com.warehouse.common.BusinessException;
import com.warehouse.module.address.dto.AddressDTO;
import com.warehouse.module.address.entity.ReceiverAddress;
import com.warehouse.module.address.mapper.ReceiverAddressMapper;
import com.warehouse.module.address.service.AddressService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class AddressServiceImpl implements AddressService {

    private final ReceiverAddressMapper addressMapper;

    private static final int MAX_ADDRESS_COUNT = 20;

    @Override
    public List<ReceiverAddress> listByUser(Long userId) {
        if (userId == null) {
            throw new BusinessException("未登录");
        }
        return addressMapper.findByUserId(userId);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public ReceiverAddress add(Long userId, AddressDTO dto) {
        if (userId == null) {
            throw new BusinessException("未登录");
        }
        long count = addressMapper.findByUserId(userId).size();
        if (count >= MAX_ADDRESS_COUNT) {
            throw new BusinessException("地址簿最多保存 " + MAX_ADDRESS_COUNT + " 条记录");
        }
        if (resolveDefaultFlag(dto.getIsDefault()) == 1) {
            addressMapper.clearDefault(userId);
        }
        ReceiverAddress addr = toEntity(userId, dto);
        addressMapper.insert(addr);
        return addr;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public ReceiverAddress update(Long userId, Long addressId, AddressDTO dto) {
        if (userId == null) {
            throw new BusinessException("未登录");
        }
        ReceiverAddress addr = getAndCheckOwner(userId, addressId);
        if (resolveDefaultFlag(dto.getIsDefault()) == 1) {
            addressMapper.clearDefault(userId);
        }
        fillEntity(addr, dto);
        addressMapper.updateById(addr);
        return addr;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void delete(Long userId, Long addressId) {
        if (userId == null) {
            throw new BusinessException("未登录");
        }
        ReceiverAddress addr = getAndCheckOwner(userId, addressId);
        addr.setDeleted(1);
        addressMapper.updateById(addr);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void setDefault(Long userId, Long addressId) {
        if (userId == null) {
            throw new BusinessException("未登录");
        }
        ReceiverAddress addr = getAndCheckOwner(userId, addressId);
        addressMapper.clearDefault(userId);
        addr.setIsDefault(1);
        addressMapper.updateById(addr);
    }

    private ReceiverAddress getAndCheckOwner(Long userId, Long addressId) {
        if (userId == null) {
            throw new BusinessException("未登录");
        }
        if (addressId == null) {
            throw new BusinessException("地址不存在");
        }
        ReceiverAddress addr = addressMapper.selectById(addressId);
        if (addr == null || Integer.valueOf(1).equals(addr.getDeleted())) {
            throw new BusinessException("地址不存在");
        }
        if (addr.getUserId() == null || !addr.getUserId().equals(userId)) {
            throw new BusinessException("无权操作他人地址");
        }
        return addr;
    }

    private ReceiverAddress toEntity(Long userId, AddressDTO dto) {
        ReceiverAddress addr = new ReceiverAddress();
        addr.setUserId(userId);
        fillEntity(addr, dto);
        return addr;
    }

    private void fillEntity(ReceiverAddress addr, AddressDTO dto) {
        addr.setAlias(dto.getAlias());
        addr.setName(dto.getName());
        addr.setCompany(dto.getCompany());
        addr.setLinker(dto.getLinker() != null ? dto.getLinker() : dto.getName());
        addr.setMobile(dto.getMobile());
        addr.setPhone(dto.getPhone());
        addr.setEmail(dto.getEmail());
        addr.setNation(dto.getNation());
        addr.setProvince(dto.getProvince());
        addr.setCity(dto.getCity());
        addr.setCounty(dto.getCounty());
        addr.setAddress(dto.getAddress());
        addr.setPostCode(dto.getPostCode());
        addr.setTaxId(dto.getTaxId());
        addr.setIsDefault(resolveDefaultFlag(dto.getIsDefault()));
    }

    private Integer resolveDefaultFlag(Object raw) {
        if (raw == null) {
            return 0;
        }
        if (raw instanceof Number n) {
            return n.intValue() == 1 ? 1 : 0;
        }
        if (raw instanceof Boolean b) {
            return b ? 1 : 0;
        }
        String value = String.valueOf(raw).trim();
        if ("1".equals(value) || "true".equalsIgnoreCase(value)) {
            return 1;
        }
        return 0;
    }
}
