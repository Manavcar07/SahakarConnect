
package com.sahakarconnect.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.sahakarconnect.entity.Complaint;

@Repository
public interface ComplaintRepository extends JpaRepository<Complaint, Long> {

    // Get complaints submitted by a customer
    List<Complaint> findByCustomerIdOrderByCreatedAtDesc(Long customerId);

    // Get complaints related to a worker
    List<Complaint> findByWorkerIdOrderByCreatedAtDesc(Long workerId);

    // Get all complaints in latest-first order
    List<Complaint> findAllByOrderByCreatedAtDesc();

    // Check whether a booking already has a complaint
    boolean existsByBookingId(Long bookingId);

    // Filter complaints by status
    List<Complaint> findByStatusOrderByCreatedAtDesc(
            com.sahakarconnect.entity.ComplaintStatus status);
}
