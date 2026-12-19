
package com.sahakarconnect.service;

import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.stream.Collectors;

import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.sahakarconnect.dto.WorkerRegistrationRequest;
import com.sahakarconnect.entity.Role;
import com.sahakarconnect.entity.Society;
import com.sahakarconnect.entity.User;
import com.sahakarconnect.entity.Worker;
import com.sahakarconnect.entity.WorkerAvailability;
import com.sahakarconnect.entity.WorkerStatus;
import com.sahakarconnect.repository.SocietyRepository;
import com.sahakarconnect.repository.UserRepository;
import com.sahakarconnect.repository.WorkerRepository;

@Service
public class WorkerService {

    private final WorkerRepository workerRepository;
    private final SocietyRepository societyRepository;
    private final UserRepository userRepository;

    public WorkerService(
            WorkerRepository workerRepository,
            SocietyRepository societyRepository,
            UserRepository userRepository) {

        this.workerRepository = workerRepository;
        this.societyRepository = societyRepository;
        this.userRepository = userRepository;
    }

    // Register worker.
    // Society Admin: own society only.
    // Federation Admin: any society.
    @Transactional
    public Worker registerWorker(WorkerRegistrationRequest request) {

        requireAuthority(
                "ROLE_SOCIETY_ADMIN",
                "SOCIETY_ADMIN",
                "ROLE_FEDERATION_ADMIN",
                "FEDERATION_ADMIN",
                "ROLE_ADMIN",
                "ADMIN"
        );

        if (request == null) {
            throw new IllegalArgumentException(
                    "Worker details are required."
            );
        }

        if (isBlank(request.getFullName())
                || isBlank(request.getEmail())
                || isBlank(request.getMobileNumber())
                || isBlank(request.getAddress())
                || isBlank(request.getSkillCategory())) {

            throw new IllegalArgumentException(
                    "Name, email, mobile number, address and skill category are required."
            );
        }

        if (request.getSocietyId() == null) {
            throw new IllegalArgumentException(
                    "Society ID is required."
            );
        }

        String email = request.getEmail()
                .trim()
                .toLowerCase(Locale.ROOT);

        if (workerRepository.existsByEmail(email)) {
            throw new IllegalArgumentException(
                    "A worker with this email already exists."
            );
        }

        Authentication authentication = getAuthentication();

        String currentEmail = authentication.getName();

        User currentUser = userRepository.findByEmail(currentEmail);

        if (currentUser == null) {
            throw new SecurityException(
                    "Authenticated user account not found."
            );
        }

        boolean federationAdmin = hasAnyAuthority(
                "ROLE_FEDERATION_ADMIN",
                "FEDERATION_ADMIN",
                "ROLE_ADMIN",
                "ADMIN"
        );

        Society society;

        if (federationAdmin) {

            society = societyRepository.findById(request.getSocietyId())
                    .orElseThrow(() ->
                            new IllegalArgumentException(
                                    "Society not found."
                            )
                    );

        } else {

            society = societyRepository.findByIdAndCreatedBy_Id(
                    request.getSocietyId(),
                    currentUser.getId()
            ).orElseThrow(() ->
                    new SecurityException(
                            "You can register workers only for your own society."
                    )
            );
        }

        Worker worker = new Worker();

        worker.setFullName(request.getFullName().trim());
        worker.setEmail(email);
        worker.setMobileNumber(request.getMobileNumber().trim());
        worker.setAddress(request.getAddress().trim());
        worker.setSkillCategory(request.getSkillCategory().trim());
        worker.setAdditionalSkills(request.getAdditionalSkills());
        worker.setExperienceYears(request.getExperienceYears());
        worker.setCertificationDetails(
                request.getCertificationDetails()
        );

        worker.setSociety(society);

        // Federation Admin must complete verification.
        worker.setVerificationStatus(WorkerStatus.PENDING);
        worker.setAvailability(WorkerAvailability.OFFLINE);

        // Do not link the society admin account to the worker profile.
        // Worker account will be linked during worker's own login.

        return workerRepository.save(worker);
    }

    // Get logged-in worker's own profile.
    // Automatically links an existing unlinked profile by matching email.
    @Transactional
    public Worker getMyWorkerProfile(String email) {

        if (isBlank(email)) {
            throw new SecurityException(
                    "Authentication is required."
            );
        }

        String normalizedEmail = email.trim();

        User user = userRepository.findByEmail(normalizedEmail);

        if (user == null) {
            throw new SecurityException(
                    "User account not found."
            );
        }

        if (user.getRole() != Role.WORKER) {
            throw new SecurityException(
                    "This account is not registered as a worker."
            );
        }

        Worker worker = workerRepository
                .findByEmailIgnoreCase(normalizedEmail)
                .orElseThrow(() ->
                        new IllegalArgumentException(
                                "No worker profile found for this account."
                        )
                );

        if (worker.getUser() != null
                && !worker.getUser().getId().equals(user.getId())) {

            throw new SecurityException(
                    "This worker profile is already linked to another account."
            );
        }

        if (worker.getUser() == null) {
            worker.setUser(user);
            worker = workerRepository.save(worker);
        }

        return worker;
    }

