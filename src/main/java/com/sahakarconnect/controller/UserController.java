
package com.sahakarconnect.controller;

import java.util.Map;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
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

    // Register API
    @PostMapping("/register")
    public ResponseEntity<String> registerUser(
            @RequestBody User user) {

        userService.registerUser(user);

        return ResponseEntity.ok(
                "User registered successfully!"
        );
    }

    // Login API with JWT
    @PostMapping("/login")
    public ResponseEntity<?> loginUser(
            @RequestBody Map<String, String> request) {

        String email = request.get("email");
        String password = request.get("password");

        if (email == null || password == null ||
                email.isBlank() || password.isBlank()) {

            return ResponseEntity.badRequest()
                    .body("Email and password are required!");
        }

        boolean isValid = userService.loginUser(
                email, password
        );

        if (!isValid) {
            return ResponseEntity
                    .status(HttpStatus.UNAUTHORIZED)
                    .body("Invalid email or password!");
        }

        String token = jwtService.generateToken(email);

        LoginResponse response = new LoginResponse(
                "Login successful!",
                token,
                email
        );

        return ResponseEntity.ok(response);
    }

    // Protected User Profile API
    @GetMapping("/profile")
    public ResponseEntity<?> getUserProfile(
            Authentication authentication) {

        String email = authentication.getName();

        return ResponseEntity.ok(
                Map.of(
                        "message", "User profile accessed successfully!",
                        "email", email
                )
        );
    }
}
 