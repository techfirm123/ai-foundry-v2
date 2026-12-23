package com.techfirm.foundry.platform.contracts.application;

/**
 * Represents the platform registration state of an application.
 *
 * <p>Registration is immutable. Lifecycle changes produce a new
 * registration value and enforce the allowed state transitions.
 *
 * <p>This type does not perform authentication, authorization,
 * persistence, or compatibility negotiation.
 *
 * @param descriptor application metadata
 * @param status current registration status
 */
public record ApplicationRegistration(
    ApplicationDescriptor descriptor,
    ApplicationStatus status
) {

    public ApplicationRegistration {
        if (descriptor == null) {
            throw new IllegalArgumentException("Application descriptor is required.");
        }

        if (status == null) {
            throw new IllegalArgumentException("Application status is required.");
        }
    }

    /**
     * Creates a new registration in the REGISTERED state.
     *
     * @param descriptor application metadata
     * @return initial application registration
     */
    public static ApplicationRegistration register(ApplicationDescriptor descriptor) {
        return new ApplicationRegistration(descriptor, ApplicationStatus.REGISTERED);
    }

    /**
     * Enables a registered or disabled application.
     *
     * @return updated registration
     */
    public ApplicationRegistration enable() {
        return transitionTo(ApplicationStatus.ENABLED);
    }

    /**
     * Temporarily disables an enabled application.
     *
     * @return updated registration
     */
    public ApplicationRegistration disable() {
        return transitionTo(ApplicationStatus.DISABLED);
    }

    /**
     * Permanently revokes an application registration.
     *
     * @return updated registration
     */
    public ApplicationRegistration revoke() {
        return transitionTo(ApplicationStatus.REVOKED);
    }

    private ApplicationRegistration transitionTo(ApplicationStatus target) {
        boolean allowed = switch (status) {
            case REGISTERED -> target == ApplicationStatus.ENABLED
                || target == ApplicationStatus.REVOKED;
            case ENABLED -> target == ApplicationStatus.DISABLED
                || target == ApplicationStatus.REVOKED;
            case DISABLED -> target == ApplicationStatus.ENABLED
                || target == ApplicationStatus.REVOKED;
            case REVOKED -> false;
        };

        if (!allowed) {
            throw new IllegalStateException(
                "Application registration cannot transition from "
                    + status + " to " + target + "."
            );
        }

        return new ApplicationRegistration(descriptor, target);
    }
}
