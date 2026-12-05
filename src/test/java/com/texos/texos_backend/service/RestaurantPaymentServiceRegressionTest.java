package com.texos.texos_backend.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.texos.texos_backend.dto.BillResponse;
import com.texos.texos_backend.entity.Bill;
import com.texos.texos_backend.entity.CustomerPaymentTransaction;
import com.texos.texos_backend.entity.LoyaltyRedemption;
import com.texos.texos_backend.entity.MenuPriceTaxMode;
import com.texos.texos_backend.entity.OfflineAssistanceRequest;
import com.texos.texos_backend.entity.OrderApprovalStatus;
import com.texos.texos_backend.entity.OrderItem;
import com.texos.texos_backend.entity.OrderStatus;
import com.texos.texos_backend.entity.PaymentReceipt;
import com.texos.texos_backend.entity.PaymentStatus;
import com.texos.texos_backend.entity.Restaurant;
import com.texos.texos_backend.entity.RestaurantOrder;
import com.texos.texos_backend.entity.RestaurantPaymentNotification;
import com.texos.texos_backend.entity.RestaurantTable;
import com.texos.texos_backend.exception.ResourceConflictException;
import com.texos.texos_backend.observability.DashboardRequestMeasurements;
import com.texos.texos_backend.repository.BillRepository;
import com.texos.texos_backend.repository.CustomerPaymentTransactionRepository;
import com.texos.texos_backend.repository.OfflineAssistanceRequestRepository;
import com.texos.texos_backend.repository.OwnerRepository;
import com.texos.texos_backend.repository.PaymentAttemptRepository;
import com.texos.texos_backend.repository.PaymentAuditLogRepository;
import com.texos.texos_backend.repository.PaymentReceiptRepository;
import com.texos.texos_backend.repository.PhonePeWebhookEventRepository;
import com.texos.texos_backend.repository.LoyaltyRedemptionRepository;
import com.texos.texos_backend.repository.RestaurantOrderRepository;
import com.texos.texos_backend.repository.RestaurantPaymentNotificationRepository;
import com.texos.texos_backend.repository.RestaurantRepository;
import com.texos.texos_backend.repository.RestaurantTableRepository;
import jakarta.servlet.http.HttpServletRequest;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.context.ApplicationEventPublisher;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Pageable;

@ExtendWith(MockitoExtension.class)
class RestaurantPaymentServiceRegressionTest {
    @Mock private RestaurantTableRepository tableRepository;
    @Mock private RestaurantOrderRepository orderRepository;
    @Mock private RestaurantRepository restaurantRepository;
    @Mock private BillRepository billRepository;
    @Mock private CustomerBillService customerBillService;
    @Mock private CustomerSessionService customerSessionService;
    @Mock private CustomerPaymentTransactionRepository transactionRepository;
    @Mock private PaymentAttemptRepository attemptRepository;
    @Mock private PaymentAuditLogRepository auditRepository;
    @Mock private RestaurantPhonePeConfigService configService;
    @Mock private PhonePeGateway phonePeGateway;
    @Mock private OfflineAssistanceRequestRepository assistanceRepository;
    @Mock private RestaurantPaymentNotificationRepository notificationRepository;
    @Mock private PhonePeWebhookEventRepository webhookRepository;
    @Mock private PaymentReceiptRepository receiptRepository;
    @Mock private OwnerRepository ownerRepository;
    @Mock private LoyaltyService loyaltyService;
    @Mock private LoyaltyRedemptionRepository loyaltyRedemptionRepository;
    @Mock private ApplicationEventPublisher eventPublisher;
    @Spy private ObjectMapper objectMapper = new ObjectMapper();

    @InjectMocks
    private RestaurantPaymentService service;

    @Test
    void ownerPaymentHistoryPagesTransactionIdsAndKeepsTheListResponse() {
        Restaurant restaurant = new Restaurant();
        restaurant.setId(4L);
        RestaurantTable table = new RestaurantTable();
        table.setTableNumber("8");
        CustomerPaymentTransaction transaction = new CustomerPaymentTransaction();
        transaction.setId(31L);
        transaction.setPaymentStatus("PAID");
        transaction.setAmount(new BigDecimal("25.00"));
        transaction.setTable(table);

        when(restaurantRepository.findByIdAndOwnerId(4L, 6L))
                .thenReturn(Optional.of(restaurant));
        when(transactionRepository.findOwnerPaymentIds(eq(4L), any(Pageable.class)))
                .thenReturn(List.of(31L));
        when(transactionRepository.findAllWithOrdersAndTableByIdIn(List.of(31L)))
                .thenReturn(List.of(transaction));

        List<Map<String, Object>> result = service.getPaymentHistory(4L, 6L, 3, 200);

        ArgumentCaptor<Pageable> pageable = ArgumentCaptor.forClass(Pageable.class);
        verify(transactionRepository).findOwnerPaymentIds(eq(4L), pageable.capture());
        assertEquals(3, pageable.getValue().getPageNumber());
        assertEquals(100, pageable.getValue().getPageSize());
        assertEquals(1, result.size());
        assertEquals(31L, result.get(0).get("transactionId"));
        assertEquals("8", result.get(0).get("tableNumber"));
    }

