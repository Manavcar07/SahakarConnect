
package com.sahakarconnect.controller;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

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

import com.sahakarconnect.dto.WorkerRegistrationRequest;
import com.sahakarconnect.entity.Worker;
import com.sahakarconnect.entity.WorkerStatus;
import com.sahakarconnect.repository.WorkerRepository;
import com.sahakarconnect.service.WorkerService;

@RestController
@RequestMapping("/api/workers")
public class WorkerController {

    private final WorkerService workerService;
    private final WorkerRepository workerRepository;

    public WorkerController(
            WorkerService workerService,
            WorkerRepository workerRepository) {

        this.workerService = workerService;
        this.workerRepository = workerRepository;
    }

    // Register worker
    @PostMapping("/register")
    public ResponseEntity<?> registerWorker(
            @RequestBody WorkerRegistrationRequest request) {

        try {
            Worker worker = workerService.registerWorker(request);

            Map<String, Object> response = new LinkedHashMap<>();

            response.put("message",
                    "Worker registration submitted successfully.");
            response.put("workerId", worker.getId());
            response.put("fullName", worker.getFullName());
            response.put("email", worker.getEmail());
            response.put("skillCategory", worker.getSkillCategory());
            response.put("verificationStatus",
                    worker.getVerificationStatus());

            return ResponseEntity.status(HttpStatus.CREATED).body(response);

        } catch (SecurityException ex) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN)
                    .body(Map.of("message", ex.getMessage()));

        } catch (IllegalArgumentException ex) {
            return ResponseEntity.badRequest()
                    .body(Map.of("message", ex.getMessage()));
        }
    }

    // Get approved workers for customer discovery
    @GetMapping("/verified")
    public ResponseEntity<?> getVerifiedWorkers() {

        try {
            List<Map<String, Object>> workers =
                    workerRepository.findByVerificationStatus(
                            WorkerStatus.APPROVED)
                            .stream()
                            .map(this::toVerifiedWorkerResponse)
                            .collect(Collectors.toList());

            return ResponseEntity.ok(workers);

        } catch (Exception ex) {
            return ResponseEntity.status(
                    HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(Map.of(
                            "message",
                            "Unable to fetch verified workers."
                    ));
        }
    }

    // Get logged-in worker's own profile
    @GetMapping("/me")
    public ResponseEntity<?> getMyWorkerProfile(
            Authentication authentication) {

        if (authentication == null
                || !authentication.isAuthenticated()) {

            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(Map.of("message", "Please login first."));
        }

        try {
            Worker worker = workerService.getMyWorkerProfile(
                    authentication.getName()
            );

            return ResponseEntity.ok(toWorkerResponse(worker));

        } catch (SecurityException ex) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN)
                    .body(Map.of("message", ex.getMessage()));

        } catch (IllegalArgumentException ex) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body(Map.of("message", ex.getMessage()));

        } catch (Exception ex) {
            return ResponseEntity.status(
                    HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(Map.of(
                            "message",
                            "Unable to fetch worker profile."
                    ));
        }
    }

    // Get workers for management panels
    @GetMapping
    public ResponseEntity<?> getAllWorkers(
            Authentication authentication) {

        try {
            if (authentication == null
                    || !authentication.isAuthenticated()) {

                return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                        .body(Map.of("message", "Please login first."));
            }

            List<Map<String, Object>> workers =
                    workerService.getWorkersForManagement(
                            authentication.getName())
                            .stream()
                            .map(this::toWorkerResponse)
                            .collect(Collectors.toList());

            return ResponseEntity.ok(workers);

        } catch (SecurityException ex) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN)
                    .body(Map.of("message", ex.getMessage()));

        } catch (Exception ex) {
            return ResponseEntity.status(
                    HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(Map.of("message", "Unable to fetch workers."));
        }
    }

    // Approve or reject worker
    @PatchMapping("/{id}/verification")
    public ResponseEntity<?> updateVerificationStatus(
            @PathVariable Long id,
            @RequestParam String status,
            Authentication authentication) {

        try {
            if (authentication == null
                    || !authentication.isAuthenticated()) {

                return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                        .body(Map.of("message", "Please login first."));
            }

            Worker updatedWorker =
                    workerService.updateVerificationStatus(
                            id,
                            status,
                            authentication.getName()
                    );

            Map<String, Object> response = new LinkedHashMap<>();

            response.put("message",
                    "Worker verification status updated successfully.");
            response.put("workerId", updatedWorker.getId());
            response.put("fullName", updatedWorker.getFullName());
            response.put("verificationStatus",
                    updatedWorker.getVerificationStatus());

            return ResponseEntity.ok(response);

        } catch (SecurityException ex) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN)
                    .body(Map.of("message", ex.getMessage()));

        } catch (IllegalArgumentException ex) {
            return ResponseEntity.badRequest()
                    .body(Map.of("message", ex.getMessage()));
        }
    }

    // Customer response: public worker information
    private Map<String, Object> toVerifiedWorkerResponse(
            Worker worker) {

        Map<String, Object> data = new LinkedHashMap<>();

        data.put("id", worker.getId());
        data.put("fullName", worker.getFullName());
        data.put("skillCategory", worker.getSkillCategory());
        data.put("additionalSkills", worker.getAdditionalSkills());
        data.put("experienceYears", worker.getExperienceYears());
        data.put("availability", worker.getAvailability());
        data.put("verificationStatus", worker.getVerificationStatus());

        data.put("societyId",
                worker.getSociety() != null
                        ? worker.getSociety().getId()
                        : null);

        return data;
    }

    // Management and worker profile response
    private Map<String, Object> toWorkerResponse(Worker worker) {

        Map<String, Object> data = new LinkedHashMap<>();

        data.put("id", worker.getId());
        data.put("fullName", worker.getFullName());
        data.put("email", worker.getEmail());
        data.put("mobileNumber", worker.getMobileNumber());
        data.put("address", worker.getAddress());
        data.put("skillCategory", worker.getSkillCategory());
        data.put("additionalSkills", worker.getAdditionalSkills());
        data.put("experienceYears", worker.getExperienceYears());
        data.put("certificationDetails",
                worker.getCertificationDetails());
        data.put("verificationStatus",
                worker.getVerificationStatus());
        data.put("availability", worker.getAvailability());

        data.put("societyId",
                worker.getSociety() != null
                        ? worker.getSociety().getId()
                        : null);

        data.put("createdAt", worker.getCreatedAt());

        return data;
    }
}
