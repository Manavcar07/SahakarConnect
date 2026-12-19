
package com.sahakarconnect.service;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Locale;

import org.springframework.transaction.annotation.Transactional;

import com.sahakarconnect.dto.BookingRequest;
import com.sahakarconnect.entity.Booking;
import com.sahakarconnect.entity.Role;
import com.sahakarconnect.entity.Service;
import com.sahakarconnect.entity.User;
import com.sahakarconnect.entity.Worker;
import com.sahakarconnect.repository.BookingRepository;
import com.sahakarconnect.repository.ServiceRepository;
import com.sahakarconnect.repository.UserRepository;
import com.sahakarconnect.repository.WorkerRepository;

@org.springframework.stereotype.Service
@Transactional
public class BookingService {

    private final BookingRepository bookingRepository;
    private final ServiceRepository serviceRepository;
    private final UserRepository userRepository;
    private final WorkerRepository workerRepository;

    public BookingService(
            BookingRepository bookingRepository,
            ServiceRepository serviceRepository,
            UserRepository userRepository,
            WorkerRepository workerRepository) {

        this.bookingRepository = bookingRepository;
        this.serviceRepository = serviceRepository;
        this.userRepository = userRepository;
        this.workerRepository = workerRepository;
    }

    // -------------------------------------------------
    // CUSTOMER: CREATE BOOKING
    // -------------------------------------------------

    public Booking createBooking(
            BookingRequest request,
            String authenticatedEmail) {

        User currentUser = getUser(authenticatedEmail);

        if (currentUser.getRole() != Role.CUSTOMER) {
            throw new SecurityException(
                    "Only customers can create bookings."
            );
        }

        if (request == null
                || request.getCustomerId() == null
                || request.getServiceId() == null
                || request.getWorkerId() == null
                || request.getScheduledAt() == null
                || request.getServiceAddress() == null
                || request.getServiceAddress().isBlank()) {

            throw new IllegalArgumentException(
                    "Required booking details are missing."
            );
        }

        // Never trust customerId supplied by the frontend.
        if (!currentUser.getId().equals(request.getCustomerId())) {
            throw new SecurityException(
                    "You cannot create a booking for another customer."
            );
        }

        if (request.getScheduledAt().isBefore(LocalDateTime.now())) {
            throw new IllegalArgumentException(
                    "Booking date and time must be in the future."
            );
        }

        Service service = serviceRepository
                .findById(request.getServiceId())
                .orElseThrow(() ->
                        new IllegalArgumentException("Service not found.")
                );

        if (!"ACTIVE".equalsIgnoreCase(
                String.valueOf(service.getStatus()))) {

            throw new IllegalArgumentException(
                    "This service is not currently available."
            );
        }

        Worker worker = service.getWorker();

        if (worker == null
                || worker.getId() == null
                || !worker.getId().equals(request.getWorkerId())) {

            throw new IllegalArgumentException(
                    "Selected worker does not belong to this service."
            );
        }

        if (!"APPROVED".equalsIgnoreCase(
                String.valueOf(worker.getVerificationStatus()))) {

            throw new SecurityException(
                    "This worker is not verified."
            );
        }

        Booking booking = new Booking();

        booking.setCustomerId(currentUser.getId());
        booking.setService(service);
        booking.setWorker(worker);
        booking.setServiceAddress(request.getServiceAddress().trim());
        booking.setCustomerNotes(request.getCustomerNotes());
        booking.setPrice(service.getPrice());
        booking.setScheduledAt(request.getScheduledAt());
        booking.setStatus("PENDING");

        return bookingRepository.save(booking);
    }

    // -------------------------------------------------
    // WORKER: GET OWN BOOKINGS
    // -------------------------------------------------

    @Transactional(readOnly = true)
    public List<Booking> getMyWorkerBookings(String email) {

        Worker worker = getAuthenticatedWorker(email);

        return bookingRepository.findByWorker_Id(worker.getId());
    }

    // -------------------------------------------------
    // WORKER: GET BOOKINGS BY ID
    // Verify requested worker belongs to logged-in user.
    // -------------------------------------------------

