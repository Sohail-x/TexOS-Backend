package com.texos.texos_backend.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.texos.texos_backend.entity.OrderApprovalStatus;
import com.texos.texos_backend.entity.OrderStatus;
import com.texos.texos_backend.entity.PaymentStatus;
import com.texos.texos_backend.repository.BillRepository;
import com.texos.texos_backend.repository.OrderItemRepository;
import com.texos.texos_backend.repository.RestaurantOrderRepository;
import com.texos.texos_backend.repository.RestaurantRepository;
import java.math.BigDecimal;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;

class DashboardAnalyticsPaginationTest {
    private final RestaurantOrderRepository orderRepository =
            mock(RestaurantOrderRepository.class);
    private final OrderItemRepository orderItemRepository = mock(OrderItemRepository.class);
    private final DashboardService service = new DashboardService(
            orderRepository,
            mock(RestaurantRepository.class),
            orderItemRepository,
            mock(BillRepository.class),
            mock(BillService.class),
            mock(OrderService.class));

    @Test
    void paginationAppliesOnlyToOrderRowsNotAnalyticsAggregates() {
        Long restaurantId = 42L;
        List<OrderApprovalStatus> hiddenStatuses =
                List.of(OrderApprovalStatus.PENDING, OrderApprovalStatus.REJECTED);
        when(orderRepository.getAnalyticsTotals(
                eq(restaurantId), eq(hiddenStatuses), isNull(), isNull(),
                eq(PaymentStatus.PAID), eq(PaymentStatus.PENDING), eq(OrderStatus.CANCELLED)))
                .thenReturn(Collections.singletonList(new Object[]{
                        20L, 8L, 3L, 2L, new BigDecimal("1250.00")}));
        when(orderRepository.countOrdersByStatusForAnalytics(
                eq(restaurantId), eq(hiddenStatuses), isNull(), isNull()))
                .thenReturn(Collections.singletonList(new Object[]{OrderStatus.NEW, 4L}));
        when(orderItemRepository.findTopOrderedItems(
                eq(restaurantId), eq(hiddenStatuses), isNull(), isNull(), any(Pageable.class)))
                .thenReturn(List.of());
        when(orderRepository.findAnalyticsOrderIdsPage(
                eq(restaurantId), eq(hiddenStatuses), isNull(), isNull(), any(Pageable.class)))
                .thenReturn(List.of());

        Map<String, Object> response = service.getAnalytics(restaurantId, "all", 2, 200);

        ArgumentCaptor<Pageable> pageable = ArgumentCaptor.forClass(Pageable.class);
        verify(orderRepository).findAnalyticsOrderIdsPage(
                eq(restaurantId), eq(hiddenStatuses), isNull(), isNull(), pageable.capture());
        assertEquals(PageRequest.of(2, 100), pageable.getValue());
        assertEquals(20L, response.get("total"));
        assertEquals(8L, response.get("paid"));
        assertEquals(new BigDecimal("1250.00"), response.get("revenue"));
        @SuppressWarnings("unchecked")
        List<Map<String, Object>> statusCounts =
                (List<Map<String, Object>>) response.get("statusCounts");
        assertEquals(4L, statusCounts.get(0).get("count"));
        assertEquals(List.of(), response.get("orders"));
    }
}