    @Test
    void emptyOwnerNotificationRecordsOwnershipAndPendingQueryStages() {
        when(restaurantRepository.findByIdAndOwnerId(4L, 6L))
                .thenReturn(Optional.of(new Restaurant()));
        when(notificationRepository
                .findFirstByRestaurant_IdAndNotificationStatusOrderByPriorityAscCreatedAtAsc(
                        4L, "PENDING"))
                .thenReturn(Optional.empty());

        DashboardRequestMeasurements.Measurement measurement =
                DashboardRequestMeasurements.begin(
                        "/api/restaurants/{restaurantId}/payments/notifications/next");
        try {
            assertTrue(service.getNextOwnerNotification(4L, 6L).isEmpty());
            assertTrue(measurement.hasStage(
                    DashboardRequestMeasurements.Measurement.Stage.SERVICE_OWNERSHIP_VALIDATION));
            assertTrue(measurement.hasStage(
                    DashboardRequestMeasurements.Measurement.Stage.PENDING_NOTIFICATION_QUERY));
        } finally {
            DashboardRequestMeasurements.clear();
        }

        verify(restaurantRepository).findByIdAndOwnerId(4L, 6L);
        verify(notificationRepository)
                .findFirstByRestaurant_IdAndNotificationStatusOrderByPriorityAscCreatedAtAsc(
                        4L, "PENDING");
    }

    @Test
    void allowsWaiterRecallAfterCooldownAndCreatesAnotherOwnerNotification() {
        RestaurantTable table = activeTable();
        OfflineAssistanceRequest assistance = assistance(table, LocalDateTime.now(ZoneOffset.UTC).minusMinutes(3));
        when(tableRepository.findByQrTokenAndActiveTrue("qr")).thenReturn(Optional.of(table));
        when(assistanceRepository.findByIdForUpdate(19L)).thenReturn(Optional.of(assistance));
        when(customerSessionService.getOrderNumbers(any(), eq(4L))).thenReturn(Set.of("TX-#104"));

        service.recallWaiter(19L, "qr", org.mockito.Mockito.mock(HttpServletRequest.class));

        ArgumentCaptor<RestaurantPaymentNotification> notification =
                ArgumentCaptor.forClass(RestaurantPaymentNotification.class);
        verify(notificationRepository).save(notification.capture());
        assertEquals("CALL_WAITER", notification.getValue().getNotificationType());
        assertEquals("PENDING", notification.getValue().getNotificationStatus());
        assertEquals(assistance, notification.getValue().getAssistanceRequest());
        verify(eventPublisher).publishEvent(RestaurantLiveUpdateEvent.dashboardChanged(
                4L, RestaurantLiveUpdateEvent.WAITER_REQUEST_CHANGED));
    }

    @Test
    void rejectsWaiterRecallBeforeCooldownWithoutCreatingNotification() {
        RestaurantTable table = activeTable();
        OfflineAssistanceRequest assistance = assistance(table, LocalDateTime.now(ZoneOffset.UTC));
        when(tableRepository.findByQrTokenAndActiveTrue("qr")).thenReturn(Optional.of(table));
        when(assistanceRepository.findByIdForUpdate(19L)).thenReturn(Optional.of(assistance));
        when(customerSessionService.getOrderNumbers(any(), eq(4L))).thenReturn(Set.of("TX-#104"));

        ResourceConflictException error = assertThrows(
                ResourceConflictException.class,
                () -> service.recallWaiter(
                        19L, "qr", org.mockito.Mockito.mock(HttpServletRequest.class)));

        assertEquals("Please wait 2 minutes before trying again.", error.getMessage());
        verifyNoInteractions(notificationRepository);
    }

