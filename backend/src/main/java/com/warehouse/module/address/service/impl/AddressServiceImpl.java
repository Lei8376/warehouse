package com.warehouse.module.address.service.impl;

import com.warehouse.common.BusinessException;
import com.warehouse.module.address.dto.AddressDTO;
import com.warehouse.module.address.entity.ReceiverAddress;
import com.warehouse.module.address.mapper.ReceiverAddressMapper;
import com.warehouse.module.address.service.AddressService;
import com.warehouse.module.address.service.RecipientPhone;
import com.warehouse.module.dict.mapper.SysDictMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Locale;

@Service
@RequiredArgsConstructor
public class AddressServiceImpl implements AddressService {

    private final ReceiverAddressMapper addressMapper;
    private final SysDictMapper dictMapper;

    private static final int MAX_ADDRESS_COUNT = 20;

    @Override
    public List<ReceiverAddress> listByUser(Long userId) {
        return addressMapper.findByUserId(userId);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public ReceiverAddress add(Long userId, AddressDTO dto) {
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
        ReceiverAddress addr = getAndCheckOwner(userId, addressId);
        addr.setDeleted(1);
        addressMapper.updateById(addr);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void setDefault(Long userId, Long addressId) {
        ReceiverAddress addr = getAndCheckOwner(userId, addressId);
        addressMapper.clearDefault(userId);
        addr.setIsDefault(1);
        addressMapper.updateById(addr);
    }

    private ReceiverAddress getAndCheckOwner(Long userId, Long addressId) {
        ReceiverAddress addr = addressMapper.selectById(addressId);
        if (addr == null || addr.getDeleted() == 1) {
            throw new BusinessException("地址不存在");
        }
        if (!addr.getUserId().equals(userId)) {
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
        String mobile = RecipientPhone.normalize(dto.getMobile());
        String phone = RecipientPhone.normalize(dto.getPhone());
        if (mobile == null && phone == null
                || (trim(dto.getMobile()) != null && mobile == null)
                || (trim(dto.getPhone()) != null && phone == null)) {
            throw new BusinessException("请填写有效的收件电话，支持区号和国际前缀 +");
        }
        String country = dto.getNation().strip().toUpperCase(Locale.ROOT);
        if (!country.matches("[A-Z]{2}")) {
            throw new BusinessException("国家代码须为两位字母，例如 US 或 GB");
        }

        if (!country.equalsIgnoreCase(addr.getNation()) && !dictMapper.hasCountry(country)) {
            throw new BusinessException("请选择已配置的收件国家或地区");
        }

        addr.setAlias(trim(dto.getAlias()));
        addr.setName(dto.getName().strip());
        addr.setCompany(trim(dto.getCompany()));
        addr.setLinker(trim(dto.getLinker()));
        addr.setMobile(mobile != null ? mobile : "");
        addr.setPhone(phone != null ? phone : "");
        addr.setEmail(trim(dto.getEmail()));
        addr.setNation(country);
        addr.setProvince(dto.getProvince() == null ? "" : dto.getProvince().strip());
        addr.setCity(dto.getCity().strip());
        addr.setCounty(trim(dto.getCounty()));
        addr.setAddress(dto.getAddress().strip());
        addr.setPostCode(dto.getPostCode() == null ? "" : dto.getPostCode().strip());
        addr.setTaxId(trim(dto.getTaxId()));
        addr.setIsDefault(resolveDefaultFlag(dto.getIsDefault()));
    }

    private String trim(String value) {
        return value == null || value.isBlank() ? null : value.strip();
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
