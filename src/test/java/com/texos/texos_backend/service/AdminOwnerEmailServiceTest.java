package com.texos.texos_backend.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.texos.texos_backend.dto.AdminOwnerEmailRequest;
import com.texos.texos_backend.entity.Owner;
import com.texos.texos_backend.repository.OwnerRepository;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

class AdminOwnerEmailServiceTest {
    @Test
    void sendsAdminEmailFromConfiguredAddressWithAdminReplyTo() {
        OwnerRepository ownerRepository = mock(OwnerRepository.class);
        BrevoEmailService emailService = mock(BrevoEmailService.class);
        AdminOwnerEmailService service = new AdminOwnerEmailService(
                ownerRepository, emailService, new EmailTemplateService());
        ReflectionTestUtils.setField(service, "fromAdmin", "admin@texos.co.in");
        Owner owner = new Owner();
        owner.setEmail("owner@example.com");
        owner.setFullName("Sohail");
        when(ownerRepository.findById(12L)).thenReturn(Optional.of(owner));
        AdminOwnerEmailRequest request = new AdminOwnerEmailRequest();
        request.setSubject("  Important\r\nupdate ");
        request.setMessage("Please review your account.");

        service.sendToOwner(12L, request);

        verify(emailService).sendFrom(
                eq("admin@texos.co.in"),
                eq("TexOS Admin"),
                eq("owner@example.com"),
                eq("Important update"),
                org.mockito.ArgumentMatchers.contains("Please review your account."),
                eq("admin@texos.co.in"));
    }
}
