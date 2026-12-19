
package com.sahakarconnect.controller;

import java.util.Map;

import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.sahakarconnect.service.SocietyPaymentService;

@RestController
@RequestMapping("/api/society-admin/payments")
public class SocietyPaymentController {

    private final SocietyPaymentService societyPaymentService;

    public SocietyPaymentController(
            SocietyPaymentService societyPaymentService) {

        this.societyPaymentService = societyPaymentService;
    }

    @GetMapping("/me")
    public ResponseEntity<Map<String, Object>> getMySocietyPayments(
            Authentication authentication) {

        Map<String, Object> result =
                societyPaymentService.getSocietyPayments(
                        authentication.getName()
                );

        return ResponseEntity.ok(result);
    }
}
