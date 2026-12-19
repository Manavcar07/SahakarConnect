
package com.sahakarconnect.controller;

import java.util.List;
import java.util.Map;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import com.sahakarconnect.dto.ReviewRequest;
import com.sahakarconnect.service.ReviewService;

@RestController
@RequestMapping("/api/reviews")
public class ReviewController {

    private final ReviewService reviewService;

    public ReviewController(ReviewService reviewService) {
        this.reviewService = reviewService;
    }

    // =========================================
    // FEDERATION ADMIN: GET ALL REVIEWS
    // =========================================

    @GetMapping
    public ResponseEntity<?> getAllReviews(
            Authentication authentication) {

        if (!isFederationAdmin(authentication)) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN)
                    .body(Map.of(
                            "message",
                            "Only Federation Admin can view all reviews."
                    ));
        }

        return ResponseEntity.ok(
                reviewService.getAllReviews()
        );
    }

    // =========================================
    // CUSTOMER: CREATE REVIEW
    // =========================================

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Map<String, Object> createReview(
            @RequestBody ReviewRequest request) {

        return reviewService.createReview(request);
    }

    // =========================================
    // WORKER: GET WORKER REVIEWS
    // =========================================

    @GetMapping("/worker/{workerId}")
    public List<Map<String, Object>> getWorkerReviews(
            @PathVariable Long workerId) {

        return reviewService.getWorkerReviews(workerId);
    }

    // =========================================
    // WORKER: GET WORKER RATING
    // =========================================

    @GetMapping("/worker/{workerId}/rating")
    public Map<String, Object> getWorkerRating(
            @PathVariable Long workerId) {

        return reviewService.getWorkerRating(workerId);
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
}
