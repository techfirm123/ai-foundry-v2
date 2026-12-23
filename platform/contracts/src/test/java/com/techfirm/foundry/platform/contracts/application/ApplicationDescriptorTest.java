package com.techfirm.foundry.platform.contracts.application;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.techfirm.foundry.platform.contracts.identity.ApplicationId;
import com.techfirm.foundry.platform.contracts.version.ApplicationVersion;
import org.junit.jupiter.api.Test;

class ApplicationDescriptorTest {

    @Test
    void shouldCreateValidApplicationDescriptor() {
        ApplicationDescriptor descriptor = createDescriptor();

        assertEquals(ApplicationId.of("agentverse"), descriptor.applicationId());
        assertEquals("AgentVerse", descriptor.displayName());
        assertEquals(ApplicationVersion.of("1.0.0"), descriptor.applicationVersion());
        assertEquals(
            ApplicationVersion.of("1.0.0"),
            descriptor.requiredPlatformContractVersion()
        );
    }

    @Test
    void shouldTrimDisplayName() {
        ApplicationDescriptor descriptor = new ApplicationDescriptor(
            ApplicationId.of("agentverse"),
            "  AgentVerse  ",
            ApplicationVersion.of("1.0.0"),
            ApplicationVersion.of("1.0.0")
        );

        assertEquals("AgentVerse", descriptor.displayName());
    }

    @Test
    void shouldRejectNullApplicationId() {
        assertThrows(
            IllegalArgumentException.class,
            () -> new ApplicationDescriptor(
                null,
                "AgentVerse",
                ApplicationVersion.of("1.0.0"),
                ApplicationVersion.of("1.0.0")
            )
        );
    }

    @Test
    void shouldRejectBlankDisplayName() {
        assertThrows(
            IllegalArgumentException.class,
            () -> new ApplicationDescriptor(
                ApplicationId.of("agentverse"),
                " ",
                ApplicationVersion.of("1.0.0"),
                ApplicationVersion.of("1.0.0")
            )
        );
    }

    @Test
    void shouldRejectDisplayNameLongerThanMaximumLength() {
        assertThrows(
            IllegalArgumentException.class,
            () -> new ApplicationDescriptor(
                ApplicationId.of("agentverse"),
                "A".repeat(121),
                ApplicationVersion.of("1.0.0"),
                ApplicationVersion.of("1.0.0")
            )
        );
    }

    @Test
    void shouldRejectNullApplicationVersion() {
        assertThrows(
            IllegalArgumentException.class,
            () -> new ApplicationDescriptor(
                ApplicationId.of("agentverse"),
                "AgentVerse",
                null,
                ApplicationVersion.of("1.0.0")
            )
        );
    }

    @Test
    void shouldRejectNullRequiredPlatformContractVersion() {
        assertThrows(
            IllegalArgumentException.class,
            () -> new ApplicationDescriptor(
                ApplicationId.of("agentverse"),
                "AgentVerse",
                ApplicationVersion.of("1.0.0"),
                null
            )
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