    @Test
    void recordsOfflinePaymentAndStoresReceiptDateAsIsoText() throws Exception {
        Restaurant restaurant = new Restaurant();
        restaurant.setId(4L);
        restaurant.setRestaurantName("Test Restaurant");
        restaurant.setGstin("19ABCDE1234F1Z5");
        RestaurantTable table = new RestaurantTable();
        table.setId(8L);
        table.setTableNumber("8");
        table.setRestaurant(restaurant);
        RestaurantOrder order = new RestaurantOrder();
        order.setId(12L);
        order.setOrderNumber("TX-#104");
        order.setOrderSessionKey("sitting-1");
        order.setRestaurant(restaurant);
        order.setTable(table);
        order.setOrderStatus(OrderStatus.NEW);
        order.setApprovalStatus(OrderApprovalStatus.NOT_REQUIRED);
        order.setPaymentStatus(PaymentStatus.PENDING);
        order.setTotalAmount(new BigDecimal("25.00"));
        order.setCreatedAt(LocalDateTime.now(ZoneOffset.UTC));
        OrderItem item = new OrderItem();
        item.setOrder(order);
        item.setItemName("Tea");
        item.setQuantity(1);
        item.setUnitPrice(new BigDecimal("25.00"));
        item.setLineTotal(new BigDecimal("25.00"));
        order.setItems(List.of(item));
        RestaurantOrder secondOrder = new RestaurantOrder();
        secondOrder.setId(13L);
        secondOrder.setOrderNumber("TX-#105");
        secondOrder.setOrderSessionKey("sitting-1");
        secondOrder.setRestaurant(restaurant);
        secondOrder.setTable(table);
        secondOrder.setOrderStatus(OrderStatus.NEW);
        secondOrder.setApprovalStatus(OrderApprovalStatus.NOT_REQUIRED);
        secondOrder.setPaymentStatus(PaymentStatus.PENDING);
        secondOrder.setTotalAmount(new BigDecimal("10.00"));
        secondOrder.setCreatedAt(order.getCreatedAt().plusMinutes(1));
        OrderItem secondItem = new OrderItem();
        secondItem.setOrder(secondOrder);
        secondItem.setItemName("Ice cream");
        secondItem.setQuantity(1);
        secondItem.setUnitPrice(new BigDecimal("10.00"));
        secondItem.setLineTotal(new BigDecimal("10.00"));
        secondOrder.setItems(List.of(secondItem));
        BillResponse bill = new BillResponse();
        bill.setOrderIds(List.of(12L, 13L));

        when(restaurantRepository.findByIdAndOwnerId(4L, 6L)).thenReturn(Optional.of(restaurant));
        when(customerBillService.getBillForOwner(4L, 12L)).thenReturn(bill);
        when(orderRepository.findByIdAndRestaurantIdForUpdate(12L, 4L))
                .thenReturn(Optional.of(order));
        when(orderRepository.findByIdAndRestaurantIdForUpdate(13L, 4L))
                .thenReturn(Optional.of(secondOrder));
        when(transactionRepository.findByRestaurantAndActiveKeyForUpdate(4L, "4:sitting-1"))
                .thenReturn(Optional.empty());
        when(transactionRepository.saveAndFlush(any(CustomerPaymentTransaction.class)))
                .thenAnswer(invocation -> {
                    CustomerPaymentTransaction transaction = invocation.getArgument(0);
                    transaction.setId(31L);
                    return transaction;
                });
        when(receiptRepository.findByPaymentTransaction_Id(31L)).thenReturn(Optional.empty());
        Bill canonicalBill = new Bill();
        canonicalBill.setId(101L);
        canonicalBill.setBillNumber("INV/12");
        canonicalBill.setSubtotal(new BigDecimal("35.00"));
        canonicalBill.setTaxMode(MenuPriceTaxMode.EXCLUSIVE);
        canonicalBill.setTaxRate(new BigDecimal("10.00"));
        canonicalBill.setTaxAmount(new BigDecimal("3.50"));
        canonicalBill.setServiceChargeAmount(new BigDecimal("1.75"));
        Bill duplicateByNumber = new Bill();
        duplicateByNumber.setId(102L);
        duplicateByNumber.setBillNumber("INV/12");
        duplicateByNumber.setSubtotal(new BigDecimal("999.00"));
        Bill duplicateById = new Bill();
        duplicateById.setId(101L);
        duplicateById.setBillNumber("INV/OTHER");
        duplicateById.setSubtotal(new BigDecimal("999.00"));
        when(billRepository.findAllCanonicalBillsForOrderIds(List.of(12L, 13L)))
                .thenReturn(List.of(canonicalBill, duplicateByNumber, duplicateById));
        when(billRepository.findByOrderSessionKeyAndSupersededByBillIdIsNull("sitting-1"))
                .thenReturn(Optional.of(canonicalBill));
        LoyaltyRedemption redemption = new LoyaltyRedemption();
        redemption.setPointsUsed(50);
        redemption.setDiscountValue(new BigDecimal("25.00"));
        redemption.setStatus("PENDING");
        when(loyaltyRedemptionRepository.findAllByOrder_IdIn(List.of(12L, 13L)))
                .thenReturn(List.of(redemption));

        Map<String, Object> result = service.recordOfflinePayment(4L, 12L, 6L, "CASH");

        ArgumentCaptor<com.texos.texos_backend.entity.PaymentReceipt> receipt =
                ArgumentCaptor.forClass(com.texos.texos_backend.entity.PaymentReceipt.class);
        verify(receiptRepository).save(receipt.capture());
        String receiptJson = receipt.getValue().getReceiptJson();
        assertTrue(receiptJson.contains("\"paymentDate\":\""));
        assertTrue(receiptJson.contains("Z\""));
        assertTrue(receiptJson.contains("\"rewardPointsUsed\":50"));
        assertTrue(receiptJson.contains("\"rewardDiscountAmount\":25.00"));
        assertTrue(receiptJson.contains("\"subtotal\":35.00"));
        assertTrue(receiptJson.contains("\"taxAmount\":3.50"));
        assertTrue(receiptJson.contains("\"taxRate\":10.00"));
        assertTrue(receiptJson.contains("\"serviceChargeAmount\":1.75"));
        assertTrue(receiptJson.contains("\"restaurantGstin\":\"19ABCDE1234F1Z5\""));
        assertTrue(receiptJson.contains("\"billNumbers\":[\"INV/12\"]"));
        assertTrue(receiptJson.contains("\"orderNumbers\":[\"TX-#104\",\"TX-#105\"]"));
        assertEquals(31L, result.get("transactionId"));
    }

