package com.texos.texos_backend.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

import com.texos.texos_backend.dto.ContactMessageRequest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.server.ResponseStatusException;

class ContactMessageServiceTest {
    private final BrevoEmailService emailService = mock(BrevoEmailService.class);
    private final ContactMessageService service =
            new ContactMessageService(emailService, new EmailTemplateService());

    @BeforeEach
    void configureMail() {
        ReflectionTestUtils.setField(service, "contactTo", "support@example.com");
        ReflectionTestUtils.setField(service, "fromTexos", "hello@texos.co.in");
    }

    @Test
    void sendsContactMessageToSupportAndSetsReplyToTheCustomer() {
        ContactMessageRequest request = request();

        service.send(request);

        verify(emailService).sendFrom(
                org.mockito.ArgumentMatchers.eq("hello@texos.co.in"),
                org.mockito.ArgumentMatchers.eq("TexOS"),
                org.mockito.ArgumentMatchers.eq("support@example.com"),
                org.mockito.ArgumentMatchers.eq("TexOS contact: Help with setup"),
                org.mockito.ArgumentMatchers.argThat(text -> text != null
                        && text.contains("General Enquiries")
                        && text.contains("Please contact me.")),
                org.mockito.ArgumentMatchers.eq("customer@example.com")
        );
    }

    @Test
    void defaultsContactDestinationToTexosSupport() {
        ReflectionTestUtils.setField(service, "contactTo", "");

        service.send(request());

        verify(emailService).sendFrom(
                org.mockito.ArgumentMatchers.eq("hello@texos.co.in"),
                org.mockito.ArgumentMatchers.eq("TexOS"),
                org.mockito.ArgumentMatchers.eq("support@texos.co.in"),
                org.mockito.ArgumentMatchers.anyString(),
                org.mockito.ArgumentMatchers.anyString(),
                org.mockito.ArgumentMatchers.eq("customer@example.com"));
    }

    @Test
    void reportsUnavailableWhenBrevoRejectsTheMessage() {
        doThrow(new IllegalStateException("Brevo unavailable"))
        .when(emailService).sendFrom(
                org.mockito.ArgumentMatchers.anyString(),
                org.mockito.ArgumentMatchers.anyString(),
                org.mockito.ArgumentMatchers.anyString(),
                org.mockito.ArgumentMatchers.anyString(),
                org.mockito.ArgumentMatchers.anyString(),
                org.mockito.ArgumentMatchers.anyString()
        );

        ResponseStatusException exception = assertThrows(
            ResponseStatusException.class,
            () -> service.send(request())
        );

        assertEquals(HttpStatus.SERVICE_UNAVAILABLE, exception.getStatusCode());
    }

    private ContactMessageRequest request() {
        ContactMessageRequest request = new ContactMessageRequest();
        request.setName("Customer Name");
        request.setEmail("customer@example.com");
        request.setSubject("Help with setup");
        request.setCategory("General Enquiries");
        request.setMessage("Please contact me.");
        return request;
    }
}
