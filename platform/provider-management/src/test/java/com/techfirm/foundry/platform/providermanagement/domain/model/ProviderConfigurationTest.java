package com.techfirm.foundry.platform.providermanagement.domain.model;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.techfirm.foundry.platform.modelcatalog.domain.model.ProviderId;
import java.net.URI;
import java.time.Instant;
import java.util.Optional;
import org.junit.jupiter.api.Test;

class ProviderConfigurationTest {

  private static final Instant NOW = Instant.parse("2026-12-23T12:00:00Z");

  @Test
  void createsConfigurationWithInitialRevision() {
    ProviderConfiguration configuration =
        ProviderConfiguration.create(
            ProviderId.of("ollama-local"),
            ProviderType.of("ollama"),
            "Local Ollama",
            Optional.of(URI.create("http://127.0.0.1:11434")),
            Optional.empty(),
            true,
            NOW);

    assertEquals(ProviderId.of("ollama-local"), configuration.providerId());
    assertEquals(ProviderType.of("ollama"), configuration.providerType());
    assertEquals("Local Ollama", configuration.displayName());
    assertTrue(configuration.enabled());
    assertEquals(0, configuration.revision());
    assertEquals(NOW, configuration.createdAt());
    assertEquals(NOW, configuration.updatedAt());
  }

  @Test
  void trimsDisplayName() {
    ProviderConfiguration configuration = createConfiguration("  Local Ollama  ");

    assertEquals("Local Ollama", configuration.displayName());
  }

  @Test
  void revisesConfigurationAndIncrementsRevision() {
    ProviderConfiguration original = createConfiguration("Local Ollama");
    Instant updatedAt = NOW.plusSeconds(30);

    ProviderConfiguration revised =
        original.revise(
            "Development Ollama",
            Optional.of(URI.create("http://localhost:11434")),
            Optional.of(CredentialReference.create()),
            false,
            updatedAt);

    assertEquals("Development Ollama", revised.displayName());
    assertEquals(URI.create("http://localhost:11434"), revised.endpoint().orElseThrow());
    assertTrue(revised.credentialReference().isPresent());
    assertFalse(revised.enabled());
    assertEquals(1, revised.revision());
    assertEquals(original.createdAt(), revised.createdAt());
    assertEquals(updatedAt, revised.updatedAt());
  }

  @Test
  void canEnableOrDisableProvider() {
    ProviderConfiguration original = createConfiguration("Local Ollama");

    ProviderConfiguration disabled = original.withEnabled(false, NOW.plusSeconds(1));

    assertFalse(disabled.enabled());
    assertEquals(1, disabled.revision());
  }

  @Test
  void rejectsEndpointWithoutAbsoluteHttpScheme() {
    assertThrows(
        IllegalArgumentException.class,
        () ->
            ProviderConfiguration.create(
                ProviderId.of("ollama-local"),
                ProviderType.of("ollama"),
                "Local Ollama",
                Optional.of(URI.create("localhost:11434")),
                Optional.empty(),
                true,
                NOW));
  }

  @Test
  void rejectsEndpointWithEmbeddedCredentials() {
    assertThrows(
        IllegalArgumentException.class,
        () ->
            ProviderConfiguration.create(
                ProviderId.of("ollama-local"),
                ProviderType.of("ollama"),
                "Local Ollama",
                Optional.of(URI.create("https://user:secret@example.com")),
                Optional.empty(),
                true,
                NOW));
  }

  @Test
  void rejectsEndpointWithUnsupportedScheme() {
    assertThrows(
        IllegalArgumentException.class,
        () ->
            ProviderConfiguration.create(
                ProviderId.of("ollama-local"),
                ProviderType.of("ollama"),
                "Local Ollama",
                Optional.of(URI.create("ftp://example.com")),
                Optional.empty(),
                true,
                NOW));
  }

  @Test
  void rejectsTimestampMovingBackwards() {
    ProviderConfiguration original = createConfiguration("Local Ollama");

    assertThrows(
        IllegalArgumentException.class,
        () ->
            original.revise(
                "Updated Ollama",
                original.endpoint(),
                original.credentialReference(),
                true,
                NOW.minusSeconds(1)));
  }

  @Test
  void rejectsInvalidProviderType() {
    assertThrows(IllegalArgumentException.class, () -> ProviderType.of("OpenAI"));
  }

  @Test
  void credentialReferenceIsAnOpaqueUuid() {
    CredentialReference reference = CredentialReference.create();

    assertEquals(reference.value(), CredentialReference.parse(reference.toString()).value());
  }

  private static ProviderConfiguration createConfiguration(String displayName) {
    return ProviderConfiguration.create(
        ProviderId.of("ollama-local"),
        ProviderType.of("ollama"),
        displayName,
        Optional.of(URI.create("http://127.0.0.1:11434")),
        Optional.empty(),
        true,
        NOW);
  }
}
