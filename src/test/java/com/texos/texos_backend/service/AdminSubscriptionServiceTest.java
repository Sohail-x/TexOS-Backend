package com.texos.texos_backend.service;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.texos.texos_backend.entity.SubscriptionPlan;
import com.texos.texos_backend.repository.RestaurantRepository;
import com.texos.texos_backend.repository.SubscriptionPaymentRepository;
import com.texos.texos_backend.repository.SubscriptionPlanRepository;
import com.texos.texos_backend.repository.SubscriptionRepository;
import java.util.Optional;
import org.junit.jupiter.api.Test;

class AdminSubscriptionServiceTest {
    private final RestaurantRepository restaurantRepository = mock(RestaurantRepository.class);
    private final SubscriptionRepository subscriptionRepository = mock(SubscriptionRepository.class);
    private final SubscriptionPaymentRepository paymentRepository =
            mock(SubscriptionPaymentRepository.class);
    private final SubscriptionPlanRepository planRepository = mock(SubscriptionPlanRepository.class);
    private final AdminSubscriptionService service = new AdminSubscriptionService(
            restaurantRepository, subscriptionRepository, paymentRepository, planRepository);

    @Test
    void deletingPlanWithSubscriptionDeactivatesIt() {
        SubscriptionPlan plan = new SubscriptionPlan();
        plan.setActive(true);
        when(planRepository.findById(12L)).thenReturn(Optional.of(plan));
        when(subscriptionRepository.existsByPlan_Id(12L)).thenReturn(true);

        service.deletePlan(12L);

        assertFalse(plan.isActive());
        verify(planRepository).save(plan);
    }

    @Test
    void deletingUnreferencedPlanRemovesIt() {
        SubscriptionPlan plan = new SubscriptionPlan();
        when(planRepository.findById(13L)).thenReturn(Optional.of(plan));
        when(subscriptionRepository.existsByPlan_Id(13L)).thenReturn(false);
        when(paymentRepository.existsByPlan_Id(13L)).thenReturn(false);

        service.deletePlan(13L);

        verify(planRepository).delete(plan);
        assertTrue(plan.isActive());
    }

    @Test
    void deletingPlanReferencedByPaymentHistoryDeactivatesIt() {
        SubscriptionPlan plan = new SubscriptionPlan();
        plan.setActive(true);
        when(planRepository.findById(14L)).thenReturn(Optional.of(plan));
        when(subscriptionRepository.existsByPlan_Id(14L)).thenReturn(false);
        when(paymentRepository.existsByPlan_Id(14L)).thenReturn(true);

        service.deletePlan(14L);

        assertFalse(plan.isActive());
        verify(planRepository).save(plan);
    }
}
