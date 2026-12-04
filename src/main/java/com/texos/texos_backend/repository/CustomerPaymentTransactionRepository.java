package com.texos.texos_backend.repository;

import com.texos.texos_backend.entity.CustomerPaymentTransaction;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;
import java.util.Collection;

public interface CustomerPaymentTransactionRepository extends JpaRepository<CustomerPaymentTransaction, Long> {
    boolean existsByTable_Id(Long tableId);

    @Modifying
    @Query("""
            update CustomerPaymentTransaction payment
            set payment.customer = null
            where payment.customer.id = :customerId
            """)
    int anonymizeCustomerDetails(@Param("customerId") Long customerId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
            select transaction from CustomerPaymentTransaction transaction
            where transaction.restaurant.id = :restaurantId and transaction.activeKey = :activeKey
            """)
    Optional<CustomerPaymentTransaction> findByRestaurantAndActiveKeyForUpdate(
            @Param("restaurantId") Long restaurantId,
            @Param("activeKey") String activeKey);

    Optional<CustomerPaymentTransaction> findByIdAndRestaurant_Id(Long id, Long restaurantId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select payment from CustomerPaymentTransaction payment where payment.id = :id")
    Optional<CustomerPaymentTransaction> findByIdForUpdate(@Param("id") Long id);

    @EntityGraph(attributePaths = "orders")
    List<CustomerPaymentTransaction> findAllByRestaurant_IdAndCustomer_IdOrderByCreatedAtDesc(
            Long restaurantId, Long customerId);

    List<CustomerPaymentTransaction> findAllByRestaurant_IdOrderByCreatedAtDesc(Long restaurantId);

    @Query("""
            select payment.id
            from CustomerPaymentTransaction payment
            where payment.restaurant.id = :restaurantId
              and payment.customer.id = :customerId
            order by payment.createdAt desc, payment.id desc
            """)
    List<Long> findCustomerPaymentIds(
            @Param("restaurantId") Long restaurantId,
            @Param("customerId") Long customerId,
            Pageable pageable);

    @Query("""
            select payment.id
            from CustomerPaymentTransaction payment
            where payment.restaurant.id = :restaurantId
            order by payment.createdAt desc, payment.id desc
            """)
    List<Long> findOwnerPaymentIds(
            @Param("restaurantId") Long restaurantId, Pageable pageable);

    @Query("""
            select payment.id
            from CustomerPaymentTransaction payment
            join payment.orders order
            where order.id in :orderIds
              and payment.restaurant.id = :restaurantId
            group by payment.id, payment.createdAt
            order by payment.createdAt desc, payment.id desc
            """)
    List<Long> findGuestPaymentIds(
            @Param("orderIds") Collection<Long> orderIds,
            @Param("restaurantId") Long restaurantId,
            Pageable pageable);

    @Query("""
            select distinct payment
            from CustomerPaymentTransaction payment
            left join fetch payment.orders
            left join fetch payment.table
            where payment.id in :paymentIds
            """)
    List<CustomerPaymentTransaction> findAllWithOrdersAndTableByIdIn(
            @Param("paymentIds") Collection<Long> paymentIds);

    Optional<CustomerPaymentTransaction> findFirstByOrders_IdAndRestaurant_IdOrderByCreatedAtDesc(
            Long orderId, Long restaurantId);

    @EntityGraph(attributePaths = "orders")
    List<CustomerPaymentTransaction> findAllByOrders_IdInAndRestaurant_Id(
            Collection<Long> orderIds, Long restaurantId);
}
