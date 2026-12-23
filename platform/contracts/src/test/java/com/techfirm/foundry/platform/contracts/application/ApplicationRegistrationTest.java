package com.techfirm.foundry.platform.contracts.application;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.techfirm.foundry.platform.contracts.identity.ApplicationId;
import com.techfirm.foundry.platform.contracts.version.ApplicationVersion;
import org.junit.jupiter.api.Test;

class ApplicationRegistrationTest {

    @Test
    void shouldRegisterApplicationInRegisteredState() {
        ApplicationRegistration registration = ApplicationRegistration.register(
            createDescriptor()
        );

        assertEquals(ApplicationStatus.REGISTERED, registration.status());
    }

    @Test
    void shouldEnableRegisteredApplication() {
        ApplicationRegistration registration = ApplicationRegistration.register(
            createDescriptor()
        );

        ApplicationRegistration enabled = registration.enable();

        assertEquals(ApplicationStatus.REGISTERED, registration.status());
        assertEquals(ApplicationStatus.ENABLED, enabled.status());
        assertNotSame(registration, enabled);
    }

    @Test
    void shouldDisableEnabledApplication() {
        ApplicationRegistration registration = ApplicationRegistration.register(
            createDescriptor()
        ).enable();

        ApplicationRegistration disabled = registration.disable();

        assertEquals(ApplicationStatus.DISABLED, disabled.status());
    }

    @Test
    void shouldReenableDisabledApplication() {
        ApplicationRegistration registration = ApplicationRegistration.register(
            createDescriptor()
        ).enable().disable();

        ApplicationRegistration enabled = registration.enable();

        assertEquals(ApplicationStatus.ENABLED, enabled.status());
    }

    @Test
    void shouldRevokeRegisteredApplication() {
        ApplicationRegistration registration = ApplicationRegistration.register(
            createDescriptor()
        );

        ApplicationRegistration revoked = registration.revoke();

        assertEquals(ApplicationStatus.REVOKED, revoked.status());
    }

    @Test
    void shouldRevokeEnabledApplication() {
        ApplicationRegistration registration = ApplicationRegistration.register(
            createDescriptor()
        ).enable();

        ApplicationRegistration revoked = registration.revoke();

        assertEquals(ApplicationStatus.REVOKED, revoked.status());
    }

    @Test
    void shouldRejectEnablingAlreadyEnabledApplication() {
        ApplicationRegistration registration = ApplicationRegistration.register(
            createDescriptor()
        ).enable();

        assertThrows(IllegalStateException.class, registration::enable);
    }

    @Test
    void shouldRejectDisablingRegisteredApplication() {
        ApplicationRegistration registration = ApplicationRegistration.register(
            createDescriptor()
        );

        assertThrows(IllegalStateException.class, registration::disable);
    }

    @Test
    void shouldRejectEnablingRevokedApplication() {
        ApplicationRegistration registration = ApplicationRegistration.register(
            createDescriptor()
        ).revoke();

        assertThrows(IllegalStateException.class, registration::enable);
    }

    @Test
    void shouldRejectDisablingRevokedApplication() {
        ApplicationRegistration registration = ApplicationRegistration.register(
            createDescriptor()
        ).revoke();

        assertThrows(IllegalStateException.class, registration::disable);
    }

    @Test
    void shouldRejectRevokingAlreadyRevokedApplication() {
        ApplicationRegistration registration = ApplicationRegistration.register(
            createDescriptor()
        ).revoke();

        assertThrows(IllegalStateException.class, registration::revoke);
    }

    @Test
    void shouldRejectNullDescriptor() {
        assertThrows(
            IllegalArgumentException.class,
            () -> new ApplicationRegistration(null, ApplicationStatus.REGISTERED)
        );
    }

    @Test
    void shouldRejectNullStatus() {
        assertThrows(
            IllegalArgumentException.class,
            () -> new ApplicationRegistration(createDescriptor(), null)
        );
    }

    private ApplicationDescriptor createDescriptor() {
        return new ApplicationDescriptor(
            ApplicationId.of("agentverse"),
            "AgentVerse",
            ApplicationVersion.of("1.0.0"),
            ApplicationVersion.of("1.0.0")
        );
    }
}
