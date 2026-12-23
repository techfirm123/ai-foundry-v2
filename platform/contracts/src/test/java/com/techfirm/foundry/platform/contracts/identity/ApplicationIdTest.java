
package com.techfirm.foundry.platform.contracts.identity;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Test;

class ApplicationIdTest {

    @Test
    void shouldCreateApplicationIdForSimpleIdentifier() {
        ApplicationId applicationId = ApplicationId.of("agentverse");

        assertEquals("agentverse", applicationId.value());
    }

    @Test
    void shouldCreateApplicationIdWithHyphenatedIdentifier() {
        ApplicationId applicationId = ApplicationId.of("foundry-studio");

        assertEquals("foundry-studio", applicationId.value());
    }

    @Test
    void shouldAllowNumbersAfterInitialLetter() {
        ApplicationId applicationId = ApplicationId.of("research-os2");

        assertEquals("research-os2", applicationId.value());
    }

    @Test
    void shouldRejectNullIdentifier() {
        assertThrows(
            IllegalArgumentException.class,
            () -> ApplicationId.of(null)
        );
    }

    @Test
    void shouldRejectBlankIdentifier() {
        assertThrows(
            IllegalArgumentException.class,
            () -> ApplicationId.of("")
        );
    }

    @Test
    void shouldRejectUppercaseCharacters() {
        assertThrows(
            IllegalArgumentException.class,
            () -> ApplicationId.of("AgentVerse")
        );
    }

    @Test
    void shouldRejectLeadingHyphen() {
        assertThrows(
            IllegalArgumentException.class,
            () -> ApplicationId.of("-agentverse")
        );
    }

    @Test
    void shouldRejectTrailingHyphen() {
        assertThrows(
            IllegalArgumentException.class,
            () -> ApplicationId.of("agentverse-")
        );
    }

    @Test
    void shouldRejectConsecutiveHyphens() {
        assertThrows(
            IllegalArgumentException.class,
            () -> ApplicationId.of("agent--verse")
        );
    }

    @Test
    void shouldRejectWhitespace() {
        assertThrows(
            IllegalArgumentException.class,
            () -> ApplicationId.of("agent verse")
        );
    }

    @Test
    void shouldRejectUnderscores() {
        assertThrows(
            IllegalArgumentException.class,
            () -> ApplicationId.of("agent_verse")
        );
    }

    @Test
    void shouldRejectIdentifierShorterThanMinimumLength() {
        assertThrows(
            IllegalArgumentException.class,
            () -> ApplicationId.of("a")
        );
    }

    @Test
    void shouldRejectIdentifierLongerThanMaximumLength() {
        String identifier = "a".repeat(65);

        assertThrows(
            IllegalArgumentException.class,
            () -> ApplicationId.of(identifier)
        );
    }
}
