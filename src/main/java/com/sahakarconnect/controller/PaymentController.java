
package com.sahakarconnect.controller;

import java.util.Map;

import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.sahakarconnect.entity.Payment;
import com.sahakarconnect.service.PaymentService;

@RestController
@RequestMapping("/api/payments")
public class PaymentController {

    private final PaymentService paymentService;

    public PaymentController(PaymentService paymentService) {
        this.paymentService = paymentService;
    }

    // CUSTOMER: SUBMIT PAYMENT DETAILS
    @PostMapping("/bookings/{bookingId}")
    @Transactional
    public ResponseEntity<?> submitPayment(
            @PathVariable Long bookingId,
            @RequestBody Map<String, String> request,
            Authentication authentication) {

        Payment payment = paymentService.submitPayment(
                bookingId,
                request.get("paymentMethod"),
                request.get("transactionReference"),
                request.get("customerNote"),
                authentication.getName()
        );

        Map<String, Object> response =
                paymentService.toPaymentResponse(payment);

        response.put("message",
                "Payment submitted. Awaiting admin verification.");

        return ResponseEntity.ok(response);
    }

    // WORKER: GET OWN EARNINGS AND PAYMENT HISTORY
    @GetMapping("/worker/me")
    @Transactional(readOnly = true)
    public ResponseEntity<?> getMyEarnings(
            Authentication authentication) {

        return ResponseEntity.ok(
                paymentService.getMyWorkerEarnings(
                        authentication.getName()
                )
        );
    }

    // ADMIN: GET PENDING PAYMENTS
    @GetMapping("/admin/pending")
    @Transactional(readOnly = true)
    public ResponseEntity<?> getPendingPayments(
            Authentication authentication) {

        return ResponseEntity.ok(
                paymentService.getPendingPayments(
                        authentication.getName()
                )
        );
    }

    // ADMIN: VERIFY PAYMENT
    @PatchMapping("/{paymentId}/verify")
    @Transactional
    public ResponseEntity<?> verifyPayment(
            @PathVariable Long paymentId,
            @RequestBody Map<String, String> request,
            Authentication authentication) {

        Payment payment = paymentService.verifyPayment(
                paymentId,
                request.get("paymentStatus"),
                request.get("adminNote"),
                authentication.getName()
        );

        Map<String, Object> response =
                paymentService.toPaymentResponse(payment);

        response.put("message", "Payment status updated successfully.");

        return ResponseEntity.ok(response);
    }
}
