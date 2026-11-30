package com.texos.texos_backend.exception;

import static org.junit.jupiter.api.Assertions.assertEquals;

import jakarta.servlet.http.HttpServletRequest;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.web.server.ResponseStatusException;

class GlobalExceptionHandlerTest {
    @Test
    void preservesResponseStatusAndReasonInsteadOfReturningUnexpectedError() {
        GlobalExceptionHandler handler = new GlobalExceptionHandler();
        HttpServletRequest request = new MockHttpServletRequest(
                "POST", "/api/public/customers/forgot-password");

        ResponseEntity<Map<String, Object>> response = handler.handleResponseStatus(
                new ResponseStatusException(
                        HttpStatus.SERVICE_UNAVAILABLE,
                        "Password reset email could not be sent. Please try again later."),
                request);

        assertEquals(HttpStatus.SERVICE_UNAVAILABLE, response.getStatusCode());
        assertEquals(
                "Password reset email could not be sent. Please try again later.",
                response.getBody().get("message"));
    }
}
