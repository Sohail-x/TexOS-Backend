package com.texos.texos_backend.service;

import com.texos.texos_backend.dto.AdminOwnerEmailRequest;
import com.texos.texos_backend.entity.Owner;
import com.texos.texos_backend.exception.InvalidRequestException;
import com.texos.texos_backend.exception.ResourceNotFoundException;
import com.texos.texos_backend.repository.OwnerRepository;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

@Service
@RequiredArgsConstructor
public class AdminOwnerEmailService {
    private static final Logger log =
            LoggerFactory.getLogger(AdminOwnerEmailService.class);
    private static final String ADMIN_REPLY_TO = "admin@texos.co.in";

    private final OwnerRepository ownerRepository;
    private final BrevoEmailService emailService;
    private final EmailTemplateService emailTemplateService;

    @Value("${app.mail.from-admin:${app.mail.from:}}")
    private String fromAdmin;

    public void sendToOwner(Long ownerId, AdminOwnerEmailRequest request) {
        Owner owner = ownerRepository.findById(ownerId)
                .filter(Owner::isActive)
                .filter(found -> found.getDeletedAt() == null)
                .orElseThrow(() -> new ResourceNotFoundException("Active owner not found"));
        if (owner.getEmail() == null || owner.getEmail().isBlank()) {
            throw new InvalidRequestException("This owner does not have a registered email address.");
        }

        EmailTemplateService.EmailTemplate template =
                emailTemplateService.adminOwnerMessage(
                        owner.getFullName(), request.getSubject(), request.getMessage());
        try {
            emailService.sendFrom(
                    fromAdmin,
                    "TexOS Admin",
                    owner.getEmail(),
                    template.subject(),
                    template.body(),
                    ADMIN_REPLY_TO);
        } catch (RuntimeException ex) {
            log.error("Admin email delivery failed for owner {}.", ownerId, ex);
            throw new ResponseStatusException(
                    HttpStatus.SERVICE_UNAVAILABLE,
                    "Email could not be sent. Please try again later.",
                    ex);
        }
    }
}
