
package com.sahakarconnect.repository;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import com.sahakarconnect.entity.Payment;

@Repository
public interface PaymentRepository extends JpaRepository<Payment, Long> {

    // =========================================
    // CUSTOMER / BOOKING PAYMENTS
    // =========================================

    Optional<Payment> findByBooking_Id(Long bookingId);

    List<Payment> findByBooking_CustomerIdOrderByCreatedAtDesc(
            Long customerId
    );

    // =========================================
    // WORKER PAYMENTS
    // =========================================

    List<Payment> findByBooking_Worker_IdOrderByCreatedAtDesc(
            Long workerId
    );

    // =========================================
    // PAYMENT STATUS
    // =========================================

    List<Payment> findByPaymentStatusIgnoreCaseOrderByCreatedAtAsc(
            String paymentStatus
    );

    boolean existsByBooking_Id(Long bookingId);

    // =========================================
    // SOCIETY ADMIN PAYMENTS
    // =========================================

    List<Payment>
    findByBooking_Worker_Society_CreatedBy_IdOrderByCreatedAtDesc(
            Long societyAdminId
    );

    // =========================================
    // FEDERATION ADMIN - TOTAL REVENUE
    // Only PAID payments are counted.
    // =========================================

    @Query("""
        SELECT COALESCE(SUM(p.amount), 0)
        FROM Payment p
        WHERE UPPER(p.paymentStatus) = 'PAID'
    """)
    BigDecimal getTotalPaidRevenue();

    // =========================================
    // FEDERATION ADMIN - PAYMENT COUNTS
    // =========================================

    long countByPaymentStatusIgnoreCase(String paymentStatus);

    // =========================================
    // SOCIETY-WISE REVENUE
    // =========================================

    @Query("""
        SELECT COALESCE(SUM(p.amount), 0)
        FROM Payment p
        WHERE p.booking.worker.society.id = :societyId
        AND UPPER(p.paymentStatus) = 'PAID'
    """)
    BigDecimal getPaidRevenueBySocietyId(
            @Param("societyId") Long societyId
    );
}
