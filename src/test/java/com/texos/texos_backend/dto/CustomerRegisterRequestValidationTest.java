package com.texos.texos_backend.dto;

import static org.junit.jupiter.api.Assertions.assertTrue;

import jakarta.validation.Validation;
import org.junit.jupiter.api.Test;

class CustomerRegisterRequestValidationTest {
    @Test
    void signupRequiresAnEmailAddress() {
        CustomerRegisterRequest request = new CustomerRegisterRequest();
        request.setFullName("Asha");
        request.setMobileNumber("9876543210");
        request.setEmail(" ");
        request.setPassword("password123");
        request.setQrToken("table-token");

        try (var validatorFactory = Validation.buildDefaultValidatorFactory()) {
            assertTrue(validatorFactory.getValidator().validate(request).stream()
                    .anyMatch(violation -> violation.getPropertyPath().toString().equals("email")));
        }
    }
}
