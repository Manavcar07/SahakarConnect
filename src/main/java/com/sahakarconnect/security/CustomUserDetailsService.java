
package com.sahakarconnect.security;

import java.util.Collections;
import java.util.Locale;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.sahakarconnect.entity.User;
import com.sahakarconnect.entity.User.AccountStatus;
import com.sahakarconnect.repository.UserRepository;

@Service
public class CustomUserDetailsService implements UserDetailsService {

    private static final Logger LOGGER =
            LoggerFactory.getLogger(CustomUserDetailsService.class);

    private final UserRepository userRepository;

    public CustomUserDetailsService(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    // =========================================
    // LOAD USER BY EMAIL
    // =========================================

    @Override
    @Transactional(readOnly = true)
    public UserDetails loadUserByUsername(String email)
            throws UsernameNotFoundException {

        if (email == null || email.trim().isEmpty()) {

            throw new UsernameNotFoundException(
                    "Email cannot be empty."
            );
        }

        String normalizedEmail =
                email.trim().toLowerCase(Locale.ROOT);

        // Find user using case-insensitive email.
        User user = userRepository
                .findByEmailIgnoreCase(normalizedEmail)
                .orElseThrow(() -> {

                    LOGGER.warn(
                            "User not found for email: {}",
                            normalizedEmail
                    );

                    return new UsernameNotFoundException(
                            "User not found."
                    );
                });

        // =====================================
        // ROLE VALIDATION
        // =====================================

        if (user.getRole() == null) {

            LOGGER.error(
                    "User role is missing for email: {}",
                    normalizedEmail
            );

            throw new UsernameNotFoundException(
                    "User role is not configured."
            );
        }

        // =====================================
        // ACCOUNT STATUS VALIDATION
        // =====================================

        AccountStatus accountStatus =
                user.getAccountStatus();

        boolean accountEnabled =
                accountStatus == AccountStatus.ACTIVE;

        if (!accountEnabled) {

            LOGGER.warn(
                    "Inactive or suspended account attempted login: {}",
                    normalizedEmail
            );
        }

        // =====================================
        // SPRING SECURITY AUTHORITY
        // =====================================

        String authority =
                "ROLE_" + user.getRole().name();

        LOGGER.debug(
                "User loaded: {}, role: {}, status: {}",
                normalizedEmail,
                authority,
                accountStatus
        );

        // =====================================
        // RETURN USER DETAILS
        // =====================================

        return new org.springframework.security.core.userdetails.User(
                normalizedEmail,
                user.getPassword(),

                // enabled
                accountEnabled,

                // accountNonExpired
                true,

                // credentialsNonExpired
                true,

                // accountNonLocked
                accountEnabled,

                Collections.singletonList(
                        new SimpleGrantedAuthority(authority)
                )
        );
    }
}
