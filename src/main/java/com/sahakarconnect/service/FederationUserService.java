
package com.sahakarconnect.service;

import java.util.List;
import java.util.Locale;
import java.util.stream.Collectors;

import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import com.sahakarconnect.dto.CreateSocietyAdminRequest;
import com.sahakarconnect.dto.FederationUserResponse;
import com.sahakarconnect.entity.Role;
import com.sahakarconnect.entity.User;
import com.sahakarconnect.entity.User.AccountStatus;
import com.sahakarconnect.repository.SocietyRepository;
import com.sahakarconnect.repository.UserRepository;

@Service
@Transactional
public class FederationUserService {

    private final UserRepository userRepository;
    private final SocietyRepository societyRepository;
    private final PasswordEncoder passwordEncoder;

    public FederationUserService(
            UserRepository userRepository,
            SocietyRepository societyRepository,
            PasswordEncoder passwordEncoder) {

        this.userRepository = userRepository;
        this.societyRepository = societyRepository;
        this.passwordEncoder = passwordEncoder;
    }

    // GET ALL USERS
    @Transactional(readOnly = true)
    public List<FederationUserResponse> getAllUsers() {

        return userRepository.findAll()
                .stream()
                .map(this::toResponse)
                .collect(Collectors.toList());
    }

    // GET USER BY ID
    @Transactional(readOnly = true)
    public FederationUserResponse getUserById(Long id) {

        User user = userRepository.findById(id)
                .orElseThrow(() ->
                        new ResponseStatusException(
                                HttpStatus.NOT_FOUND,
                                "User not found."
                        )
                );

        return toResponse(user);
    }

    // CREATE SOCIETY ADMIN
    public FederationUserResponse createSocietyAdmin(
            CreateSocietyAdminRequest request) {

        if (request == null) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Society Admin details are required."
            );
        }

        if (isBlank(request.getFullName())
                || isBlank(request.getEmail())
                || isBlank(request.getPassword())
                || isBlank(request.getMobileNumber())
                || request.getSocietyId() == null) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "All Society Admin details are required."
            );
        }

        String fullName = request.getFullName().trim();

        String email = request.getEmail()
                .trim()
                .toLowerCase(Locale.ROOT);

        String mobileNumber = request.getMobileNumber().trim();

        if (!email.matches("^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+$")) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Please provide a valid email address."
            );
        }

        if (request.getPassword().length() < 8) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Password must contain at least 8 characters."
            );
        }

        if (fullName.length() > 255
                || email.length() > 255
                || mobileNumber.length() > 20) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "One or more fields exceed the allowed length."
            );
        }

        if (userRepository.existsByEmailIgnoreCase(email)) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "An account with this email already exists."
            );
        }

        // Validate society
        if (!societyRepository.existsById(request.getSocietyId())) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "Selected society was not found."
            );
        }

        // Only one Society Admin per society
        if (userRepository.existsByRoleAndSocietyId(
                Role.SOCIETY_ADMIN,
                request.getSocietyId())) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "This society already has a Society Admin assigned."
            );
        }

        User user = new User();

        user.setFullName(fullName);
        user.setEmail(email);
        user.setMobileNumber(mobileNumber);

        // Never accept role/status from frontend
        user.setRole(Role.SOCIETY_ADMIN);
        user.setAccountStatus(AccountStatus.ACTIVE);

        user.setSocietyId(request.getSocietyId());

        // BCrypt password encoding
        user.setPassword(
                passwordEncoder.encode(request.getPassword())
        );

        User savedUser = userRepository.save(user);

        return toResponse(savedUser);
    }

    // ACTIVATE / DEACTIVATE USER
    public FederationUserResponse updateUserStatus(
            Long userId,
            String requestedStatus,
            String authenticatedEmail) {

        if (userId == null || isBlank(requestedStatus)) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "User ID and status are required."
            );
        }

        String status = requestedStatus
                .trim()
                .toUpperCase(Locale.ROOT);

        AccountStatus accountStatus;

        try {
            accountStatus = AccountStatus.valueOf(status);
        } catch (IllegalArgumentException ex) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Status must be ACTIVE or INACTIVE."
            );
        }

        if (accountStatus != AccountStatus.ACTIVE
                && accountStatus != AccountStatus.INACTIVE) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Only ACTIVE and INACTIVE status updates are allowed."
            );
        }

        User user = userRepository.findById(userId)
                .orElseThrow(() ->
                        new ResponseStatusException(
                                HttpStatus.NOT_FOUND,
                                "User not found."
                        )
                );

        // Protect Federation Admin accounts
        if (user.getRole() == Role.FEDERATION_ADMIN) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Federation Admin accounts cannot be modified here."
            );
        }

        // Prevent self-deactivation
        if (authenticatedEmail != null
                && authenticatedEmail.equalsIgnoreCase(user.getEmail())) {

            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "You cannot change your own account status."
            );
        }

        user.setAccountStatus(accountStatus);

        User updatedUser = userRepository.save(user);

        return toResponse(updatedUser);
    }

    // GET SOCIETY ADMIN ASSIGNMENTS
    @Transactional(readOnly = true)
    public List<FederationUserResponse> getSocietyAdminAssignments() {

        return userRepository.findByRole(Role.SOCIETY_ADMIN)
                .stream()
                .map(this::toResponse)
                .collect(Collectors.toList());
    }

    // SAFE USER RESPONSE
    private FederationUserResponse toResponse(User user) {

        return new FederationUserResponse(
                user.getId(),
                user.getFullName(),
                user.getEmail(),
                user.getMobileNumber(),
                user.getRole() != null
                        ? user.getRole().name()
                        : null,
                user.getAccountStatus() != null
                        ? user.getAccountStatus().name()
                        : null,
                user.getSocietyId(),
                user.getCreatedAt()
        );
    }

    private boolean isBlank(String value) {
        return value == null || value.trim().isEmpty();
    }
}
