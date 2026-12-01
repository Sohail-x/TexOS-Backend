package com.texos.texos_backend.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.texos.texos_backend.entity.Owner;
import com.texos.texos_backend.repository.MenuCategoryRepository;
import com.texos.texos_backend.repository.MenuItemRepository;
import com.texos.texos_backend.repository.OwnerRepository;
import com.texos.texos_backend.repository.RestaurantRepository;
import org.junit.jupiter.api.Test;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.util.ReflectionTestUtils;

class OwnerServiceTest {
    @Test
    void registrationSucceedsAndSendsWelcomeEmailFromTexosEvenIfBrevoFails() {
        OwnerRepository owners = mock(OwnerRepository.class);
        PasswordEncoder passwordEncoder = mock(PasswordEncoder.class);
        BrevoEmailService emailService = mock(BrevoEmailService.class);
        OwnerWelcomeEmailService welcomeEmailService =
                new OwnerWelcomeEmailService(emailService, new EmailTemplateService());
        ReflectionTestUtils.setField(welcomeEmailService, "fromTexos", "hello@texos.co.in");
        OwnerService service = new OwnerService(
                owners,
                passwordEncoder,
                mock(RestaurantRepository.class),
                mock(MenuCategoryRepository.class),
                mock(MenuItemRepository.class),
                welcomeEmailService);
        Owner owner = new Owner();
        owner.setId(17L);
        owner.setFullName("Sohail Khan");
        owner.setEmail("sohail@example.com");
        owner.setPhone("9876543210");
        owner.setPasswordHash("raw-password");
        when(passwordEncoder.encode("raw-password")).thenReturn("encoded-password");
        when(owners.existsByEmail("sohail@example.com")).thenReturn(false);
        when(owners.existsByPhone("9876543210")).thenReturn(false);
        when(owners.save(any(Owner.class))).thenAnswer(invocation -> invocation.getArgument(0));
        doThrow(new IllegalStateException("Brevo unavailable"))
                .when(emailService).sendFrom(
                        any(), any(), any(), any(), any(), any());

        Owner registered = service.registerOwner(owner);

        assertEquals("encoded-password", registered.getPasswordHash());
        verify(emailService).sendFrom(
                eq("hello@texos.co.in"),
                eq("TexOS"),
                eq("sohail@example.com"),
                eq("Welcome to TexOS"),
                org.mockito.ArgumentMatchers.contains("Hello Sohail Khan"),
                eq(null));
    }
}
