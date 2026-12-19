
package com.sahakarconnect.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.sahakarconnect.entity.Society;

@Repository
public interface SocietyRepository extends JpaRepository<Society, Long> {

    // =========================================
    // REGISTRATION NUMBER
    // =========================================

    boolean existsByRegistrationNumber(String registrationNumber);

    boolean existsByRegistrationNumberIgnoreCase(
            String registrationNumber
    );

    Optional<Society> findByRegistrationNumber(
            String registrationNumber
    );

    // =========================================
    // SOCIETY CREATOR
    // =========================================

    List<Society> findByCreatedBy_Id(Long userId);

    Optional<Society> findByIdAndCreatedBy_Id(
            Long id,
            Long userId
    );

    // =========================================
    // CITY-WISE SEARCH
    // =========================================

    List<Society> findByCityIgnoreCase(String city);

    long countByCityIgnoreCase(String city);

    // =========================================
    // SOCIETY NAME SEARCH
    // =========================================

    List<Society> findBySocietyNameContainingIgnoreCase(
            String societyName
    );

    // =========================================
    // SOCIETY STATUS
    // =========================================

    List<Society> findByStatus(String status);

    List<Society> findByStatusIgnoreCase(String status);

    long countByStatus(String status);

    long countByStatusIgnoreCase(String status);

}
