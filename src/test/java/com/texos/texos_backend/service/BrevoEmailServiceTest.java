package com.texos.texos_backend.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.fasterxml.jackson.databind.ObjectMapper;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.test.util.ReflectionTestUtils;

class BrevoEmailServiceTest {
    @Test
    void sendFromUsesExplicitSenderAndReplyTo() throws Exception {
        ObjectMapper mapper = mock(ObjectMapper.class);
        HttpClient client = mock(HttpClient.class);
        HttpResponse<String> response = mock(HttpResponse.class);
        when(mapper.writeValueAsString(any())).thenReturn("{}");
        when(response.statusCode()).thenReturn(202);
        when(client.send(any(HttpRequest.class),
                org.mockito.ArgumentMatchers.<HttpResponse.BodyHandler<String>>any()))
                .thenReturn(response);
        BrevoEmailService service = new BrevoEmailService(mapper, client);
        ReflectionTestUtils.setField(service, "apiKey", "test-api-key");

        service.sendFrom(
                "noreply@texos.co.in",
                "TexOS Security",
                "owner@example.com",
                "Reset your password",
                "Reset link",
                "support@texos.co.in");

        ArgumentCaptor<Object> payloadCaptor = ArgumentCaptor.forClass(Object.class);
        verify(mapper).writeValueAsString(payloadCaptor.capture());
        Map<?, ?> payload = (Map<?, ?>) payloadCaptor.getValue();
        assertEquals(Map.of("name", "TexOS Security", "email", "noreply@texos.co.in"),
                payload.get("sender"));
        assertEquals(Map.of("email", "owner@example.com"),
                ((java.util.List<?>) payload.get("to")).get(0));
        assertEquals(Map.of("email", "support@texos.co.in"), payload.get("replyTo"));
    }

    @Test
    void legacySendUsesConfiguredDefaultSender() throws Exception {
        ObjectMapper mapper = mock(ObjectMapper.class);
        HttpClient client = mock(HttpClient.class);
        HttpResponse<String> response = mock(HttpResponse.class);
        when(mapper.writeValueAsString(any())).thenReturn("{}");
        when(response.statusCode()).thenReturn(202);
        when(client.send(any(HttpRequest.class),
                org.mockito.ArgumentMatchers.<HttpResponse.BodyHandler<String>>any()))
                .thenReturn(response);
        BrevoEmailService service = new BrevoEmailService(mapper, client);
        ReflectionTestUtils.setField(service, "apiKey", "test-api-key");
        ReflectionTestUtils.setField(service, "senderEmail", "default@texos.co.in");
        ReflectionTestUtils.setField(service, "senderName", "Default TexOS");

        service.send("owner@example.com", "Notice", "Message", null);

        ArgumentCaptor<Object> payloadCaptor = ArgumentCaptor.forClass(Object.class);
        verify(mapper).writeValueAsString(payloadCaptor.capture());
        assertEquals(Map.of("name", "Default TexOS", "email", "default@texos.co.in"),
                ((Map<?, ?>) payloadCaptor.getValue()).get("sender"));
    }
}
