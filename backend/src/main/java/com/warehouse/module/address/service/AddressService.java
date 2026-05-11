package com.warehouse.module.address.service;

import com.warehouse.module.address.dto.AddressDTO;
import com.warehouse.module.address.entity.ReceiverAddress;

import java.util.List;

public interface AddressService {
    List<ReceiverAddress> listByUser(Long userId);
    ReceiverAddress add(Long userId, AddressDTO dto);
    ReceiverAddress update(Long userId, Long addressId, AddressDTO dto);
    void delete(Long userId, Long addressId);
    void setDefault(Long userId, Long addressId);
}
