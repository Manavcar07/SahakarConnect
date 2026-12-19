
package com.sahakarconnect.dto;

import java.time.LocalDateTime;

public class FederationUserResponse {

    private Long id;
    private String fullName;
    private String email;
    private String mobileNumber;
    private String role;
    private String accountStatus;
    private Long societyId;
    private LocalDateTime createdAt;

    public FederationUserResponse(
            Long id,
            String fullName,
            String email,
            String mobileNumber,
            String role,
            String accountStatus,
            Long societyId,
            LocalDateTime createdAt) {

        this.id = id;
        this.fullName = fullName;
        this.email = email;
        this.mobileNumber = mobileNumber;
        this.role = role;
        this.accountStatus = accountStatus;
        this.societyId = societyId;
        this.createdAt = createdAt;
    }

    public Long getId() {
        return id;
    }

    public String getFullName() {
        return fullName;
    }

    public String getEmail() {
        return email;
    }

    public String getMobileNumber() {
        return mobileNumber;
    }

    public String getRole() {
        return role;
    }

    public String getAccountStatus() {
        return accountStatus;
    }

    public Long getSocietyId() {
        return societyId;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }
}
