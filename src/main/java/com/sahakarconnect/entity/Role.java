
package com.sahakarconnect.entity;

public enum Role {

    // =========================================
    // STANDARDIZED APPLICATION ROLES
    // =========================================

    CUSTOMER,
    WORKER,
    SOCIETY_ADMIN,
    FEDERATION_ADMIN,

    // =========================================
    // LEGACY ROLES
    // Temporary backward compatibility only.
    // These roles must not receive new permissions.
    // =========================================

    SOCIETY_MEMBER,
    SECRETARY,
    ADMIN;

    // =========================================
    // PUBLIC REGISTRATION VALIDATION
    // =========================================

    /**
     * Only CUSTOMER and WORKER can register
     * through public registration.
     *
     * Admin roles must be provisioned through
     * authorized backend processes.
     */
    public boolean isAllowedForPublicRegistration() {

        return this == CUSTOMER || this == WORKER;

    }

    // =========================================
    // FEDERATION ADMIN CHECK
    // =========================================

    /**
     * Only the standardized FEDERATION_ADMIN
     * role represents federation-level access.
     *
     * Legacy ADMIN is intentionally excluded.
     */
    public boolean isFederationAdmin() {

        return this == FEDERATION_ADMIN;

    }

    // =========================================
    // SOCIETY ADMIN CHECK
    // =========================================

    public boolean isSocietyAdmin() {

        return this == SOCIETY_ADMIN;

    }

    // =========================================
    // LEGACY ROLE CHECK
    // =========================================

    public boolean isLegacyRole() {

        return this == SOCIETY_MEMBER
                || this == SECRETARY
                || this == ADMIN;

    }

}
