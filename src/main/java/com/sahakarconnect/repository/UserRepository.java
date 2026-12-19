
package com.sahakarconnect.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.sahakarconnect.entity.Role;
import com.sahakarconnect.entity.User;
import com.sahakarconnect.entity.User.AccountStatus;

@Repository
public interface UserRepository extends JpaRepository<User, Long> {

    // =========================================
    // EMAIL LOOKUP
    // =========================================

    // Backward compatibility with existing services.
    User findByEmail(String email);

    // Optional lookup for updated authentication services.
    Optional<User> findByEmailIgnoreCase(String email);

    boolean existsByEmail(String email);

    boolean existsByEmailIgnoreCase(String email);


    // =========================================
    // ROLE-BASED USER LOOKUP
    // =========================================

    List<User> findByRole(Role role);

    List<User> findByRoleAndAccountStatus(
            Role role,
            AccountStatus accountStatus
    );

    long countByRole(Role role);

    long countByRoleAndAccountStatus(
            Role role,
            AccountStatus accountStatus
    );


    // =========================================
    // ACCOUNT STATUS
    // =========================================

    List<User> findByAccountStatus(AccountStatus accountStatus);

    long countByAccountStatus(AccountStatus accountStatus);


    // =========================================
    // SOCIETY-WISE USER LOOKUP
    // =========================================

    List<User> findBySocietyId(Long societyId);

    List<User> findBySocietyIdAndRole(
            Long societyId,
            Role role
    );

    List<User> findBySocietyIdAndAccountStatus(
            Long societyId,
            AccountStatus accountStatus
    );

    long countBySocietyId(Long societyId);

    long countBySocietyIdAndRole(
            Long societyId,
            Role role
    );


    // =========================================
    // SOCIETY ADMIN LOOKUP
    // =========================================

    List<User> findByRoleAndSocietyId(
            Role role,
            Long societyId
    );

    boolean existsByRoleAndSocietyId(
            Role role,
            Long societyId
    );


    // =========================================
    // USER SEARCH
    // =========================================

    List<User> findByFullNameContainingIgnoreCase(
            String fullName
    );

    List<User> findByEmailContainingIgnoreCase(
            String email
    );


    // =========================================
    // LEGACY ROLE LOOKUP
    // =========================================

    List<User> findByRoleIn(List<Role> roles);

}
