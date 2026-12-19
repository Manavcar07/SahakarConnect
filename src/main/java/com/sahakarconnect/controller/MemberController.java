
package com.sahakarconnect.controller;

import java.util.List;
import java.util.Map;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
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

import com.sahakarconnect.dto.MemberRequest;
import com.sahakarconnect.service.MemberService;

@RestController
@RequestMapping("/api/members")
public class MemberController {

    private final MemberService memberService;

    public MemberController(MemberService memberService) {
        this.memberService = memberService;
    }

    // Register member
    @PostMapping
    public ResponseEntity<Map<String, Object>> createMember(
            @RequestBody MemberRequest request) {

        return ResponseEntity.status(HttpStatus.CREATED)
            .body(memberService.createMember(request));
    }

    // Get all members, optionally filter by society, status or search
    @GetMapping
    public ResponseEntity<List<Map<String, Object>>> getAllMembers(
            @RequestParam(required = false) Long societyId,
            @RequestParam(required = false) String search,
            @RequestParam(required = false) String status) {

        return ResponseEntity.ok(
            memberService.getAllMembers(societyId, search, status)
        );
    }

    // Get member by ID
    @GetMapping("/{id}")
    public ResponseEntity<Map<String, Object>> getMemberById(
            @PathVariable Long id) {

        return ResponseEntity.ok(memberService.getMemberById(id));
    }

    // Update member details
    @PutMapping("/{id}")
    public ResponseEntity<Map<String, Object>> updateMember(
            @PathVariable Long id,
            @RequestBody MemberRequest request) {

        return ResponseEntity.ok(
            memberService.updateMember(id, request)
        );
    }

    // Activate or deactivate member
    @PatchMapping("/{id}/status")
    public ResponseEntity<Map<String, Object>> updateMemberStatus(
            @PathVariable Long id,
            @RequestParam String status) {

        return ResponseEntity.ok(
            memberService.updateMemberStatus(id, status)
        );
    }

    // Delete member
    @DeleteMapping("/{id}")
    public ResponseEntity<Map<String, String>> deleteMember(
            @PathVariable Long id) {

        memberService.deleteMember(id);

        return ResponseEntity.ok(
            Map.of("message", "Member deleted successfully.")
        );
    }
}
