
package com.sahakarconnect.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.sahakarconnect.entity.Service;

@Repository
public interface ServiceRepository extends JpaRepository<Service, Long> {

    // Count active services offered by workers of a society
    long countByWorker_Society_IdAndStatusIgnoreCase(
        Long societyId,
        String status
    );

    // Existing methods
    List<Service> findByStatusIgnoreCase(String status);

    List<Service> findByCategoryIgnoreCase(String category);

    List<Service> findByWorker_Id(Long workerId);

    List<Service> findByWorker_IdAndStatusIgnoreCase(
        Long workerId,
        String status
    );

    List<Service> findByServiceNameContainingIgnoreCase(String serviceName);
}
