
package com.sahakarconnect.controller;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.sahakarconnect.entity.Society;
import com.sahakarconnect.service.SocietyService;

@RestController
@RequestMapping("/api/societies")
public class SocietyController {

    private final SocietyService societyService;

    public SocietyController(SocietyService societyService) {
        this.societyService = societyService;
    }

    // =========================================
    // AUTHENTICATION HELPER
    // =========================================

    private String getAuthenticatedEmail(
            Authentication authentication) {

        if (authentication == null
                || !authentication.isAuthenticated()
                || authentication.getName() == null
                || authentication.getName().isBlank()
                || "anonymousUser".equals(authentication.getName())) {

            throw new AccessDeniedException(
                    "Authentication required."
            );
        }

        return authentication.getName();
    }

    // =========================================
    // REGISTER SOCIETY
    // Federation Admin only (enforced by service)
    // =========================================

    @PostMapping
    public ResponseEntity<?> createSociety(
            @RequestBody Society society,
            Authentication authentication) {

        try {

            String email = getAuthenticatedEmail(authentication);

            Society created = societyService.createSociety(
                    society, email
            );

            return ResponseEntity
                    .status(HttpStatus.CREATED)
                    .body(created);

        } catch (AccessDeniedException ex) {

            return ResponseEntity
                    .status(HttpStatus.FORBIDDEN)
                    .body(ex.getMessage());

        } catch (IllegalArgumentException ex) {

            return ResponseEntity
                    .badRequest()
                    .body(ex.getMessage());
        }
    }

    // =========================================
    // GET ALL SOCIETIES
    // =========================================

    @GetMapping
    public ResponseEntity<?> getAllSocieties(
            Authentication authentication) {

        try {

            String email = getAuthenticatedEmail(authentication);

            List<Society> societies =
                    societyService.getAllSocieties(email);

            return ResponseEntity.ok(societies);

        } catch (AccessDeniedException ex) {

            return ResponseEntity
                    .status(HttpStatus.FORBIDDEN)
                    .body(ex.getMessage());
        }
    }

    // =========================================
    // GET SOCIETY BY ID
    // =========================================

    @GetMapping("/{id}")
    public ResponseEntity<?> getSocietyById(
            @PathVariable Long id,
            Authentication authentication) {

        try {

            String email = getAuthenticatedEmail(authentication);

            Society society = societyService.getSocietyById(
                    id, email
            );

            return ResponseEntity.ok(society);

        } catch (AccessDeniedException ex) {

            return ResponseEntity
                    .status(HttpStatus.FORBIDDEN)
                    .body(ex.getMessage());

        } catch (IllegalArgumentException ex) {

            return ResponseEntity
                    .status(HttpStatus.NOT_FOUND)
                    .body(ex.getMessage());
        }
    }

    // =========================================
    // UPDATE SOCIETY
    // =========================================

    @PutMapping("/{id}")
    public ResponseEntity<?> updateSociety(
            @PathVariable Long id,
            @RequestBody Society society,
            Authentication authentication) {

        try {

            String email = getAuthenticatedEmail(authentication);

            Society updated = societyService.updateSociety(
                    id, society, email
            );

            return ResponseEntity.ok(updated);

        } catch (AccessDeniedException ex) {

            return ResponseEntity
                    .status(HttpStatus.FORBIDDEN)
                    .body(ex.getMessage());

        } catch (IllegalArgumentException ex) {

            return ResponseEntity
                    .status(HttpStatus.NOT_FOUND)
                    .body(ex.getMessage());
        }
    }

    // =========================================
    // APPROVE / REJECT SOCIETY
    // Federation Admin only (enforced by service)
    // =========================================

    @PatchMapping("/{id}/status")
    public ResponseEntity<?> updateSocietyStatus(
            @PathVariable Long id,
            @RequestParam String status,
            Authentication authentication) {

        try {

            String email = getAuthenticatedEmail(authentication);

            Society updated = societyService.updateSocietyStatus(
                    id, status, email
            );

            return ResponseEntity.ok(updated);

        } catch (AccessDeniedException ex) {

            return ResponseEntity
                    .status(HttpStatus.FORBIDDEN)
                    .body(ex.getMessage());

        } catch (IllegalArgumentException ex) {

            return ResponseEntity
                    .badRequest()
                    .body(ex.getMessage());
        }
    }

    // =========================================
    // DELETE SOCIETY
    // Federation Admin only (enforced by service)
    // =========================================

    @DeleteMapping("/{id}")
    public ResponseEntity<?> deleteSociety(
            @PathVariable Long id,
            Authentication authentication) {

        try {

            String email = getAuthenticatedEmail(authentication);

            societyService.deleteSociety(id, email);

            return ResponseEntity.ok(
                    "Society deleted successfully."
            );

        } catch (AccessDeniedException ex) {

            return ResponseEntity
                    .status(HttpStatus.FORBIDDEN)
                    .body(ex.getMessage());

        } catch (IllegalArgumentException ex) {

            return ResponseEntity
                    .status(HttpStatus.NOT_FOUND)
                    .body(ex.getMessage());
        }
    }
}
