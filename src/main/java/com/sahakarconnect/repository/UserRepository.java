
package com.sahakarconnect.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.sahakarconnect.entity.User;

@Repository
public interface UserRepository extends JpaRepository<User, Long> {

    // Check whether email already exists
    boolean existsByEmail(String email);

    // Find user by email
    User findByEmail(String email);
}
