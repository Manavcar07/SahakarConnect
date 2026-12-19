
package com.sahakarconnect.service;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.sahakarconnect.entity.Booking;
import com.sahakarconnect.entity.Payment;
import com.sahakarconnect.entity.Role;
import com.sahakarconnect.entity.User;
import com.sahakarconnect.entity.Worker;
import com.sahakarconnect.repository.BookingRepository;
import com.sahakarconnect.repository.PaymentRepository;
import com.sahakarconnect.repository.UserRepository;
import com.sahakarconnect.repository.WorkerRepository;

@Service
@Transactional
public class PaymentService {

    private final PaymentRepository paymentRepository;
    private final BookingRepository bookingRepository;
    private final UserRepository userRepository;
    private final WorkerRepository workerRepository;

    public PaymentService(
            PaymentRepository paymentRepository,
            BookingRepository bookingRepository,
            UserRepository userRepository,
            WorkerRepository workerRepository) {

        this.paymentRepository = paymentRepository;
        this.bookingRepository = bookingRepository;
        this.userRepository = userRepository;
        this.workerRepository = workerRepository;
    }

    // CUSTOMER: SUBMIT CASH / ONLINE PAYMENT
    public Payment submitPayment(
            Long bookingId,
            String paymentMethod,
            String transactionReference,
            String customerNote,
            String email) {

        User customer = getUser(email);

        if (customer.getRole() != Role.CUSTOMER) {
            throw new SecurityException(
                    "Only customers can submit payments."
            );
        }

        if (bookingId == null) {
            throw new IllegalArgumentException("Booking ID is required.");
        }

        Booking booking = bookingRepository.findById(bookingId)
                .orElseThrow(() ->
                        new IllegalArgumentException("Booking not found.")
                );

        if (!customer.getId().equals(booking.getCustomerId())) {
            throw new SecurityException(
                    "You cannot submit payment for another customer's booking."
            );
        }

        if (!"COMPLETED".equalsIgnoreCase(booking.getStatus())) {
            throw new IllegalArgumentException(
                    "Payment can be submitted only after job completion."
            );
        }

        if (paymentRepository.existsByBooking_Id(bookingId)) {
            throw new IllegalArgumentException(
                    "A payment record already exists for this booking."
            );
        }

        String method = normalize(paymentMethod);

        if (!method.equals("CASH") && !method.equals("ONLINE")) {
            throw new IllegalArgumentException(
                    "Payment method must be CASH or ONLINE."
            );
        }

        if (method.equals("ONLINE")
                && (transactionReference == null
                || transactionReference.isBlank())) {
            throw new IllegalArgumentException(
                    "Online transaction reference is required."
            );
        }

        Payment payment = new Payment();
        payment.setBooking(booking);
        payment.setAmount(booking.getPrice());
        payment.setPaymentMethod(method);
        payment.setPaymentStatus("PENDING");
        payment.setTransactionReference(
                clean(transactionReference)
        );
        payment.setCustomerNote(clean(customerNote));

        return paymentRepository.save(payment);
    }

    // WORKER: GET OWN EARNINGS AND PAYMENT HISTORY
    @Transactional(readOnly = true)
    public Map<String, Object> getMyWorkerEarnings(String email) {

        Worker worker = getAuthenticatedWorker(email);

        List<Payment> payments =
                paymentRepository
                        .findByBooking_Worker_IdOrderByCreatedAtDesc(
                                worker.getId()
                        );

        BigDecimal paidAmount = BigDecimal.ZERO;
        BigDecimal pendingAmount = BigDecimal.ZERO;
        BigDecimal refundedAmount = BigDecimal.ZERO;

        int paidCount = 0;
        int pendingCount = 0;

        for (Payment payment : payments) {
            String status = normalize(payment.getPaymentStatus());
            BigDecimal amount = payment.getAmount();

            if ("PAID".equals(status)) {
                paidAmount = paidAmount.add(amount);
                paidCount++;
            } else if ("PENDING".equals(status)) {
                pendingAmount = pendingAmount.add(amount);
                pendingCount++;
            } else if ("REFUNDED".equals(status)) {
                refundedAmount = refundedAmount.add(amount);
            }
        }

        Map<String, Object> result = new LinkedHashMap<>();

        result.put("paidAmount", paidAmount);
        result.put("pendingAmount", pendingAmount);
        result.put("refundedAmount", refundedAmount);
        result.put("paidCount", paidCount);
        result.put("pendingCount", pendingCount);
        result.put("totalPaymentRecords", payments.size());
        result.put("payments", payments.stream()
                .map(this::toPaymentResponse)
                .toList());

        return result;
    }

