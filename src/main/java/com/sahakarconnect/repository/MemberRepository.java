
package com.sahakarconnect.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.sahakarconnect.entity.Member;

@Repository
public interface MemberRepository extends JpaRepository<Member, Long> {

    // Society-wise member count
    long countBySociety_Id(Long societyId);

    // Existing methods
    List<Member> findBySociety_Id(Long societyId);

    List<Member> findByStatusIgnoreCase(String status);

    List<Member> findBySociety_IdAndStatusIgnoreCase(
        Long societyId,
        String status
    );

    Optional<Member> findByIdAndSociety_Id(
        Long id,
        Long societyId
    );

    boolean existsByEmailAndSociety_Id(
        String email,
        Long societyId
    );

    List<Member> findByFullNameContainingIgnoreCase(String fullName);

    List<Member> findByEmailContainingIgnoreCase(String email);
}
