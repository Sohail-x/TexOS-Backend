package com.texos.texos_backend.repository;

import com.texos.texos_backend.entity.CustomerPasswordResetToken;
import java.time.LocalDateTime;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.transaction.annotation.Transactional;
import jakarta.persistence.LockModeType;

public interface CustomerPasswordResetTokenRepository
        extends JpaRepository<CustomerPasswordResetToken, Long> {
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<CustomerPasswordResetToken> findByTokenHashAndUsedAtIsNullAndExpiresAtAfter(
            String tokenHash, LocalDateTime now);

    @Modifying
    @Query("""
            delete from CustomerPasswordResetToken token
            where token.customer.id = :customerId and token.usedAt is null
            """)
    int deleteUnusedByCustomerId(@Param("customerId") Long customerId);

    @Modifying
    @Transactional
    @Query(value = """
            DELETE FROM customer_password_reset_tokens
            WHERE expires_at <= :cutoff
            LIMIT 500
            """, nativeQuery = true)
    int deleteLongExpiredTokens(@Param("cutoff") LocalDateTime cutoff);
}
