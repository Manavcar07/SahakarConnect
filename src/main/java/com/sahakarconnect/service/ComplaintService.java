
package com.sahakarconnect.service;

import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.sahakarconnect.dto.ComplaintRequest;
import com.sahakarconnect.entity.Booking;
import com.sahakarconnect.entity.Complaint;
import com.sahakarconnect.entity.ComplaintStatus;
import com.sahakarconnect.repository.BookingRepository;
import com.sahakarconnect.repository.ComplaintRepository;

@Service
public class ComplaintService {

    private final ComplaintRepository complaintRepository;
    private final BookingRepository bookingRepository;
    private final NotificationService notificationService;

    public ComplaintService(
            ComplaintRepository complaintRepository,
            BookingRepository bookingRepository,
            NotificationService notificationService
    ) {
        this.complaintRepository = complaintRepository;
        this.bookingRepository = bookingRepository;
        this.notificationService = notificationService;
    }

    // Create a new complaint
    @Transactional
    public Complaint createComplaint(
            ComplaintRequest request,
            Long customerId
    ) {

        Booking booking = bookingRepository.findById(
                request.getBookingId()
        ).orElseThrow(() ->
                new RuntimeException("Booking not found")
        );

        // Verify booking ownership
        if (!booking.getCustomerId().equals(customerId)) {
            throw new RuntimeException(
                    "You are not authorized to complain about this booking"
            );
        }

        // Only completed bookings can have complaints
        if (!"COMPLETED".equalsIgnoreCase(
                String.valueOf(booking.getStatus())
        )) {
            throw new RuntimeException(
                    "Complaint can only be submitted for completed bookings"
            );
        }

        // Prevent duplicate complaints
        if (complaintRepository.existsByBookingId(
                request.getBookingId()
        )) {
            throw new RuntimeException(
                    "Complaint already exists for this booking"
            );
        }

        if (booking.getWorker() == null) {
            throw new RuntimeException(
                    "No worker is assigned to this booking"
            );
        }

        Complaint complaint = new Complaint();

        complaint.setBookingId(booking.getId());
        complaint.setCustomerId(customerId);
        complaint.setWorkerId(booking.getWorker().getId());
        complaint.setCategory(request.getCategory());
        complaint.setDescription(request.getDescription());
        complaint.setEvidenceUrl(request.getEvidenceUrl());
        complaint.setStatus(ComplaintStatus.OPEN);

        Complaint savedComplaint =
                complaintRepository.save(complaint);

        return savedComplaint;
    }

    // Get complaints submitted by a customer
    public List<Complaint> getCustomerComplaints(Long customerId) {
        return complaintRepository
                .findByCustomerIdOrderByCreatedAtDesc(customerId);
    }

    // Get complaints related to a worker
    public List<Complaint> getWorkerComplaints(Long workerId) {
        return complaintRepository
                .findByWorkerIdOrderByCreatedAtDesc(workerId);
    }

    // Get all complaints for admin
    public List<Complaint> getAllComplaints() {
        return complaintRepository
                .findAllByOrderByCreatedAtDesc();
    }

    // Update complaint status and notify customer
    @Transactional
    public Complaint updateComplaintStatus(
            Long complaintId,
            ComplaintStatus newStatus,
            String adminRemarks
    ) {

        Complaint complaint = complaintRepository
                .findById(complaintId)
                .orElseThrow(() ->
                        new RuntimeException("Complaint not found")
                );

        if (newStatus == null) {
            throw new RuntimeException(
                    "Complaint status is required"
            );
        }

        if (newStatus == ComplaintStatus.OPEN) {
            throw new RuntimeException(
                    "Complaint cannot be reset to OPEN"
            );
        }

        complaint.setStatus(newStatus);
        complaint.setAdminRemarks(adminRemarks);

        Complaint updatedComplaint =
                complaintRepository.save(complaint);

        String message = "Your complaint #" + complaintId
                + " status has been updated to "
                + newStatus.toString().replace("_", " ") + ".";

        if (adminRemarks != null &&
                !adminRemarks.trim().isEmpty()) {

            message += " Admin remarks: " + adminRemarks;
        }

        notificationService.createNotification(
                complaint.getCustomerId(),
                "Complaint Status Updated",
                message,
                "COMPLAINT"
        );

        return updatedComplaint;
    }
}