    // Get workers of a particular society.
    @Transactional(readOnly = true)
    public List<Worker> getWorkersBySociety(
            Long societyId,
            String email) {

        if (societyId == null) {
            throw new IllegalArgumentException(
                    "Society ID is required."
            );
        }

        if (isBlank(email)) {
            throw new SecurityException(
                    "Authentication is required."
            );
        }

        requireAuthority(
                "ROLE_SOCIETY_ADMIN",
                "SOCIETY_ADMIN",
                "ROLE_FEDERATION_ADMIN",
                "FEDERATION_ADMIN",
                "ROLE_ADMIN",
                "ADMIN"
        );

        Authentication authentication = getAuthentication();

        if (!email.equalsIgnoreCase(authentication.getName())) {
            throw new SecurityException(
                    "Invalid authenticated user."
            );
        }

        boolean federationAdmin = hasAnyAuthority(
                "ROLE_FEDERATION_ADMIN",
                "FEDERATION_ADMIN",
                "ROLE_ADMIN",
                "ADMIN"
        );

        if (federationAdmin) {

            if (!societyRepository.existsById(societyId)) {
                throw new IllegalArgumentException(
                        "Society not found."
                );
            }

            return workerRepository.findBySociety_Id(societyId);
        }

        User currentUser = userRepository.findByEmail(email);

        if (currentUser == null) {
            throw new SecurityException(
                    "User account not found."
            );
        }

        if (societyRepository.findByIdAndCreatedBy_Id(
                societyId,
                currentUser.getId()
        ).isEmpty()) {

            throw new SecurityException(
                    "You cannot access another society's workers."
            );
        }

        return workerRepository.findBySociety_Id(societyId);
    }

    // Management listing:
    // Federation Admin gets all workers.
    // Society Admin gets workers from their own societies.
    @Transactional(readOnly = true)
    public List<Worker> getWorkersForManagement(String email) {

        if (isBlank(email)) {
            throw new SecurityException(
                    "Authentication is required."
            );
        }

        requireAuthority(
                "ROLE_SOCIETY_ADMIN",
                "SOCIETY_ADMIN",
                "ROLE_FEDERATION_ADMIN",
                "FEDERATION_ADMIN",
                "ROLE_ADMIN",
                "ADMIN"
        );

        Authentication authentication = getAuthentication();

        if (!email.equalsIgnoreCase(authentication.getName())) {
            throw new SecurityException(
                    "Invalid authenticated user."
            );
        }

        if (hasAnyAuthority(
                "ROLE_FEDERATION_ADMIN",
                "FEDERATION_ADMIN",
                "ROLE_ADMIN",
                "ADMIN"
        )) {
            return workerRepository.findAll();
        }

        User currentUser = userRepository.findByEmail(email);

        if (currentUser == null) {
            throw new SecurityException(
                    "User account not found."
            );
        }

        return workerRepository.findBySociety_CreatedBy_Id(
                currentUser.getId()
        );
    }

    // Approve or reject worker.
    // Only Federation Admin and legacy Admin.
    @Transactional
    public Worker updateVerificationStatus(
            Long workerId,
            String status,
            String email) {

        if (workerId == null) {
            throw new IllegalArgumentException(
                    "Worker ID is required."
            );
        }

        if (isBlank(email)) {
            throw new SecurityException(
                    "Authentication is required."
            );
        }

        Authentication authentication = getAuthentication();

        if (!email.equalsIgnoreCase(authentication.getName())) {
            throw new SecurityException(
                    "Invalid authenticated user."
            );
        }

        requireAuthority(
                "ROLE_FEDERATION_ADMIN",
                "FEDERATION_ADMIN",
                "ROLE_ADMIN",
                "ADMIN"
        );

        if (isBlank(status)) {
            throw new IllegalArgumentException(
                    "Verification status is required."
            );
        }

        WorkerStatus workerStatus;

        try {
            workerStatus = WorkerStatus.valueOf(
                    status.trim().toUpperCase(Locale.ROOT)
            );

        } catch (IllegalArgumentException ex) {

            throw new IllegalArgumentException(
                    "Status must be APPROVED or REJECTED."
            );
        }

        if (workerStatus != WorkerStatus.APPROVED
                && workerStatus != WorkerStatus.REJECTED) {

            throw new IllegalArgumentException(
                    "Status must be APPROVED or REJECTED."
            );
        }

        Worker worker = workerRepository.findById(workerId)
                .orElseThrow(() ->
                        new IllegalArgumentException(
                                "Worker not found."
                        )
                );

        worker.setVerificationStatus(workerStatus);

        return workerRepository.save(worker);
    }

    // Available verification status names.
    public List<String> getStatusNames() {

        return Arrays.stream(WorkerStatus.values())
                .map(Enum::name)
                .collect(Collectors.toList());
    }

    private Authentication getAuthentication() {

        Authentication authentication =
                SecurityContextHolder.getContext().getAuthentication();

        if (authentication == null
                || !authentication.isAuthenticated()
                || authentication.getName() == null
                || "anonymousUser".equals(authentication.getName())) {

            throw new SecurityException(
                    "Authentication is required."
            );
        }

        return authentication;
    }

    private boolean hasAnyAuthority(String... allowedAuthorities) {

        Authentication authentication = getAuthentication();

        return authentication.getAuthorities()
                .stream()
                .map(GrantedAuthority::getAuthority)
                .anyMatch(authority ->
                        Arrays.asList(allowedAuthorities)
                                .contains(authority)
                );
    }

    private void requireAuthority(String... allowedAuthorities) {

        if (!hasAnyAuthority(allowedAuthorities)) {
            throw new SecurityException(
                    "You do not have permission to perform this action."
            );
        }
    }

    private boolean isBlank(String value) {
        return value == null || value.trim().isEmpty();
    }
}
