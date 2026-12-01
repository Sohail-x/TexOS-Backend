package com.texos.texos_backend.controller;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

import com.texos.texos_backend.dto.AdminOwnerEmailRequest;
import com.texos.texos_backend.service.AdminOwnerEmailService;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;

class AdminOwnerEmailControllerTest {
    @Test
    void sendsEmailToRequestedOwner() {
        AdminOwnerEmailService service = mock(AdminOwnerEmailService.class);
        AdminOwnerEmailController controller = new AdminOwnerEmailController(service);
        AdminOwnerEmailRequest request = new AdminOwnerEmailRequest();
        request.setSubject("Account update");
        request.setMessage("Your account is ready.");

        var response = controller.emailOwner(42L, request);

        assertEquals(HttpStatus.OK, response.getStatusCode());
        verify(service).sendToOwner(42L, request);
    }
}
