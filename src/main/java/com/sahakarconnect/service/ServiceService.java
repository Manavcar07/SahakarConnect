
package com.sahakarconnect.service;

import java.util.List;

import org.springframework.transaction.annotation.Transactional;

import com.sahakarconnect.dto.ServiceRequest;
import com.sahakarconnect.entity.Worker;
import com.sahakarconnect.entity.WorkerStatus;
import com.sahakarconnect.repository.ServiceRepository;
import com.sahakarconnect.repository.WorkerRepository;

@org.springframework.stereotype.Service
public class ServiceService {

    private final ServiceRepository serviceRepository;
    private final WorkerRepository workerRepository;

    public ServiceService(
            ServiceRepository serviceRepository,
            WorkerRepository workerRepository) {
        this.serviceRepository = serviceRepository;
        this.workerRepository = workerRepository;
    }

    @Transactional
    public com.sahakarconnect.entity.Service createService(
            ServiceRequest request) {

        if (request.getServiceName() == null ||
                request.getServiceName().isBlank()) {
            throw new IllegalArgumentException("Service name is required.");
        }

        if (request.getCategory() == null ||
                request.getCategory().isBlank()) {
            throw new IllegalArgumentException("Service category is required.");
        }

        if (request.getPrice() == null ||
                request.getPrice().signum() < 0) {
            throw new IllegalArgumentException("Enter a valid service price.");
        }

        if (request.getWorkerId() == null) {
            throw new IllegalArgumentException("Please select a worker.");
        }

        Worker worker = workerRepository.findById(request.getWorkerId())
                .orElseThrow(() ->
                        new IllegalArgumentException("Worker not found."));

        if (worker.getVerificationStatus() != WorkerStatus.APPROVED) {
            throw new IllegalArgumentException(
                    "Only approved workers can be assigned services.");
        }

        com.sahakarconnect.entity.Service service =
                new com.sahakarconnect.entity.Service();

        service.setServiceName(request.getServiceName().trim());
        service.setDescription(request.getDescription());
        service.setCategory(request.getCategory().trim());
        service.setPrice(request.getPrice());
        service.setStatus("ACTIVE");
        service.setWorker(worker);

        return serviceRepository.save(service);
    }

    @Transactional(readOnly = true)
    public List<com.sahakarconnect.entity.Service> getAllServices() {
        return serviceRepository.findAll();
    }

    @Transactional(readOnly = true)
    public List<com.sahakarconnect.entity.Service> getActiveServices() {
        return serviceRepository.findByStatusIgnoreCase("ACTIVE");
    }

    @Transactional
    public com.sahakarconnect.entity.Service updateServiceStatus(
            Long id, String status) {

        if (status == null ||
                (!status.equalsIgnoreCase("ACTIVE") &&
                 !status.equalsIgnoreCase("INACTIVE"))) {
            throw new IllegalArgumentException(
                    "Status must be ACTIVE or INACTIVE.");
        }

        com.sahakarconnect.entity.Service service =
                serviceRepository.findById(id)
                        .orElseThrow(() ->
                                new IllegalArgumentException("Service not found."));

        service.setStatus(status.toUpperCase());

        return serviceRepository.save(service);
    }

    @Transactional
    public void deleteService(Long id) {

        com.sahakarconnect.entity.Service service =
                serviceRepository.findById(id)
                        .orElseThrow(() ->
                                new IllegalArgumentException("Service not found."));

        serviceRepository.delete(service);
    }
}
