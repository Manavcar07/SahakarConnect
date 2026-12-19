
package com.sahakarconnect.service;

import java.util.Locale;
import java.util.regex.Pattern;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.sahakarconnect.entity.Role;
import com.sahakarconnect.entity.User;
import com.sahakarconnect.entity.User.AccountStatus;
import com.sahakarconnect.repository.UserRepository;

@Service
public class UserService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    private static final Pattern EMAIL_PATTERN =
            Pattern.compile(
                    "^[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$"
            );

    public UserService(
            UserRepository userRepository,
            PasswordEncoder passwordEncoder) {

        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
    }

    // =========================================
    // EMAIL NORMALIZATION AND VALIDATION
    // =========================================

    private String normalizeEmail(String email) {

        if (email == null || email.trim().isEmpty()) {
            throw new IllegalArgumentException(
                    "Email is required."
            );
        }

        String normalized =
                email.trim().toLowerCase(Locale.ROOT);

        if (!EMAIL_PATTERN.matcher(normalized).matches()) {
            throw new IllegalArgumentException(
                    "Please provide a valid email address."
            );
        }

        return normalized;
    }

    // =========================================
    // PASSWORD VALIDATION
    // =========================================

    private void validatePassword(String password) {

        if (password == null || password.length() < 8) {
            throw new IllegalArgumentException(
                    "Password must contain at least 8 characters."
            );
        }

        if (password.length() > 72) {
            throw new IllegalArgumentException(
                    "Password cannot exceed 72 characters."
            );
        }
    }

    // =========================================
    // MOBILE NUMBER VALIDATION
    // =========================================

    private String normalizeMobileNumber(String mobileNumber) {

        if (mobileNumber == null || mobileNumber.trim().isEmpty()) {
            return null;
        }

        String normalized = mobileNumber.trim();

        if (!normalized.matches("^[0-9+() -]{7,15}$")) {
            throw new IllegalArgumentException(
                    "Please provide a valid mobile number."
            );
        }

        return normalized;
    }

    // =========================================
    // PUBLIC USER REGISTRATION
    // =========================================

    /**
     * Public registration always creates CUSTOMER.
     *
     * Client-provided role, account status and
     * society assignment are never trusted.
     */
    @Transactional
    public User registerUser(User user) {

        if (user == null) {
            throw new IllegalArgumentException(
                    "User details are required."
            );
        }

        String fullName = user.getFullName();

        if (fullName == null || fullName.trim().isEmpty()) {
            throw new IllegalArgumentException(
                    "Full name is required."
            );
        }

        fullName = fullName.trim();

        if (fullName.length() > 100) {
            throw new IllegalArgumentException(
                    "Full name cannot exceed 100 characters."
            );
        }

        String email = normalizeEmail(user.getEmail());

        String password = user.getPassword();

        validatePassword(password);

        if (userRepository.existsByEmailIgnoreCase(email)) {
            throw new IllegalArgumentException(
                    "Email is already registered."
            );
        }

        // Create a fresh entity instead of saving
        // the client-supplied entity directly.
        User newUser = new User();

        newUser.setFullName(fullName);
        newUser.setEmail(email);

        newUser.setPassword(
                passwordEncoder.encode(password)
        );

        newUser.setMobileNumber(
                normalizeMobileNumber(user.getMobileNumber())
        );

        // Public registration: CUSTOMER only.
        newUser.setRole(Role.CUSTOMER);

        // Public registration: ACTIVE default.
        newUser.setAccountStatus(AccountStatus.ACTIVE);

        // Public registration cannot assign a society.
        newUser.setSocietyId(null);

        return userRepository.save(newUser);
    }

    // =========================================
    // FIND USER BY EMAIL
    // =========================================

    @Transactional(readOnly = true)
    public User findUserByEmail(String email) {

        if (email == null || email.trim().isEmpty()) {
            return null;
        }

        String normalized =
                email.trim().toLowerCase(Locale.ROOT);

        return userRepository
                .findByEmailIgnoreCase(normalized)
                .orElse(null);
    }

    // =========================================
    // GET USER BY EMAIL
    // =========================================

    @Transactional(readOnly = true)
    public User getUserByEmail(String email) {

        return findUserByEmail(email);
    }

    // =========================================
    // LOGIN VALIDATION
    // =========================================

    /**
     * Validates credentials and account status.
     * JWT generation is handled separately.
     */
    @Transactional(readOnly = true)
    public boolean loginUser(String email, String password) {

        if (email == null
                || email.trim().isEmpty()
                || password == null
                || password.isEmpty()) {

            return false;
        }

        User user = findUserByEmail(email);

        if (user == null || user.getPassword() == null) {
            return false;
        }

        // Only ACTIVE accounts can log in.
        if (!isAccountActive(user)) {
            return false;
        }

        return passwordEncoder.matches(
                password,
                user.getPassword()
        );
    }

    // =========================================
    // SAFE USER PROFILE UPDATE
    // =========================================

    /**
     * Updates only profile fields.
     *
     * Role, email, password, account status and
     * society assignment cannot be changed here.
     */
    @Transactional
    public User saveUser(User user) {

        if (user == null || user.getId() == null) {
            throw new IllegalArgumentException(
                    "Existing user details are required."
            );
        }

        User existingUser = userRepository
                .findById(user.getId())
                .orElseThrow(() -> new IllegalArgumentException(
                        "User not found."
                ));

        String fullName = user.getFullName();

        if (fullName == null
                || fullName.trim().isEmpty()
                || fullName.trim().length() > 100) {

            throw new IllegalArgumentException(
                    "Enter a valid full name."
            );
        }

        String mobileNumber =
                normalizeMobileNumber(user.getMobileNumber());

        // Update only allowed profile fields.
        existingUser.setFullName(fullName.trim());
        existingUser.setMobileNumber(mobileNumber);

        // Do not copy role, email, password,
        // account status or society ID from input.

        return userRepository.save(existingUser);
    }

    // =========================================
    // ACCOUNT STATUS CHECK
    // =========================================

    @Transactional(readOnly = true)
    public boolean isAccountActive(User user) {

        return user != null
                && user.getAccountStatus() == AccountStatus.ACTIVE;
    }

}
