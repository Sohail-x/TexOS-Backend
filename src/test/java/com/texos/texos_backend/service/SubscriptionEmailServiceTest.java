package com.texos.texos_backend.service;

import static org.mockito.ArgumentMatchers.contains;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

import com.texos.texos_backend.entity.Owner;
import com.texos.texos_backend.entity.Restaurant;
import com.texos.texos_backend.entity.Subscription;
import com.texos.texos_backend.entity.SubscriptionPlan;
import com.texos.texos_backend.entity.SubscriptionStatus;
import java.time.LocalDateTime;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

class SubscriptionEmailServiceTest {
    @Test
    void sendsSubscriptionDetailsFromTexos() {
        BrevoEmailService emailService = mock(BrevoEmailService.class);
        SubscriptionEmailService service =
                new SubscriptionEmailService(emailService, new EmailTemplateService());
        ReflectionTestUtils.setField(service, "fromTexos", "hello@texos.co.in");
        Restaurant restaurant = restaurantWithOwner();
        Subscription subscription = subscription();

        service.sendConfirmation(restaurant, subscription);

        verify(emailService).sendFrom(
                eq("hello@texos.co.in"),
                eq("TexOS"),
                eq("owner@example.com"),
                eq("TexOS subscription active"),
                org.mockito.ArgumentMatchers.argThat(text -> text.contains("Saffron Cafe")
                        && text.contains("Plan: Monthly")
                        && text.contains("Duration: 30 days")
                        && text.contains("Status: ACTIVE")
                        && text.contains("2026-12-31T12:00")),
                eq(null));
    }

    @Test
    void subscriptionActivationDoesNotFailWhenBrevoIsUnavailable() {
        BrevoEmailService emailService = mock(BrevoEmailService.class);
        SubscriptionEmailService service =
                new SubscriptionEmailService(emailService, new EmailTemplateService());
        ReflectionTestUtils.setField(service, "fromTexos", "hello@texos.co.in");
        doThrow(new IllegalStateException("Brevo unavailable"))
                .when(emailService).sendFrom(
                        eq("hello@texos.co.in"),
                        eq("TexOS"),
                        eq("owner@example.com"),
                        contains("TexOS subscription"),
                        contains("Plan: Monthly"),
                        eq(null));

        service.sendConfirmation(restaurantWithOwner(), subscription());
    }

    private Restaurant restaurantWithOwner() {
        Owner owner = new Owner();
        owner.setEmail("owner@example.com");
        owner.setFullName("Sohail");
        Restaurant restaurant = new Restaurant();
        restaurant.setId(8L);
        restaurant.setRestaurantName("Saffron Cafe");
        restaurant.setOwner(owner);
        return restaurant;
    }

    private Subscription subscription() {
        SubscriptionPlan plan = new SubscriptionPlan();
        plan.setName("Monthly");
        plan.setDurationDays(30);
        Subscription subscription = new Subscription();
        subscription.setPlan(plan);
        subscription.setStatus(SubscriptionStatus.ACTIVE);
        subscription.setEndDate(LocalDateTime.of(2026, 12, 31, 12, 0));
        return subscription;
    }
}
