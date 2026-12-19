
package com.sahakarconnect.service;

import java.math.BigDecimal;
import java.util.Collections;
import java.util.List;

import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.sahakarconnect.entity.Role;
import com.sahakarconnect.entity.Society;
import com.sahakarconnect.entity.User;
import com.sahakarconnect.repository.SocietyRepository;
import com.sahakarconnect.repository.UserRepository;

@Service
public class SocietyService {

    private final SocietyRepository societyRepository;
    private final UserRepository userRepository;

    public SocietyService(
            SocietyRepository societyRepository,
            UserRepository userRepository) {

        this.societyRepository = societyRepository;
        this.userRepository = userRepository;
    }

    // =========================================
    // GET LOGGED-IN USER
    // =========================================

    private User getUser(String email) {

        if (email == null || email.trim().isEmpty()) {
            throw new AccessDeniedException(
                    "Authentication is required."
            );
        }

        User user = userRepository.findByEmailIgnoreCase(
                email.trim()
        ).orElse(null);

        if (user == null) {
            throw new IllegalArgumentException(
                    "User not found."
            );
        }

        if (user.getRole() == null) {
            throw new AccessDeniedException(
                    "User role is not configured."
            );
        }

        if (user.getAccountStatus()
                != User.AccountStatus.ACTIVE) {

            throw new AccessDeniedException(
                    "Your account is not active."
            );
        }

        return user;
    }

    // =========================================
    // ROLE CHECKS
    // =========================================

    private boolean isFederationAdmin(User user) {

        return user.getRole() == Role.FEDERATION_ADMIN;
    }

    private boolean isSocietyAdmin(User user) {

        return user.getRole() == Role.SOCIETY_ADMIN;
    }

    private void requireFederationAdmin(User user) {

        if (!isFederationAdmin(user)) {
            throw new AccessDeniedException(
                    "Only Federation Admin can perform this operation."
            );
        }
    }

    // =========================================
    // GEOGRAPHIC COORDINATE VALIDATION
    // =========================================

    private void validateCoordinates(
            BigDecimal latitude,
            BigDecimal longitude) {

        // Both coordinates may be missing.
        if (latitude == null && longitude == null) {
            return;
        }

        // Both coordinates are required together.
        if (latitude == null || longitude == null) {
            throw new IllegalArgumentException(
                    "Both latitude and longitude are required."
            );
        }

        BigDecimal minLatitude = new BigDecimal("-90");
        BigDecimal maxLatitude = new BigDecimal("90");

        BigDecimal minLongitude = new BigDecimal("-180");
        BigDecimal maxLongitude = new BigDecimal("180");

        if (latitude.compareTo(minLatitude) < 0
                || latitude.compareTo(maxLatitude) > 0) {

            throw new IllegalArgumentException(
                    "Latitude must be between -90 and 90."
            );
        }

        if (longitude.compareTo(minLongitude) < 0
                || longitude.compareTo(maxLongitude) > 0) {

            throw new IllegalArgumentException(
                    "Longitude must be between -180 and 180."
            );
        }
    }

    // =========================================
    // SOCIETY ACCESS CONTROL
    // =========================================

    private boolean ownsSociety(Society society, User user) {

        // Check society assignment first.
        if (user.getSocietyId() != null
                && user.getSocietyId().equals(society.getId())) {

            return true;
        }

        // Backward compatibility for societies
        // created before societyId assignment.
        return society.getCreatedBy() != null
                && society.getCreatedBy().getId() != null
                && society.getCreatedBy().getId().equals(user.getId());
    }

    private Society getAccessibleSociety(Long id, User user) {

        if (id == null) {
            throw new IllegalArgumentException(
                    "Society ID is required."
            );
        }

        Society society = societyRepository.findById(id)
                .orElseThrow(() ->
                        new IllegalArgumentException(
                                "Society not found."
                        ));

        // Federation Admin can access all societies.
        if (isFederationAdmin(user)) {
            return society;
        }

        // Society Admin can access only their own society.
        if (isSocietyAdmin(user) && ownsSociety(society, user)) {
            return society;
        }

        throw new AccessDeniedException(
                "You cannot access this society."
        );
    }

    // =========================================
    // 1. CREATE SOCIETY
    // =========================================

    @Transactional
    public Society createSociety(Society society, String email) {

        User user = getUser(email);

        // Only Federation Admin can create societies.
        requireFederationAdmin(user);

        if (society == null) {
            throw new IllegalArgumentException(
                    "Society details are required."
            );
        }

        if (society.getSocietyName() == null
                || society.getSocietyName().trim().isEmpty()) {

            throw new IllegalArgumentException(
                    "Society name is required."
            );
        }

        if (society.getRegistrationNumber() == null
                || society.getRegistrationNumber().trim().isEmpty()) {

            throw new IllegalArgumentException(
                    "Registration number is required."
            );
        }

        // Validate geographic coordinates.
        validateCoordinates(
                society.getLatitude(),
                society.getLongitude()
        );

        String registrationNumber =
                society.getRegistrationNumber().trim();

        if (societyRepository.existsByRegistrationNumber(
                registrationNumber)) {

            throw new IllegalArgumentException(
                    "Registration number already exists."
            );
        }

        society.setSocietyName(
                society.getSocietyName().trim()
        );

        society.setRegistrationNumber(registrationNumber);

        // Never trust client-supplied creator.
        society.setCreatedBy(user);

        // New societies require approval.
        society.setStatus("PENDING");

        return societyRepository.save(society);
    }

