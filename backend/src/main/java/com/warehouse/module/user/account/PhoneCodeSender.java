package com.warehouse.module.user.account;

/** Adapter implemented by the configured SMS provider. Throw if the provider rejects delivery. */
public interface PhoneCodeSender {
    void sendChangePhoneCode(String phone, String code);
}
