
package com.sahakarconnect.controller;

import java.security.Principal;
import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.sahakarconnect.dto.CreateSocietyAdminRequest;
import com.sahakarconnect.dto.FederationUserResponse;
import com.sahakarconnect.service.FederationUserService;

@RestController
@RequestMapping("/api/federation")
public class FederationUserController {

    private final FederationUserService federationUserService;

    public FederationUserController(
            FederationUserService federationUserService) {

        this.federationUserService = federationUserService;
    }

    // GET ALL USERS
    // GET /api/federation/users

    @GetMapping("/users")
    public ResponseEntity<List<FederationUserResponse>> getAllUsers() {

        return ResponseEntity.ok(
                federationUserService.getAllUsers()
        );
    }

    // GET USER BY ID
    // GET /api/federation/users/{id}

    @GetMapping("/users/{id}")
    public ResponseEntity<FederationUserResponse> getUserById(
            @PathVariable Long id) {

        return ResponseEntity.ok(
                federationUserService.getUserById(id)
        );
    }

    // CREATE SOCIETY ADMIN
    // POST /api/federation/society-admins

    @PostMapping("/society-admins")
    public ResponseEntity<FederationUserResponse> createSocietyAdmin(
            @RequestBody CreateSocietyAdminRequest request) {

        FederationUserResponse response =
                federationUserService.createSocietyAdmin(request);

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(response);
    }

    // UPDATE USER STATUS
    // PATCH /api/federation/users/{id}/status

    @PatchMapping("/users/{id}/status")
    public ResponseEntity<FederationUserResponse> updateUserStatus(
            @PathVariable Long id,
            @RequestParam String status,
            Principal principal) {

        FederationUserResponse response =
                federationUserService.updateUserStatus(
                        id,
                        status,
                        principal != null ? principal.getName() : null
                );

        return ResponseEntity.ok(response);
    }

    // GET SOCIETY ADMIN ASSIGNMENTS
    // GET /api/federation/admin-assignments

    @GetMapping("/admin-assignments")
    public ResponseEntity<List<FederationUserResponse>>
            getSocietyAdminAssignments() {

        return ResponseEntity.ok(
                federationUserService.getSocietyAdminAssignments()
        );
    }
}