    // =========================================
    // 2. GET ALL SOCIETIES
    // =========================================

    @Transactional(readOnly = true)
    public List<Society> getAllSocieties(String email) {

        User user = getUser(email);

        // Federation Admin sees all societies.
        if (isFederationAdmin(user)) {
            return societyRepository.findAll();
        }

        // Society Admin sees only their assigned society.
        if (isSocietyAdmin(user)) {

            if (user.getSocietyId() != null) {

                return societyRepository.findById(
                        user.getSocietyId()
                ).map(Collections::singletonList)
                 .orElse(Collections.emptyList());
            }

            // Backward compatibility for older accounts.
            return societyRepository.findByCreatedBy_Id(
                    user.getId()
            );
        }

        throw new AccessDeniedException(
                "You do not have permission to view societies."
        );
    }

    // =========================================
    // 3. GET SOCIETY BY ID
    // =========================================

    @Transactional(readOnly = true)
    public Society getSocietyById(Long id, String email) {

        User user = getUser(email);

        return getAccessibleSociety(id, user);
    }

    // =========================================
    // 4. UPDATE SOCIETY
    // =========================================

    @Transactional
    public Society updateSociety(
            Long id,
            Society updated,
            String email) {

        User user = getUser(email);

        if (updated == null) {
            throw new IllegalArgumentException(
                    "Updated society details are required."
            );
        }

        Society existing = getAccessibleSociety(id, user);

        // Society Admin cannot edit an approved society.
        if ("APPROVED".equalsIgnoreCase(existing.getStatus())
                && !isFederationAdmin(user)) {

            throw new AccessDeniedException(
                    "Approved society can only be edited by Federation Admin."
            );
        }

        if (updated.getSocietyName() == null
                || updated.getSocietyName().trim().isEmpty()) {

            throw new IllegalArgumentException(
                    "Society name is required."
            );
        }

        // Check whether coordinates are being supplied.
        boolean coordinatesProvided =
                updated.getLatitude() != null
                || updated.getLongitude() != null;

        // Only Federation Admin can modify coordinates.
        if (coordinatesProvided) {

            requireFederationAdmin(user);

            validateCoordinates(
                    updated.getLatitude(),
                    updated.getLongitude()
            );

            existing.setLatitude(updated.getLatitude());
            existing.setLongitude(updated.getLongitude());
        }

        existing.setSocietyName(
                updated.getSocietyName().trim()
        );

        existing.setAddress(updated.getAddress());
        existing.setCity(updated.getCity());
        existing.setState(updated.getState());
        existing.setPincode(updated.getPincode());
        existing.setContactPerson(updated.getContactPerson());
        existing.setMobileNumber(updated.getMobileNumber());
        existing.setEmail(updated.getEmail());

        // Registration number, status and creator
        // cannot be changed through this operation.
        //
        // Coordinates are preserved when omitted.
        // Only Federation Admin can update them.

        return societyRepository.save(existing);
    }

    // =========================================
    // 5. APPROVE / REJECT SOCIETY
    // =========================================

    @Transactional
    public Society updateSocietyStatus(
            Long id,
            String status,
            String email) {

        User user = getUser(email);

        // Only Federation Admin can approve/reject.
        requireFederationAdmin(user);

        if (status == null || status.trim().isEmpty()) {
            throw new IllegalArgumentException(
                    "Society status is required."
            );
        }

        String normalizedStatus =
                status.trim().toUpperCase();

        if (!normalizedStatus.equals("APPROVED")
                && !normalizedStatus.equals("REJECTED")) {

            throw new IllegalArgumentException(
                    "Status must be APPROVED or REJECTED."
            );
        }

        Society society = societyRepository.findById(id)
                .orElseThrow(() ->
                        new IllegalArgumentException(
                                "Society not found."
                        ));

        society.setStatus(normalizedStatus);

        return societyRepository.save(society);
    }

    // =========================================
    // 6. DELETE SOCIETY
    // =========================================

    @Transactional
    public void deleteSociety(Long id, String email) {

        User user = getUser(email);

        // Only Federation Admin can delete societies.
        requireFederationAdmin(user);

        Society society = societyRepository.findById(id)
                .orElseThrow(() ->
                        new IllegalArgumentException(
                                "Society not found."
                        ));

        societyRepository.delete(society);
    }
}
