
package com.sahakarconnect.service;

import java.math.BigDecimal;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.sahakarconnect.entity.Payment;
import com.sahakarconnect.entity.Role;
import com.sahakarconnect.entity.User;
import com.sahakarconnect.repository.PaymentRepository;
import com.sahakarconnect.repository.UserRepository;

@Service
@Transactional(readOnly = true)
public class SocietyPaymentService {

    private final PaymentRepository paymentRepository;
    private final UserRepository userRepository;

    public SocietyPaymentService(
            PaymentRepository paymentRepository,
            UserRepository userRepository) {

        this.paymentRepository = paymentRepository;
        this.userRepository = userRepository;
    }

    public Map<String, Object> getSocietyPayments(String email) {

        if (email == null || email.isBlank()) {
            throw new SecurityException("Authentication is required.");
        }

        User admin = userRepository.findByEmail(email.trim());

        if (admin == null) {
            throw new SecurityException("Authenticated user not found.");
        }

        if (admin.getRole() != Role.SOCIETY_ADMIN) {
            throw new SecurityException(
                    "Only Society Admin can access society payments."
            );
        }

        List<Payment> payments =
                paymentRepository
                    .findByBooking_Worker_Society_CreatedBy_IdOrderByCreatedAtDesc(
                            admin.getId()
                    );

        BigDecimal totalAmount = BigDecimal.ZERO;
        BigDecimal paidAmount = BigDecimal.ZERO;
        BigDecimal pendingAmount = BigDecimal.ZERO;
        BigDecimal failedAmount = BigDecimal.ZERO;
        BigDecimal refundedAmount = BigDecimal.ZERO;

        int paidCount = 0;
        int pendingCount = 0;
        int failedCount = 0;
        int refundedCount = 0;

        for (Payment payment : payments) {

            BigDecimal amount = payment.getAmount() == null
                    ? BigDecimal.ZERO
                    : payment.getAmount();

            String status = payment.getPaymentStatus() == null
                    ? ""
                    : payment.getPaymentStatus()
                            .trim()
                            .toUpperCase(Locale.ROOT);

            totalAmount = totalAmount.add(amount);

            switch (status) {
                case "PAID":
                    paidAmount = paidAmount.add(amount);
                    paidCount++;
                    break;

                case "PENDING":
                    pendingAmount = pendingAmount.add(amount);
                    pendingCount++;
                    break;

                case "FAILED":
                    failedAmount = failedAmount.add(amount);
                    failedCount++;
                    break;

                case "REFUNDED":
                    refundedAmount = refundedAmount.add(amount);
                    refundedCount++;
                    break;

                default:
                    break;
            }
        }

        Map<String, Object> stats = new LinkedHashMap<>();

        stats.put("totalPayments", payments.size());
        stats.put("totalAmount", totalAmount);
        stats.put("paidAmount", paidAmount);
        stats.put("pendingAmount", pendingAmount);
        stats.put("failedAmount", failedAmount);
        stats.put("refundedAmount", refundedAmount);
        stats.put("paidCount", paidCount);
        stats.put("pendingCount", pendingCount);
        stats.put("failedCount", failedCount);
        stats.put("refundedCount", refundedCount);

        List<Map<String, Object>> paymentList = payments.stream()
                .map(this::toResponse)
                .toList();

        Map<String, Object> result = new LinkedHashMap<>();

        result.put("statistics", stats);
        result.put("payments", paymentList);

        return result;
    }

    private Map<String, Object> toResponse(Payment payment) {

        var booking = payment.getBooking();

        Map<String, Object> item = new LinkedHashMap<>();

        item.put("id", payment.getId());
        item.put("bookingId", booking.getId());
        item.put("customerId", booking.getCustomerId());

        item.put("workerId",
                booking.getWorker() == null
                        ? null
                        : booking.getWorker().getId());

        item.put("workerName",
                booking.getWorker() == null
                        ? "Not assigned"
                        : booking.getWorker().getFullName());

        item.put("serviceName",
                booking.getService() == null
                        ? "Service"
                        : booking.getService().getServiceName());

        item.put("bookingStatus", booking.getStatus());
        item.put("amount", payment.getAmount());
        item.put("paymentMethod", payment.getPaymentMethod());
        item.put("paymentStatus", payment.getPaymentStatus());
        item.put("transactionReference",
                payment.getTransactionReference());
        item.put("customerNote", payment.getCustomerNote());
        item.put("adminNote", payment.getAdminNote());
        item.put("verifiedAt", payment.getVerifiedAt());
        item.put("createdAt", payment.getCreatedAt());
        item.put("updatedAt", payment.getUpdatedAt());

        return item;
    }
}
