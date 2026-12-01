package com.texos.texos_backend.service;

import com.texos.texos_backend.entity.Owner;
import com.texos.texos_backend.entity.Restaurant;
import com.texos.texos_backend.entity.Subscription;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class SubscriptionEmailService {
    private static final Logger log =
            LoggerFactory.getLogger(SubscriptionEmailService.class);

    private final BrevoEmailService emailService;
    private final EmailTemplateService emailTemplateService;

    @Value("${app.mail.from-texos:${app.mail.from:}}")
    private String fromTexos;

    public void sendConfirmation(Restaurant restaurant, Subscription subscription) {
        Owner owner = restaurant.getOwner();
        if (owner == null || owner.getEmail() == null || owner.getEmail().isBlank()) {
            log.warn("Skipping subscription email for restaurant {} without an owner email.",
                    restaurant.getId());
            return;
        }
        EmailTemplateService.EmailTemplate template =
                emailTemplateService.subscriptionConfirmation(
                        owner.getFullName(),
                        restaurant.getRestaurantName(),
                        subscription.getPlan().getName(),
                        subscription.getPlan().getDurationDays(),
                        subscription.getStatus().name(),
                        subscription.getEndDate());
        try {
            emailService.sendFrom(
                    fromTexos,
                    "TexOS",
                    owner.getEmail(),
                    template.subject(),
                    template.body(),
                    null);
        } catch (RuntimeException ex) {
            log.error("Subscription email delivery failed for restaurant {}.",
                    restaurant.getId(), ex);
        }
    }
}
