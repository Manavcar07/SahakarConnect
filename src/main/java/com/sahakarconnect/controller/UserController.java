
package com.sahakarconnect.controller;

import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.sahakarconnect.dto.LoginResponse;
import com.sahakarconnect.entity.User;
import com.sahakarconnect.security.JwtService;
import com.sahakarconnect.service.UserService;

@RestController
@RequestMapping("/api/users")
public class UserController {

    private final UserService userService;
    private final JwtService jwtService;

    public UserController(
            UserService userService,
            JwtService jwtService) {

        this.userService = userService;
        this.jwtService = jwtService;
    }

    // =========================================
    // COMMON AUTHENTICATION CHECK
    // =========================================

    private boolean isAuthenticated(Authentication authentication) {

        return authentication != null
                && authentication.isAuthenticated()
                && !(authentication instanceof AnonymousAuthenticationToken);
    }

    // =========================================
    // REGISTER USER
    // =========================================

    @PostMapping("/register")
    public ResponseEntity<?> registerUser(
            @RequestBody(required = false) User user) {

        try {

            if (user == null) {
                return ResponseEntity.badRequest().body(
                        Map.of("message", "User details are required.")
                );
            }

            // Never trust role supplied by frontend.
            user.setRole(null);

            User registeredUser =
                    userService.registerUser(user);

            Map<String, Object> response =
                    new LinkedHashMap<>();

            response.put("message", "User registered successfully!");
            response.put("id", registeredUser.getId());
            response.put("fullName", registeredUser.getFullName());
            response.put("email", registeredUser.getEmail());
            response.put("mobileNumber", registeredUser.getMobileNumber());
            response.put("role", registeredUser.getRole());

            return ResponseEntity
                    .status(HttpStatus.CREATED)
                    .body(response);

        } catch (IllegalArgumentException e) {

            return ResponseEntity
                    .badRequest()
                    .body(Map.of("message", e.getMessage()));
        }
    }

    // =========================================
    // LOGIN USER
    // =========================================

    @PostMapping("/login")
    public ResponseEntity<?> loginUser(
            @RequestBody(required = false) Map<String, String> request) {

        if (request == null) {
            return ResponseEntity.badRequest().body(
                    Map.of("message", "Login details are required.")
            );
        }

        String email = request.get("email");
        String password = request.get("password");

        if (email == null
                || email.trim().isEmpty()
                || password == null
                || password.isEmpty()) {

            return ResponseEntity
                    .status(HttpStatus.UNAUTHORIZED)
                    .body(Map.of(
                            "message",
                            "Invalid email or password"
                    ));
        }

        boolean validLogin =
                userService.loginUser(email, password);

        if (!validLogin) {

            return ResponseEntity
                    .status(HttpStatus.UNAUTHORIZED)
                    .body(Map.of(
                            "message",
                            "Invalid email or password"
                    ));
        }

        String normalizedEmail =
                email.trim().toLowerCase(Locale.ROOT);

        String token =
                jwtService.generateToken(normalizedEmail);

        return ResponseEntity.ok(
                new LoginResponse(
                        "Login successful",
                        token,
                        normalizedEmail
                )
        );
    }

    // =========================================
    // GET LOGGED-IN USER PROFILE
    // =========================================

    @GetMapping("/profile")
    public ResponseEntity<?> getUserProfile(
            Authentication authentication) {

        if (!isAuthenticated(authentication)) {

            return ResponseEntity
                    .status(HttpStatus.UNAUTHORIZED)
                    .body(Map.of(
                            "message",
                            "Unauthorized access"
                    ));
        }

        String email = authentication.getName();

        User user =
                userService.findUserByEmail(email);

        if (user == null) {

            return ResponseEntity
                    .status(HttpStatus.NOT_FOUND)
                    .body(Map.of(
                            "message",
                            "User not found"
                    ));
        }

        if (!userService.isAccountActive(user)) {

            return ResponseEntity
                    .status(HttpStatus.FORBIDDEN)
                    .body(Map.of(
                            "message",
                            "Your account is not active."
                    ));
        }

        Map<String, Object> response =
                new LinkedHashMap<>();

        response.put("message",
                "User profile accessed successfully!");

        response.put("id", user.getId());
        response.put("fullName", user.getFullName());
        response.put("email", user.getEmail());
        response.put("mobileNumber", user.getMobileNumber());
        response.put("role", user.getRole());
        response.put("createdAt", user.getCreatedAt());

        return ResponseEntity.ok(response);
    }

    // =========================================
    // UPDATE LOGGED-IN USER PROFILE
    // =========================================

    @PutMapping("/profile")
    public ResponseEntity<?> updateUserProfile(
            @RequestBody(required = false) Map<String, String> request,
            Authentication authentication) {

        if (!isAuthenticated(authentication)) {

            return ResponseEntity
                    .status(HttpStatus.UNAUTHORIZED)
                    .body(Map.of(
                            "message",
                            "Unauthorized access"
                    ));
        }

        if (request == null) {

            return ResponseEntity
                    .badRequest()
                    .body(Map.of(
                            "message",
                            "Request body is required"
                    ));
        }

        String fullName = request.get("fullName");
        String mobileNumber = request.get("mobileNumber");

        if (fullName == null
                || fullName.trim().isEmpty()
                || fullName.trim().length() > 100) {

            return ResponseEntity
                    .badRequest()
                    .body(Map.of(
                            "message",
                            "Enter a valid full name"
                    ));
        }

        if (mobileNumber == null
                || !mobileNumber.matches("\\d{10,15}")) {

            return ResponseEntity
                    .badRequest()
                    .body(Map.of(
                            "message",
                            "Enter a valid mobile number"
                    ));
        }

        String email = authentication.getName();

        User user =
                userService.findUserByEmail(email);

        if (user == null) {

            return ResponseEntity
                    .status(HttpStatus.NOT_FOUND)
                    .body(Map.of(
                            "message",
                            "User not found"
                    ));
        }

        if (!userService.isAccountActive(user)) {

            return ResponseEntity
                    .status(HttpStatus.FORBIDDEN)
                    .body(Map.of(
                            "message",
                            "Your account is not active."
                    ));
        }

        try {

            user.setFullName(fullName.trim());
            user.setMobileNumber(mobileNumber);

            User updatedUser =
                    userService.saveUser(user);

            Map<String, Object> response =
                    new LinkedHashMap<>();

            response.put("message",
                    "Profile updated successfully!");

            response.put("id", updatedUser.getId());
            response.put("fullName", updatedUser.getFullName());
            response.put("email", updatedUser.getEmail());
            response.put("mobileNumber", updatedUser.getMobileNumber());
            response.put("role", updatedUser.getRole());
            response.put("createdAt", updatedUser.getCreatedAt());

            return ResponseEntity.ok(response);

        } catch (IllegalArgumentException e) {

            return ResponseEntity
                    .badRequest()
                    .body(Map.of(
                            "message",
                            e.getMessage()
                    ));
        }
    }
}
