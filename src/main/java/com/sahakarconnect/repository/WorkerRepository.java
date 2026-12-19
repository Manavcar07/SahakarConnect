
package com.sahakarconnect.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.sahakarconnect.entity.Worker;
import com.sahakarconnect.entity.WorkerStatus;

@Repository
public interface WorkerRepository extends JpaRepository<Worker, Long> {

    // =========================================
    // WORKER COUNTS
    // =========================================

    long countBySociety_Id(Long societyId);

    long countByVerificationStatus(WorkerStatus status);

    long countBySociety_IdAndVerificationStatus(
            Long societyId,
            WorkerStatus status
    );

    // =========================================
    // WORKER LOOKUP
    // =========================================

    boolean existsByEmail(String email);

    Optional<Worker> findByEmail(String email);

    Optional<Worker> findByEmailIgnoreCase(String email);

    Optional<Worker> findByUser_EmailIgnoreCase(String email);

    // =========================================
    // SOCIETY-WISE WORKERS
    // =========================================

    List<Worker> findBySociety_Id(Long societyId);

    List<Worker> findBySociety_IdAndVerificationStatus(
            Long societyId,
            WorkerStatus status
    );

    List<Worker> findBySociety_CreatedBy_Id(Long userId);

    // =========================================
    // VERIFICATION STATUS
    // =========================================

    List<Worker> findByVerificationStatus(WorkerStatus status);

}
