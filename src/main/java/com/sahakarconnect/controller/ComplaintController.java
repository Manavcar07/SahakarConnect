
package com.sahakarconnect.controller;

import java.util.LinkedHashMap;
import java.util.Map;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.sahakarconnect.dto.ComplaintRequest;
import com.sahakarconnect.entity.ComplaintStatus;
import com.sahakarconnect.entity.User;
import com.sahakarconnect.repository.UserRepository;
import com.sahakarconnect.service.ComplaintService;

@RestController
@RequestMapping("/api/complaints")
public class ComplaintController {

    private final ComplaintService complaintService;
    private final UserRepository userRepository;

    public ComplaintController(
            ComplaintService complaintService,
            UserRepository userRepository) {

        this.complaintService = complaintService;
        this.userRepository = userRepository;
    }

    // =========================================
    // CUSTOMER: CREATE COMPLAINT
    // =========================================

    @PostMapping
    public ResponseEntity<?> createComplaint(
            @RequestBody ComplaintRequest request,
            Authentication authentication) {

        try {
            User user = getAuthenticatedUser(authentication);

            return ResponseEntity.status(HttpStatus.CREATED)
                    .body(
                            complaintService.createComplaint(
                                    request,
                                    user.getId()
                            )
                    );

        } catch (IllegalArgumentException ex) {
            return errorResponse(
                    HttpStatus.BAD_REQUEST,
                    ex.getMessage()
            );
        }
    }

    // =========================================
    // CUSTOMER: VIEW OWN COMPLAINTS
    // =========================================

    @GetMapping("/my")
    public ResponseEntity<?> getMyComplaints(
            Authentication authentication) {

        try {
            User user = getAuthenticatedUser(authentication);

            return ResponseEntity.ok(
                    complaintService.getCustomerComplaints(
                            user.getId()
                    )
            );

        } catch (IllegalArgumentException ex) {
            return errorResponse(
                    HttpStatus.UNAUTHORIZED,
                    ex.getMessage()
            );
        }
    }

    // =========================================
    // FEDERATION ADMIN: VIEW ALL COMPLAINTS
    // =========================================

    @GetMapping("/admin/all")
    public ResponseEntity<?> getAllComplaints(
            Authentication authentication) {

        if (!isFederationAdmin(authentication)) {
            return errorResponse(
                    HttpStatus.FORBIDDEN,
                    "Only Federation Admin can view all complaints."
            );
        }

        return ResponseEntity.ok(
                complaintService.getAllComplaints()
        );
    }

    // =========================================
    // FEDERATION ADMIN: UPDATE COMPLAINT STATUS
    // =========================================

    @PatchMapping("/admin/{id}/status")
    public ResponseEntity<?> updateStatus(
            @PathVariable Long id,
            @RequestParam String status,
            @RequestParam(required = false) String remarks,
            Authentication authentication) {

        if (!isFederationAdmin(authentication)) {
            return errorResponse(
                    HttpStatus.FORBIDDEN,
                    "Only Federation Admin can update complaint status."
            );
        }

        try {
            ComplaintStatus newStatus =
                    ComplaintStatus.valueOf(
                            status.trim().toUpperCase()
                    );

            return ResponseEntity.ok(
                    complaintService.updateComplaintStatus(
                            id,
                            newStatus,
                            remarks
                    )
            );

        } catch (IllegalArgumentException ex) {
            return errorResponse(
                    HttpStatus.BAD_REQUEST,
                    "Invalid complaint status: " + status
            );
        }
    }

    // =========================================
    // AUTHENTICATED USER
    // =========================================

    private User getAuthenticatedUser(
            Authentication authentication) {

        if (authentication == null
                || !authentication.isAuthenticated()
                || "anonymousUser".equals(authentication.getPrincipal())) {

            throw new IllegalArgumentException(
                    "User authentication required."
            );
        }

        User user = userRepository.findByEmail(
                authentication.getName()
        );

        if (user == null) {
            throw new IllegalArgumentException(
                    "Authenticated user not found."
            );
        }

        return user;
    }

    // =========================================
    // FEDERATION ADMIN ROLE CHECK
    // =========================================

    private boolean isFederationAdmin(
            Authentication authentication) {

        return authentication != null
                && authentication.isAuthenticated()
                && authentication.getAuthorities()
                        .stream()
                        .anyMatch(authority ->
                                "ROLE_FEDERATION_ADMIN".equals(
                                        authority.getAuthority()
                                )
                        );
    }

    // =========================================
    // ERROR RESPONSE
    // =========================================

    private ResponseEntity<Map<String, String>> errorResponse(
            HttpStatus status,
            String message) {

        Map<String, String> error = new LinkedHashMap<>();
        error.put("message", message);

        return ResponseEntity.status(status).body(error);
    }
}
