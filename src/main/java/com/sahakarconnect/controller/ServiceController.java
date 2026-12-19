
package com.sahakarconnect.controller;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.sahakarconnect.dto.ServiceRequest;
import com.sahakarconnect.entity.Service;
import com.sahakarconnect.service.ServiceService;

@RestController
@RequestMapping("/api/services")
public class ServiceController {

    private final ServiceService serviceService;

    public ServiceController(ServiceService serviceService) {
        this.serviceService = serviceService;
    }

    // Register a new service
    @PostMapping
    public ResponseEntity<?> createService(
            @RequestBody ServiceRequest request) {

        try {
            Service service = serviceService.createService(request);

            Map<String, Object> response = new LinkedHashMap<>();
            response.put("message", "Service registered successfully.");
            response.put("service", convertToResponse(service));

            return ResponseEntity.status(HttpStatus.CREATED).body(response);

        } catch (IllegalArgumentException ex) {
            return errorResponse(HttpStatus.BAD_REQUEST, ex.getMessage());
        }
    }

    // Get all services
    @GetMapping
    public ResponseEntity<?> getAllServices() {
        List<Map<String, Object>> services =
                serviceService.getAllServices()
                        .stream()
                        .map(this::convertToResponse)
                        .collect(Collectors.toList());

        return ResponseEntity.ok(services);
    }

    // Get only active services
    @GetMapping("/active")
    public ResponseEntity<?> getActiveServices() {
        List<Map<String, Object>> services =
                serviceService.getActiveServices()
                        .stream()
                        .map(this::convertToResponse)
                        .collect(Collectors.toList());

        return ResponseEntity.ok(services);
    }

    // Activate or deactivate a service
    @PatchMapping("/{id}/status")
    public ResponseEntity<?> updateServiceStatus(
            @PathVariable Long id,
            @RequestParam String status) {

        try {
            Service service =
                    serviceService.updateServiceStatus(id, status);

            Map<String, Object> response = new LinkedHashMap<>();
            response.put("message", "Service status updated successfully.");
            response.put("service", convertToResponse(service));

            return ResponseEntity.ok(response);

        } catch (IllegalArgumentException ex) {
            return errorResponse(HttpStatus.BAD_REQUEST, ex.getMessage());
        }
    }

    // Delete a service
    @DeleteMapping("/{id}")
    public ResponseEntity<?> deleteService(@PathVariable Long id) {

        try {
            serviceService.deleteService(id);

            Map<String, String> response = new LinkedHashMap<>();
            response.put("message", "Service deleted successfully.");

            return ResponseEntity.ok(response);

        } catch (IllegalArgumentException ex) {
            return errorResponse(HttpStatus.NOT_FOUND, ex.getMessage());
        }
    }

    // Convert entity to a safe response without exposing JPA relationships
    private Map<String, Object> convertToResponse(Service service) {

        Map<String, Object> response = new LinkedHashMap<>();

        response.put("id", service.getId());
        response.put("serviceName", service.getServiceName());
        response.put("description", service.getDescription());
        response.put("category", service.getCategory());
        response.put("price", service.getPrice());
        response.put("status", service.getStatus());
        response.put("createdAt", service.getCreatedAt());

        if (service.getWorker() != null) {
            response.put("workerId", service.getWorker().getId());
            response.put("workerName", service.getWorker().getFullName());

            if (service.getWorker().getSociety() != null) {
                response.put(
                        "societyId",
                        service.getWorker().getSociety().getId()
                );

                response.put(
                        "societyName",
                        service.getWorker().getSociety().getSocietyName()
                );
            }
        }

        return response;
    }

    private ResponseEntity<Map<String, String>> errorResponse(
            HttpStatus status, String message) {

        Map<String, String> error = new LinkedHashMap<>();
        error.put("message", message);

        return ResponseEntity.status(status).body(error);
    }
}
