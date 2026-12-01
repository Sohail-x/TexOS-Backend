package com.texos.texos_backend.service;

import com.texos.texos_backend.entity.Owner;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class OwnerWelcomeEmailService {
    private static final Logger log =
            LoggerFactory.getLogger(OwnerWelcomeEmailService.class);

    private final BrevoEmailService emailService;
    private final EmailTemplateService emailTemplateService;

    @Value("${app.mail.from-texos:${app.mail.from:}}")
    private String fromTexos;

    public void sendWelcome(Owner owner) {
        if (owner.getEmail() == null || owner.getEmail().isBlank()) {
            log.warn("Skipping welcome email for owner {} without an email address.", owner.getId());
            return;
        }
        EmailTemplateService.EmailTemplate template =
                emailTemplateService.welcome(owner.getFullName());
        try {
            emailService.sendFrom(
                    fromTexos,
                    "TexOS",
                    owner.getEmail(),
                    template.subject(),
                    template.body(),
                    null);
        } catch (RuntimeException ex) {
            log.error("Welcome email delivery failed for owner {}.", owner.getId(), ex);
        }
    }
}
