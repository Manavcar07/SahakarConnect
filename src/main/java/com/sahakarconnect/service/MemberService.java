
package com.sahakarconnect.service;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import com.sahakarconnect.dto.MemberRequest;
import com.sahakarconnect.entity.Member;
import com.sahakarconnect.entity.Society;
import com.sahakarconnect.repository.MemberRepository;
import com.sahakarconnect.repository.SocietyRepository;

@Service
public class MemberService {

    private final MemberRepository memberRepository;
    private final SocietyRepository societyRepository;

    public MemberService(
            MemberRepository memberRepository,
            SocietyRepository societyRepository) {
        this.memberRepository = memberRepository;
        this.societyRepository = societyRepository;
    }

    @Transactional
    public Map<String, Object> createMember(MemberRequest request) {

        validateRequest(request);

        Society society = societyRepository.findById(request.getSocietyId())
            .orElseThrow(() -> new ResponseStatusException(
                HttpStatus.NOT_FOUND, "Society not found."
            ));

        String email = request.getEmail().trim().toLowerCase();

        if (memberRepository.existsByEmailAndSociety_Id(
                email, society.getId())) {
            throw new ResponseStatusException(
                HttpStatus.CONFLICT,
                "This email is already registered in this society."
            );
        }

        Member member = new Member();
        member.setFullName(request.getFullName().trim());
        member.setEmail(email);
        member.setMobileNumber(request.getMobileNumber().trim());
        member.setAddress(
            request.getAddress() == null ? "" : request.getAddress().trim()
        );
        member.setSociety(society);
        member.setStatus("ACTIVE");

        return toResponse(memberRepository.save(member));
    }

    @Transactional(readOnly = true)
    public List<Map<String, Object>> getAllMembers(
            Long societyId, String search, String status) {

        List<Member> members;

        if (societyId != null && status != null && !status.isBlank()) {
            members = memberRepository.findBySociety_IdAndStatusIgnoreCase(
                societyId, status.trim()
            );
        } else if (societyId != null) {
            members = memberRepository.findBySociety_Id(societyId);
        } else if (status != null && !status.isBlank()) {
            members = memberRepository.findByStatusIgnoreCase(status.trim());
        } else {
            members = memberRepository.findAll();
        }

        String keyword = search == null ? "" : search.trim().toLowerCase();

        return members.stream()
            .filter(member ->
                keyword.isEmpty()
                || member.getFullName().toLowerCase().contains(keyword)
                || member.getEmail().toLowerCase().contains(keyword)
                || member.getMobileNumber().contains(keyword)
            )
            .map(this::toResponse)
            .toList();
    }

    @Transactional(readOnly = true)
    public Map<String, Object> getMemberById(Long id) {

        Member member = findMember(id);
        return toResponse(member);
    }

    @Transactional
    public Map<String, Object> updateMember(
            Long id, MemberRequest request) {

        validateRequest(request);

        Member member = findMember(id);

        if (!member.getSociety().getId().equals(request.getSocietyId())) {
            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "Changing a member's society is not allowed through this update."
            );
        }

        String email = request.getEmail().trim().toLowerCase();

        boolean duplicate = memberRepository
            .findBySociety_Id(member.getSociety().getId())
            .stream()
            .anyMatch(existing ->
                !existing.getId().equals(id)
                && existing.getEmail().equalsIgnoreCase(email)
            );

        if (duplicate) {
            throw new ResponseStatusException(
                HttpStatus.CONFLICT,
                "This email is already registered in this society."
            );
        }

        member.setFullName(request.getFullName().trim());
        member.setEmail(email);
        member.setMobileNumber(request.getMobileNumber().trim());
        member.setAddress(
            request.getAddress() == null ? "" : request.getAddress().trim()
        );

        return toResponse(memberRepository.save(member));
    }

    @Transactional
    public Map<String, Object> updateMemberStatus(
            Long id, String status) {

        if (status == null ||
            !(status.equalsIgnoreCase("ACTIVE")
                || status.equalsIgnoreCase("INACTIVE"))) {
            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "Status must be ACTIVE or INACTIVE."
            );
        }

        Member member = findMember(id);
        member.setStatus(status.toUpperCase());

        return toResponse(memberRepository.save(member));
    }

    @Transactional
    public void deleteMember(Long id) {
        Member member = findMember(id);
        memberRepository.delete(member);
    }

    private Member findMember(Long id) {
        return memberRepository.findById(id)
            .orElseThrow(() -> new ResponseStatusException(
                HttpStatus.NOT_FOUND, "Member not found."
            ));
    }

    private void validateRequest(MemberRequest request) {

        if (request == null
                || request.getFullName() == null
                || request.getFullName().isBlank()
                || request.getEmail() == null
                || request.getEmail().isBlank()
                || request.getMobileNumber() == null
                || request.getMobileNumber().isBlank()
                || request.getSocietyId() == null) {
            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "Name, email, mobile number and society are required."
            );
        }

        if (!request.getEmail().trim().matches(
                "^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+$")) {
            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST, "Enter a valid email address."
            );
        }

        if (!request.getMobileNumber().trim().matches("^[0-9]{10,15}$")) {
            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "Mobile number must contain 10 to 15 digits."
            );
        }
    }

    private Map<String, Object> toResponse(Member member) {

        Map<String, Object> response = new LinkedHashMap<>();

        response.put("id", member.getId());
        response.put("fullName", member.getFullName());
        response.put("email", member.getEmail());
        response.put("mobileNumber", member.getMobileNumber());
        response.put("address", member.getAddress());
        response.put("status", member.getStatus());
        response.put("societyId", member.getSociety().getId());
        response.put("societyName", member.getSociety().getSocietyName());
        response.put("createdAt", member.getCreatedAt());

        return response;
    }
}
