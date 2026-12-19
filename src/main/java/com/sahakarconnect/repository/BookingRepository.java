
package com.sahakarconnect.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import com.sahakarconnect.entity.Booking;

@Repository
public interface BookingRepository extends JpaRepository<Booking, Long> {

    // Society-wise booking count through the assigned worker
    long countByWorker_Society_Id(Long societyId);

    // Active bookings: pending, accepted and in progress
    @Query("""
        SELECT COUNT(b)
        FROM Booking b
        WHERE b.worker.society.id = :societyId
        AND UPPER(b.status) IN ('PENDING', 'ACCEPTED', 'IN_PROGRESS')
    """)
    long countActiveBookingsBySocietyId(
        @Param("societyId") Long societyId
    );

    // Existing methods
    List<Booking> findByCustomerId(Long customerId);

    List<Booking> findByWorker_Id(Long workerId);

    List<Booking> findByStatusIgnoreCase(String status);

    List<Booking> findByCustomerIdAndStatusIgnoreCase(
        Long customerId,
        String status
    );

    List<Booking> findByWorker_IdAndStatusIgnoreCase(
        Long workerId,
        String status
    );

    List<Booking> findByService_Id(Long serviceId);
}
