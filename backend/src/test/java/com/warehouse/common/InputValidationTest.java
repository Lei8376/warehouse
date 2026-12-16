package com.warehouse.common;

import com.warehouse.module.address.service.RecipientPhone;
import com.warehouse.module.adminops.dto.InboundPackageRequest;
import com.warehouse.module.auth.dto.LoginRequest;
import com.warehouse.module.auth.dto.RegisterRequest;
import jakarta.validation.Validation;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class InputValidationTest {

    @Test
    void registrationChecksCharactersAndBytesButLoginKeepsCompatiblePasswords() {
        try (var factory = Validation.buildDefaultValidatorFactory()) {
            var validator = factory.getValidator();
            var register = new RegisterRequest();
            register.setUsername("valid-user");
            register.setPhone("");
            register.setPassword("pass123");
            assertFalse(validator.validate(register).isEmpty());
            register.setPassword("密".repeat(25));
            assertFalse(validator.validate(register).isEmpty());
            register.setPassword("valid2026");
            assertTrue(validator.validate(register).isEmpty());

            var login = new LoginRequest();
            login.setUsername("valid-user");
            login.setPassword("abc123");
            assertTrue(validator.validate(login).isEmpty());
        }
    }

    @Test
    void acceptsInternationalRecipientNumbersAndRejectsLettersOrMultiplePrefixes() {
        assertEquals("+442071234567", RecipientPhone.normalize("+44 (20) 7123-4567"));
        assertNull(RecipientPhone.normalize("call 123456"));
        assertNull(RecipientPhone.normalize("++44123456"));
        assertNull(RecipientPhone.normalize("1234567890123456"));
    }

    @Test
    void inboundRequiresWarehouseSlotPhotoAndPositiveWeight() {
        try (var factory = Validation.buildDefaultValidatorFactory()) {
            var validator = factory.getValidator();
            var request = new InboundPackageRequest();
            request.setWarehouseCode("W1");
            request.setShelfNo("S1");
            request.setWeight(BigDecimal.ZERO);
            assertEquals(List.of("photos", "weight"),
                    validator.validate(request).stream().map(v -> v.getPropertyPath().toString()).sorted().toList());
            request.setWeight(new BigDecimal("0.542"));
            request.setPhotos(List.of("data:image/jpeg;base64,AAAA"));
            assertTrue(validator.validate(request).isEmpty());
        }
    }
}
