
package com.sahakarconnect.service;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.sahakarconnect.dto.ReviewRequest;
import com.sahakarconnect.entity.Booking;
import com.sahakarconnect.entity.Review;
import com.sahakarconnect.repository.BookingRepository;
import com.sahakarconnect.repository.ReviewRepository;

@Service
public class ReviewService {

    private final ReviewRepository reviewRepository;
    private final BookingRepository bookingRepository;

    public ReviewService(
            ReviewRepository reviewRepository,
            BookingRepository bookingRepository) {

        this.reviewRepository = reviewRepository;
        this.bookingRepository = bookingRepository;
    }

    // =========================================
    // CUSTOMER: CREATE REVIEW
    // =========================================

    @Transactional
    public Map<String, Object> createReview(ReviewRequest request) {

        if (request.getBookingId() == null) {
            throw new IllegalArgumentException(
                    "Booking ID is required."
            );
        }

        if (request.getCustomerId() == null) {
            throw new IllegalArgumentException(
                    "Customer ID is required."
            );
        }

        if (request.getRating() < 1 || request.getRating() > 5) {
            throw new IllegalArgumentException(
                    "Rating must be between 1 and 5."
            );
        }

        Booking booking = bookingRepository
                .findById(request.getBookingId())
                .orElseThrow(() ->
                        new IllegalArgumentException(
                                "Booking not found."
                        )
                );

        if (!booking.getCustomerId().equals(request.getCustomerId())) {
            throw new IllegalArgumentException(
                    "You cannot review another customer's booking."
            );
        }

        if (booking.getStatus() == null
                || !"COMPLETED".equalsIgnoreCase(
                        booking.getStatus().toString()
                )) {

            throw new IllegalArgumentException(
                    "Only completed bookings can be reviewed."
            );
        }

        if (reviewRepository.existsByBooking_Id(
                request.getBookingId())) {

            throw new IllegalArgumentException(
                    "Review already exists for this booking."
            );
        }

        Review review = new Review();

        review.setBooking(booking);
        review.setCustomerId(request.getCustomerId());
        review.setWorker(booking.getWorker());
        review.setRating(request.getRating());
        review.setComment(request.getComment());

        Review savedReview = reviewRepository.save(review);

        return toResponse(savedReview);
    }

    // =========================================
    // FEDERATION ADMIN: GET ALL REVIEWS
    // =========================================

    @Transactional(readOnly = true)
    public List<Map<String, Object>> getAllReviews() {

        return reviewRepository
                .findAll(
                        Sort.by(
                                Sort.Direction.DESC,
                                "createdAt"
                        )
                )
                .stream()
                .map(this::toResponse)
                .toList();
    }

    // =========================================
    // WORKER: GET WORKER REVIEWS
    // =========================================

    @Transactional(readOnly = true)
    public List<Map<String, Object>> getWorkerReviews(
            Long workerId) {

        return reviewRepository
                .findByWorker_IdOrderByCreatedAtDesc(workerId)
                .stream()
                .map(this::toResponse)
                .toList();
    }

    // =========================================
    // WORKER: GET WORKER RATING
    // =========================================

    @Transactional(readOnly = true)
    public Map<String, Object> getWorkerRating(Long workerId) {

        Double averageRating =
                reviewRepository.getAverageRating(workerId);

        long totalReviews =
                reviewRepository.countByWorker_Id(workerId);

        Map<String, Object> response = new LinkedHashMap<>();

        response.put(
                "averageRating",
                averageRating == null ? 0.0 : averageRating
        );

        response.put("totalReviews", totalReviews);

        return response;
    }

    // =========================================
    // REVIEW RESPONSE
    // =========================================

    private Map<String, Object> toResponse(Review review) {

        Map<String, Object> response = new LinkedHashMap<>();

        response.put("id", review.getId());

        response.put(
                "bookingId",
                review.getBooking() != null
                        ? review.getBooking().getId()
                        : null
        );

        response.put("customerId", review.getCustomerId());

        response.put(
                "workerId",
                review.getWorker() != null
                        ? review.getWorker().getId()
                        : null
        );

        response.put(
                "workerName",
                review.getWorker() != null
                        ? review.getWorker().getFullName()
                        : null
        );

        response.put(
                "serviceName",
                review.getBooking() != null
                        && review.getBooking().getService() != null
                        ? review.getBooking().getService().getServiceName()
                        : null
        );

        response.put("rating", review.getRating());
        response.put("comment", review.getComment());
        response.put("createdAt", review.getCreatedAt());

        return response;
    }
}