    // ADMIN: GET PAYMENTS WAITING FOR VERIFICATION
    @Transactional(readOnly = true)
    public List<Map<String, Object>> getPendingPayments(String email) {

        requirePaymentAdmin(email);

        return paymentRepository
                .findByPaymentStatusIgnoreCaseOrderByCreatedAtAsc(
                        "PENDING"
                )
                .stream()
                .map(this::toPaymentResponse)
                .toList();
    }

    // ADMIN: VERIFY / UPDATE PAYMENT
    public Payment verifyPayment(
            Long paymentId,
            String newStatus,
            String adminNote,
            String email) {

        User admin = requirePaymentAdmin(email);

        if (paymentId == null) {
            throw new IllegalArgumentException("Payment ID is required.");
        }

        Payment payment = paymentRepository.findById(paymentId)
                .orElseThrow(() ->
                        new IllegalArgumentException("Payment not found.")
                );

        String currentStatus = normalize(payment.getPaymentStatus());
        String targetStatus = normalize(newStatus);

        boolean allowed =
                ("PENDING".equals(currentStatus)
                        && ("PAID".equals(targetStatus)
                        || "FAILED".equals(targetStatus)))
                || ("PAID".equals(currentStatus)
                        && "REFUNDED".equals(targetStatus));

        if (!allowed) {
            throw new IllegalArgumentException(
                    "Invalid payment status transition: "
                            + currentStatus + " to " + targetStatus
            );
        }

        payment.setPaymentStatus(targetStatus);
        payment.setAdminNote(clean(adminNote));
        payment.setVerifiedBy(admin);
        payment.setVerifiedAt(LocalDateTime.now());

        return paymentRepository.save(payment);
    }

    // SHARED RESPONSE MAPPER
    @Transactional(readOnly = true)
    public Map<String, Object> toPaymentResponse(Payment payment) {

        Booking booking = payment.getBooking();

        Map<String, Object> response = new LinkedHashMap<>();

        response.put("id", payment.getId());
        response.put("bookingId", booking.getId());
        response.put("customerId", booking.getCustomerId());
        response.put("workerId",
                booking.getWorker() == null
                        ? null : booking.getWorker().getId());

        response.put("workerName",
                booking.getWorker() == null
                        ? null : booking.getWorker().getFullName());

        response.put("serviceName",
                booking.getService() == null
                        ? null : booking.getService().getServiceName());

        response.put("bookingStatus", booking.getStatus());
        response.put("amount", payment.getAmount());
        response.put("paymentMethod", payment.getPaymentMethod());
        response.put("paymentStatus", payment.getPaymentStatus());
        response.put("transactionReference",
                payment.getTransactionReference());
        response.put("customerNote", payment.getCustomerNote());
        response.put("adminNote", payment.getAdminNote());
        response.put("verifiedAt", payment.getVerifiedAt());
        response.put("createdAt", payment.getCreatedAt());

        return response;
    }

    private User getUser(String email) {

        if (email == null || email.isBlank()) {
            throw new SecurityException("Authentication is required.");
        }

        User user = userRepository.findByEmail(email.trim());

        if (user == null) {
            throw new SecurityException("Authenticated user not found.");
        }

        return user;
    }

    private User requirePaymentAdmin(String email) {

        User user = getUser(email);

        if (user.getRole() != Role.FEDERATION_ADMIN
                && user.getRole() != Role.ADMIN) {
            throw new SecurityException(
                    "Only authorized payment administrators can verify payments."
            );
        }

        return user;
    }

    private Worker getAuthenticatedWorker(String email) {

        User user = getUser(email);

        if (user.getRole() != Role.WORKER) {
            throw new SecurityException(
                    "Only worker accounts can access worker earnings."
            );
        }

        return workerRepository.findByEmailIgnoreCase(email.trim())
                .orElseThrow(() ->
                        new IllegalArgumentException(
                                "Worker profile not found."
                        )
                );
    }

    private String normalize(String value) {

        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException("A status or method is required.");
        }

        return value.trim().toUpperCase(Locale.ROOT);
    }

    private String clean(String value) {

        return value == null || value.isBlank()
                ? null : value.trim();
    }
}
