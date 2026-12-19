
package com.sahakarconnect.entity;

import java.time.LocalDateTime;
import java.util.Locale;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;

@Entity
@Table(name = "users")
public class User {

    // =========================================
    // ACCOUNT STATUS
    // =========================================

    public enum AccountStatus {
        ACTIVE,
        INACTIVE,
        SUSPENDED,
        PENDING
    }

    // =========================================
    // PRIMARY KEY
    // =========================================

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // =========================================
    // BASIC USER INFORMATION
    // =========================================

    @Column(nullable = false, length = 100)
    private String fullName;

    @Column(nullable = false, unique = true, length = 150)
    private String email;

    // BCrypt hashes need sufficient storage length.
    @Column(nullable = false, length = 255)
    private String password;

    @Column(length = 15)
    private String mobileNumber;

    // =========================================
    // ROLE MANAGEMENT
    // =========================================

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private Role role = Role.CUSTOMER;

    // =========================================
    // ACCOUNT STATUS
    // =========================================

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private AccountStatus accountStatus = AccountStatus.ACTIVE;

    // =========================================
    // SOCIETY ASSIGNMENT
    // =========================================

    /*
     * Used for associating Society Admin accounts
     * with their assigned society.
     *
     * The service layer must validate that the
     * society exists and is authorized.
     *
     * This is a scalar ID for now. We will establish
     * a proper entity relationship after inspecting
     * the existing Society entity.
     */

    @Column(name = "society_id")
    private Long societyId;

    // =========================================
    // TIMESTAMPS
    // =========================================

    @Column(nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @Column
    private LocalDateTime updatedAt;

    // =========================================
    // CONSTRUCTOR
    // =========================================

    public User() {
    }

    // =========================================
    // PRE-PERSIST
    // =========================================

    @PrePersist
    protected void onCreate() {

        LocalDateTime now = LocalDateTime.now();

        createdAt = now;
        updatedAt = now;

        normalizeEmail();

        if (role == null) {
            role = Role.CUSTOMER;
        }

        if (accountStatus == null) {
            accountStatus = AccountStatus.ACTIVE;
        }
    }

    // =========================================
    // PRE-UPDATE
    // =========================================

    @PreUpdate
    protected void onUpdate() {

        updatedAt = LocalDateTime.now();

        normalizeEmail();

    }

    // =========================================
    // EMAIL NORMALIZATION
    // =========================================

    private void normalizeEmail() {

        if (email != null) {
            email = email.trim().toLowerCase(Locale.ROOT);
        }

    }

    // =========================================
    // GETTERS AND SETTERS
    // =========================================

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getFullName() {
        return fullName;
    }

    public void setFullName(String fullName) {
        this.fullName = fullName;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getPassword() {
        return password;
    }

    public void setPassword(String password) {
        this.password = password;
    }

    public String getMobileNumber() {
        return mobileNumber;
    }

    public void setMobileNumber(String mobileNumber) {
        this.mobileNumber = mobileNumber;
    }

    public Role getRole() {
        return role;
    }

    public void setRole(Role role) {
        this.role = role;
    }

    public AccountStatus getAccountStatus() {
        return accountStatus;
    }

    public void setAccountStatus(AccountStatus accountStatus) {
        this.accountStatus = accountStatus;
    }

    public Long getSocietyId() {
        return societyId;
    }

    public void setSocietyId(Long societyId) {
        this.societyId = societyId;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }

}
