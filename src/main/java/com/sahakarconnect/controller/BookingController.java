
package com.sahakarconnect.controller;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.sahakarconnect.dto.BookingRequest;
import com.sahakarconnect.entity.Booking;
import com.sahakarconnect.service.BookingService;

@RestController
@RequestMapping("/api/bookings")
@CrossOrigin(origins = "http://localhost:5173")
public class BookingController {

    private final BookingService bookingService;

    public BookingController(BookingService bookingService) {
        this.bookingService = bookingService;
    }

    // CUSTOMER: CREATE BOOKING
    @PostMapping
    @Transactional
    public ResponseEntity<?> createBooking(
            @RequestBody BookingRequest request,
            Authentication authentication) {

        Booking booking = bookingService.createBooking(
                request,
                authentication.getName()
        );

        return ResponseEntity.ok(
                createResponse(booking, "Booking created successfully")
        );
    }

    // ADMIN: GET ALL BOOKINGS
    @GetMapping
    @Transactional(readOnly = true)
    public ResponseEntity<?> getAllBookings(
            Authentication authentication) {

        List<Booking> bookings = bookingService.getAllBookings(
                authentication.getName()
        );

        return ResponseEntity.ok(toResponseList(bookings));
    }

    // CUSTOMER: GET OWN BOOKINGS
    @GetMapping("/customer/{customerId}")
    @Transactional(readOnly = true)
    public ResponseEntity<?> getCustomerBookings(
            @PathVariable Long customerId,
            Authentication authentication) {

        List<Booking> bookings = bookingService.getCustomerBookings(
                customerId,
                authentication.getName()
        );

        return ResponseEntity.ok(toResponseList(bookings));
    }

    // WORKER: GET OWN BOOKINGS USING AUTHENTICATED ACCOUNT
    @GetMapping("/worker/me")
    @Transactional(readOnly = true)
    public ResponseEntity<?> getMyWorkerBookings(
            Authentication authentication) {

        List<Booking> bookings = bookingService.getMyWorkerBookings(
                authentication.getName()
        );

        return ResponseEntity.ok(toResponseList(bookings));
    }

    // WORKER: COMPATIBILITY ENDPOINT
    // BookingService verifies that workerId belongs to this account.
    @GetMapping("/worker/{workerId}")
    @Transactional(readOnly = true)
    public ResponseEntity<?> getWorkerBookings(
            @PathVariable Long workerId,
            Authentication authentication) {

        List<Booking> bookings = bookingService.getWorkerBookings(
                workerId,
                authentication.getName()
        );

        return ResponseEntity.ok(toResponseList(bookings));
    }

    // WORKER: UPDATE OWN BOOKING STATUS
    @PatchMapping("/{bookingId}/status")
    @Transactional
    public ResponseEntity<?> updateBookingStatus(
            @PathVariable Long bookingId,
            @RequestParam String status,
            Authentication authentication) {

        Booking booking = bookingService.updateWorkerBookingStatus(
                bookingId,
                status,
                authentication.getName()
        );

        return ResponseEntity.ok(
                createResponse(
                        booking,
                        "Booking status updated successfully"
                )
        );
    }

    // RESPONSE LIST MAPPER
    private List<Map<String, Object>> toResponseList(
            List<Booking> bookings) {

        return bookings.stream()
                .map(this::toResponse)
                .collect(Collectors.toList());
    }

    // RESPONSE WITH MESSAGE
    private Map<String, Object> createResponse(
            Booking booking,
            String message) {

        Map<String, Object> response = toResponse(booking);
        response.put("message", message);

        return response;
    }

    // BOOKING RESPONSE MAPPER
    private Map<String, Object> toResponse(Booking booking) {

        Map<String, Object> response = new LinkedHashMap<>();

        response.put("id", booking.getId());
        response.put("customerId", booking.getCustomerId());

        if (booking.getService() != null) {
            response.put("serviceId", booking.getService().getId());
            response.put(
                    "serviceName",
                    booking.getService().getServiceName()
            );
        } else {
            response.put("serviceId", null);
            response.put("serviceName", null);
        }

        if (booking.getWorker() != null) {
            response.put("workerId", booking.getWorker().getId());
            response.put(
                    "workerName",
                    booking.getWorker().getFullName()
            );

            if (booking.getWorker().getSociety() != null) {
                response.put(
                        "societyName",
                        booking.getWorker().getSociety().getSocietyName()
                );
            } else {
                response.put("societyName", null);
            }
        } else {
            response.put("workerId", null);
            response.put("workerName", null);
            response.put("societyName", null);
        }

        response.put("serviceAddress", booking.getServiceAddress());
        response.put("customerNotes", booking.getCustomerNotes());
        response.put("price", booking.getPrice());
        response.put("scheduledAt", booking.getScheduledAt());
        response.put("status", booking.getStatus());
        response.put("createdAt", booking.getCreatedAt());
        response.put("updatedAt", booking.getUpdatedAt());

        return response;
    }
}