    @Test
    void addsTaxRateWhenReadingAStoredReceiptWithoutOne() {
        Restaurant restaurant = new Restaurant();
        restaurant.setId(4L);
        RestaurantOrder order = new RestaurantOrder();
        order.setId(12L);
        CustomerPaymentTransaction transaction = new CustomerPaymentTransaction();
        transaction.setId(31L);
        transaction.setPaymentStatus("PAID");
        transaction.setOrders(Set.of(order));
        PaymentReceipt storedReceipt = new PaymentReceipt();
        storedReceipt.setReceiptJson("{\"receiptNumber\":\"RCP/31\"}");

        Bill bill = new Bill();
        bill.setSubtotal(new BigDecimal("100.00"));
        bill.setTaxMode(MenuPriceTaxMode.EXCLUSIVE);
        bill.setTaxAmount(new BigDecimal("5.00"));
        when(restaurantRepository.findByIdAndOwnerId(4L, 6L))
                .thenReturn(Optional.of(restaurant));
        when(transactionRepository.findByIdAndRestaurant_Id(31L, 4L))
                .thenReturn(Optional.of(transaction));
        when(receiptRepository.findByPaymentTransaction_Id(31L))
                .thenReturn(Optional.of(storedReceipt));
        when(billRepository.findAllCanonicalBillsForOrderIds(List.of(12L)))
                .thenReturn(List.of(bill));

        Map<String, Object> result = service.getReceipt(4L, 31L, 6L);

        assertEquals("RCP/31", result.get("receiptNumber"));
        assertEquals(new BigDecimal("5.00"), result.get("taxRate"));
    }

    private RestaurantTable activeTable() {
        Restaurant restaurant = new Restaurant();
        restaurant.setId(4L);
        restaurant.setActive(true);
        RestaurantTable table = new RestaurantTable();
        table.setId(8L);
        table.setRestaurant(restaurant);
        return table;
    }

    private OfflineAssistanceRequest assistance(
            RestaurantTable table, LocalDateTime lastRecalledAt) {
        RestaurantOrder order = new RestaurantOrder();
        order.setOrderNumber("TX-#104");
        order.setOrderSessionKey(null);
        OfflineAssistanceRequest assistance = new OfflineAssistanceRequest();
        assistance.setId(19L);
        assistance.setRestaurant(table.getRestaurant());
        assistance.setTable(table);
        assistance.setLatestOrder(order);
        assistance.setRequestedAt(lastRecalledAt);
        assistance.setLastRecalledAt(lastRecalledAt);
        assistance.setRequestStatus("PENDING");
        return assistance;
    }
}
