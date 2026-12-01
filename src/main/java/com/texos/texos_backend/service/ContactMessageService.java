package com.texos.texos_backend.service;

import com.texos.texos_backend.dto.ContactMessageRequest;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

@Service
public class ContactMessageService {
    private static final String DEFAULT_CONTACT_TO = "support@texos.co.in";

    private static final Logger log =
            LoggerFactory.getLogger(ContactMessageService.class);

    private final BrevoEmailService emailService;
    private final EmailTemplateService emailTemplateService;

    @Value("${app.mail.contact-to:support@texos.co.in}")
    private String contactTo;

    @Value("${app.mail.from-texos:${app.mail.from:}}")
    private String fromTexos;

    public ContactMessageService(
            BrevoEmailService emailService,
            EmailTemplateService emailTemplateService) {
        this.emailService = emailService;
        this.emailTemplateService = emailTemplateService;
    }

    public void send(ContactMessageRequest request) {

        String senderEmail = request.getEmail().trim();
        String recipient = contactTo == null || contactTo.isBlank()
                ? DEFAULT_CONTACT_TO
                : contactTo;
        EmailTemplateService.EmailTemplate template =
                emailTemplateService.contactMessage(request);

        try {
            emailService.sendFrom(
                    fromTexos,
                    "TexOS",
                    recipient,
                    template.subject(),
                    template.body(),
                    senderEmail
            );

        } catch (IllegalStateException ex) {
            log.error("Contact email delivery failed: {}", ex.getMessage());

            throw new ResponseStatusException(
                    HttpStatus.SERVICE_UNAVAILABLE,
                    "Your message could not be delivered. Please try again later.",
                    ex
            );
        }
    }
}
