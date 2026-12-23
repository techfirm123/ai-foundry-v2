package com.techfirm.foundry.platform.contracts.version;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Test;

class ApplicationVersionTest {

    @Test
    void shouldAcceptStandardSemanticVersion() {
        ApplicationVersion version = ApplicationVersion.of("1.2.3");

        assertEquals("1.2.3", version.value());
    }

    @Test
    void shouldAcceptPrereleaseVersion() {
        ApplicationVersion version = ApplicationVersion.of("2.0.0-beta.1");

        assertEquals("2.0.0-beta.1", version.value());
    }

    @Test
    void shouldAcceptBuildMetadata() {
        ApplicationVersion version = ApplicationVersion.of("1.4.2+build.15");

        assertEquals("1.4.2+build.15", version.value());
    }

    @Test
    void shouldAcceptPrereleaseAndBuildMetadata() {
        ApplicationVersion version = ApplicationVersion.of("1.0.0-rc.1+build.5");

        assertEquals("1.0.0-rc.1+build.5", version.value());
    }

    @Test
    void shouldRejectNullVersion() {
        assertThrows(
            IllegalArgumentException.class,
            () -> ApplicationVersion.of(null)
        );
    }

    @Test
    void shouldRejectIncompleteVersion() {
        assertThrows(
            IllegalArgumentException.class,
            () -> ApplicationVersion.of("1.2")
        );
    }

    @Test
    void shouldRejectVersionWithLeadingZeroes() {
        assertThrows(
            IllegalArgumentException.class,
            () -> ApplicationVersion.of("01.2.3")
        );
    }

    @Test
    void shouldRejectVersionWithWhitespace() {
        assertThrows(
            IllegalArgumentException.class,
            () -> ApplicationVersion.of("1.2.3 "));
    }

    @Test
    void shouldRejectEmptyPrereleaseIdentifier() {
        assertThrows(
            IllegalArgumentException.class,
            () -> ApplicationVersion.of("1.2.3-alpha..1")
        );
    }

    @Test
    void shouldRejectNumericPrereleaseIdentifierWithLeadingZeroes() {
        assertThrows(
            IllegalArgumentException.class,
            () -> ApplicationVersion.of("1.2.3-alpha.01")
        );
    }
}