    @Transactional(readOnly = true)
    public List<Booking> getWorkerBookings(
            Long requestedWorkerId,
            String email) {

        Worker worker = getAuthenticatedWorker(email);

        if (requestedWorkerId == null
                || !worker.getId().equals(requestedWorkerId)) {

            throw new SecurityException(
                    "You cannot access another worker's bookings."
            );
        }

        return bookingRepository.findByWorker_Id(worker.getId());
    }

    // -------------------------------------------------
    // WORKER: UPDATE OWN BOOKING STATUS
    // -------------------------------------------------

    public Booking updateWorkerBookingStatus(
            Long bookingId,
            String newStatus,
            String email) {

        Worker worker = getAuthenticatedWorker(email);

        if (bookingId == null
                || newStatus == null
                || newStatus.isBlank()) {

            throw new IllegalArgumentException(
                    "Booking ID and status are required."
            );
        }

        Booking booking = bookingRepository
                .findById(bookingId)
                .orElseThrow(() ->
                        new IllegalArgumentException("Booking not found.")
                );

        if (booking.getWorker() == null
                || !worker.getId().equals(booking.getWorker().getId())) {

            throw new SecurityException(
                    "You cannot update another worker's booking."
            );
        }

        String currentStatus = normalize(booking.getStatus());
        String targetStatus = normalize(newStatus);

        boolean allowed = switch (currentStatus) {
            case "PENDING" ->
                    targetStatus.equals("ACCEPTED")
                    || targetStatus.equals("REJECTED");

            case "ACCEPTED" ->
                    targetStatus.equals("IN_PROGRESS");

            case "IN_PROGRESS" ->
                    targetStatus.equals("COMPLETED");

            default -> false;
        };

        if (!allowed) {
            throw new IllegalArgumentException(
                    "Invalid booking status transition: "
                            + currentStatus + " to " + targetStatus
            );
        }

        booking.setStatus(targetStatus);

        return bookingRepository.save(booking);
    }

    // -------------------------------------------------
    // ADMIN: GET ALL BOOKINGS
    // -------------------------------------------------

    @Transactional(readOnly = true)
    public List<Booking> getAllBookings(String email) {

        User user = getUser(email);

        if (user.getRole() != Role.FEDERATION_ADMIN
                && user.getRole() != Role.ADMIN) {

            throw new SecurityException(
                    "You are not authorized to view all bookings."
            );
        }

        return bookingRepository.findAll();
    }

    // -------------------------------------------------
    // CUSTOMER: GET OWN BOOKINGS
    // -------------------------------------------------

    @Transactional(readOnly = true)
    public List<Booking> getCustomerBookings(
            Long customerId,
            String email) {

        User user = getUser(email);

        if (user.getRole() != Role.CUSTOMER) {
            throw new SecurityException(
                    "Only customers can access customer bookings."
            );
        }

        if (customerId == null || !user.getId().equals(customerId)) {
            throw new SecurityException(
                    "You cannot access another customer's bookings."
            );
        }

        return bookingRepository.findByCustomerId(user.getId());
    }

    // -------------------------------------------------
    // SHARED HELPERS
    // -------------------------------------------------

    private User getUser(String email) {

        if (email == null || email.isBlank()) {
            throw new SecurityException(
                    "Authentication is required."
            );
        }

        User user = userRepository.findByEmail(email.trim());

        if (user == null) {
            throw new SecurityException(
                    "Authenticated user not found."
            );
        }

        return user;
    }

    private Worker getAuthenticatedWorker(String email) {

        User user = getUser(email);

        if (user.getRole() != Role.WORKER) {
            throw new SecurityException(
                    "Only worker accounts can access this resource."
            );
        }

        return workerRepository
                .findByEmailIgnoreCase(email.trim())
                .orElseThrow(() ->
                        new IllegalArgumentException(
                                "Worker profile not found."
                        )
                );
    }

    private String normalize(String status) {

        return status.trim()
                .toUpperCase(Locale.ROOT)
                .replace(' ', '_');
    }
}
