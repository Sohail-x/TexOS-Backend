package com.texos.texos_backend.service;

import com.texos.texos_backend.dto.ContactMessageRequest;
import java.time.LocalDateTime;
import org.springframework.stereotype.Service;

@Service
public class EmailTemplateService {
    public EmailTemplate ownerPasswordReset(String ownerName, String resetUrl) {
        return new EmailTemplate(
                "Reset your TexOS password",
                "Hello " + ownerName + ",\n\n"
                        + "Use the following link to reset your TexOS password. "
                        + "It expires in 30 minutes and can only be used once:\n\n"
                        + resetUrl + "\n\n"
                        + "If you did not request this, you can ignore this email.");
    }

    public EmailTemplate customerPasswordReset(String customerName, String resetUrl) {
        return new EmailTemplate(
                "Reset your TexOS customer password",
                "Hello " + customerName + ",\n\n"
                        + "Use the following link to reset your TexOS customer password. "
                        + "It expires in 30 minutes and can only be used once:\n\n"
                        + resetUrl + "\n\n"
                        + "If you did not request this, you can ignore this email.");
    }

    public EmailTemplate welcome(String ownerName) {
        return new EmailTemplate(
                "Welcome to TexOS",
                "Hello " + ownerName + ",\n\n"
                        + "Welcome to TexOS — your restaurant operating system. "
                        + "Your account is ready to help you manage your restaurant operations "
                        + "from one place.\n\n"
                        + "Sign in to your TexOS dashboard to get started.\n\n"
                        + "Regards,\nThe TexOS Team");
    }

    public EmailTemplate subscriptionConfirmation(
            String ownerName,
            String restaurantName,
            String planName,
            int durationDays,
            String status,
            LocalDateTime expiresAt) {
        return new EmailTemplate(
                "TexOS subscription " + status.toLowerCase(),
                "Hello " + ownerName + ",\n\n"
                        + "This is to confirm the subscription update for "
                        + restaurantName + ".\n\n"
                        + "Plan: " + planName + "\n"
                        + "Duration: " + durationDays + " days\n"
                        + "Status: " + status + "\n"
                        + "Valid until: " + expiresAt + " UTC\n\n"
                        + "Thank you for choosing TexOS.\n\n"
                        + "Regards,\nThe TexOS Team");
    }

    public EmailTemplate contactMessage(ContactMessageRequest request) {
        String senderEmail = request.getEmail().trim();
        String subject = sanitizeSubject(request.getSubject());
        return new EmailTemplate(
                "TexOS contact: " + subject,
                "A message was submitted through the TexOS contact form.\n\n"
                        + "Name: " + request.getName().trim() + "\n"
                        + "Email: " + senderEmail + "\n"
                        + "Category: " + request.getCategory() + "\n"
                        + "Subject: " + subject + "\n\n"
                        + "Message:\n" + request.getMessage().trim());
    }

    public EmailTemplate adminOwnerMessage(
            String ownerName, String subject, String message) {
        return new EmailTemplate(
                sanitizeSubject(subject),
                "Hello " + ownerName + ",\n\n"
                        + message.trim()
                        + "\n\nRegards,\nTexOS Admin");
    }

    private String sanitizeSubject(String subject) {
        return subject.trim().replaceAll("[\\r\\n]+", " ");
    }

    public record EmailTemplate(String subject, String body) {
    }
}
