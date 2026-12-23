package com.techfirm.foundry.platform.contracts.application;

import com.techfirm.foundry.platform.contracts.identity.ApplicationId;
import com.techfirm.foundry.platform.contracts.version.ApplicationVersion;

/**
 * Describes an application that can integrate with the Foundry platform.
 *
 * <p>This descriptor is metadata. Supplying one does not authenticate
 * an application, register it, or grant it capabilities.
 *
 * @param applicationId stable application identifier
 * @param displayName human-readable application name
 * @param applicationVersion application release version
 * @param requiredPlatformContractVersion exact platform contract version
 *                                    required by the application
 */
public record ApplicationDescriptor(
    ApplicationId applicationId,
    String displayName,
    ApplicationVersion applicationVersion,
    ApplicationVersion requiredPlatformContractVersion
) {

    private static final int MAX_DISPLAY_NAME_LENGTH = 120;

    public ApplicationDescriptor {
        if (applicationId == null) {
            throw new IllegalArgumentException("Application ID is required.");
        }

        if (displayName == null || displayName.isBlank()) {
            throw new IllegalArgumentException("Application display name is required.");
        }

        displayName = displayName.strip();

        if (displayName.length() > MAX_DISPLAY_NAME_LENGTH) {
            throw new IllegalArgumentException(
                "Application display name must not exceed 120 characters."
            );
        }

        if (applicationVersion == null) {
            throw new IllegalArgumentException("Application version is required.");
        }

        if (requiredPlatformContractVersion == null) {
            throw new IllegalArgumentException(
                "Required platform contract version is required."
            );
        }
    }
}
