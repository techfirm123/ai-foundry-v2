package com.techfirm.foundry.platform.contracts.application;

/**
 * Lifecycle status of an application registration.
 */
public enum ApplicationStatus {

    /**
     * The application has been registered but is not enabled.
     */
    REGISTERED,

    /**
     * The application is enabled for platform integration.
     */
    ENABLED,

    /**
     * The application is temporarily disabled.
     */
    DISABLED,

    /**
     * The application registration has been revoked permanently.
     */
    REVOKED
}
