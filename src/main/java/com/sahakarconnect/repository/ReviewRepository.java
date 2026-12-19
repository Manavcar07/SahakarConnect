
package com.sahakarconnect.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import com.sahakarconnect.entity.Review;

@Repository
public interface ReviewRepository extends JpaRepository<Review, Long> {

    boolean existsByBooking_Id(Long bookingId);

    Optional<Review> findByBooking_Id(Long bookingId);

    List<Review> findByWorker_IdOrderByCreatedAtDesc(Long workerId);

    @Query("""
        SELECT COALESCE(AVG(r.rating), 0.0)
        FROM Review r
        WHERE r.worker.id = :workerId
    """)
    Double getAverageRating(@Param("workerId") Long workerId);

    long countByWorker_Id(Long workerId);
}
