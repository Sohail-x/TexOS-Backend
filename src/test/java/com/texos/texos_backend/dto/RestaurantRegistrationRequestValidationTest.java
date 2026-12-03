package com.texos.texos_backend.dto;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import jakarta.validation.Validation;
import org.junit.jupiter.api.Test;

class RestaurantRegistrationRequestValidationTest {
    @Test
    void normalizesValidGstinAndAllowsAnOmittedValue() {
        try (var validatorFactory = Validation.buildDefaultValidatorFactory()) {
            var validator = validatorFactory.getValidator();
            RestaurantRegistrationRequest request = new RestaurantRegistrationRequest();
            request.setRestaurantName("Test Restaurant");
            request.setGstin(" 19abcde1234f1z5 ");

            assertTrue(validator.validate(request).isEmpty());
            assertTrue(request.isGstinProvided());
            assertEquals("19ABCDE1234F1Z5", request.getGstin());

            RestaurantRegistrationRequest omitted = new RestaurantRegistrationRequest();
            omitted.setRestaurantName("Test Restaurant");
            assertTrue(validator.validate(omitted).isEmpty());
            assertFalse(omitted.isGstinProvided());

            RestaurantRegistrationRequest blank = new RestaurantRegistrationRequest();
            blank.setRestaurantName("Test Restaurant");
            blank.setGstin("  ");
            assertNull(blank.getGstin());
            assertTrue(validator.validate(blank).isEmpty());
        }
    }

    @Test
    void rejectsMalformedGstin() {
        try (var validatorFactory = Validation.buildDefaultValidatorFactory()) {
            RestaurantRegistrationRequest request = new RestaurantRegistrationRequest();
            request.setRestaurantName("Test Restaurant");
            request.setGstin("19ABCDE1234F0Z5");

            assertTrue(validatorFactory.getValidator().validate(request).stream()
                    .anyMatch(violation -> violation.getPropertyPath().toString().equals("gstin")));
        }
    }
}
