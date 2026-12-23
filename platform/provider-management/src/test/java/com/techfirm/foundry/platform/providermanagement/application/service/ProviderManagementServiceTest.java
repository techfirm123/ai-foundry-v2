package com.techfirm.foundry.platform.providermanagement.application.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.techfirm.foundry.platform.modelcatalog.domain.model.ProviderId;
import com.techfirm.foundry.platform.providermanagement.domain.exception.DuplicateProviderConfigurationException;
import com.techfirm.foundry.platform.providermanagement.domain.exception.ProviderConfigurationConflictException;
import com.techfirm.foundry.platform.providermanagement.domain.exception.ProviderConfigurationNotFoundException;
import com.techfirm.foundry.platform.providermanagement.domain.model.ProviderConfiguration;
import com.techfirm.foundry.platform.providermanagement.domain.model.ProviderType;
import com.techfirm.foundry.platform.providermanagement.port.out.ProviderConfigurationStore;
import java.net.URI;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class ProviderManagementServiceTest {

  private static final Instant NOW = Instant.parse("2026-12-23T10:00:00Z");
  private static final Instant LATER = Instant.parse("2026-12-23T10:05:00Z");

  private InMemoryProviderConfigurationStore store;
  private ProviderManagementService service;

  @BeforeEach
  void setUp() {
    store = new InMemoryProviderConfigurationStore();
    service = new ProviderManagementService(store, Clock.fixed(LATER, ZoneOffset.UTC));
  }

  @Test
  void registerStoresAndReturnsNewConfiguration() {
    ProviderConfiguration configuration = configuration("ollama-local", "Local Ollama", true);

    ProviderConfiguration registered = service.register(configuration);

    assertEquals(configuration, registered);
    assertEquals(Optional.of(configuration), store.findById(configuration.providerId()));
  }

  @Test
  void registerRejectsDuplicateProviderId() {
    ProviderConfiguration configuration = configuration("ollama-local", "Local Ollama", true);
    service.register(configuration);

    assertThrows(
        DuplicateProviderConfigurationException.class, () -> service.register(configuration));
  }

  @Test
  void registerRejectsConfigurationThatIsNotNew() {
    ProviderConfiguration initial = configuration("ollama-local", "Local Ollama", true);
    ProviderConfiguration revised =
        initial.revise(
            "Renamed Ollama", initial.endpoint(), initial.credentialReference(), true, LATER);

    assertThrows(IllegalArgumentException.class, () -> service.register(revised));
  }

  @Test
  void getReturnsRegisteredConfiguration() {
    ProviderConfiguration configuration = configuration("ollama-local", "Local Ollama", true);
    service.register(configuration);

    assertEquals(configuration, service.get(configuration.providerId()));
  }

  @Test
  void getThrowsWhenProviderDoesNotExist() {
    assertThrows(
        ProviderConfigurationNotFoundException.class,
        () -> service.get(ProviderId.of("ollama-local")));
  }

  @Test
  void listReturnsConfigurationsInProviderIdOrder() {
    ProviderConfiguration second = configuration("zeta-provider", "Zeta", true);
    ProviderConfiguration first = configuration("alpha-provider", "Alpha", true);

    service.register(second);
    service.register(first);

    assertEquals(List.of(first, second), service.list());
  }

  @Test
  void updateReplacesConfigurationWhenRevisionMatches() {
    ProviderConfiguration initial = configuration("ollama-local", "Local Ollama", true);
    service.register(initial);

    ProviderConfiguration replacement =
        initial.revise(
            "Development Ollama",
            Optional.of(URI.create("http://localhost:11434")),
            initial.credentialReference(),
            true,
            LATER);

    ProviderConfiguration updated = service.update(initial.providerId(), 0, replacement);

    assertEquals(replacement, updated);
    assertEquals(Optional.of(replacement), store.findById(initial.providerId()));
  }

  @Test
  void updateRejectsReplacementForDifferentProviderId() {
    ProviderConfiguration initial = configuration("ollama-local", "Local Ollama", true);
    service.register(initial);

    ProviderConfiguration other = configuration("other-provider", "Other", true);
    ProviderConfiguration replacement =
        other.revise("Other Updated", other.endpoint(), other.credentialReference(), true, LATER);

    assertThrows(
        IllegalArgumentException.class, () -> service.update(initial.providerId(), 0, replacement));
  }

  @Test
  void updateRejectsProviderTypeChange() {
    ProviderConfiguration initial = configuration("ollama-local", "Local Ollama", true);
    service.register(initial);

    ProviderConfiguration replacement =
        new ProviderConfiguration(
            initial.providerId(),
            ProviderType.of("openai"),
            "Local Ollama",
            initial.endpoint(),
            initial.credentialReference(),
            true,
            initial.createdAt(),
            LATER,
            1);

    assertThrows(
        IllegalArgumentException.class, () -> service.update(initial.providerId(), 0, replacement));
  }

  @Test
  void updateRejectsIncorrectReplacementRevision() {
    ProviderConfiguration initial = configuration("ollama-local", "Local Ollama", true);
    service.register(initial);

    ProviderConfiguration replacement =
        new ProviderConfiguration(
            initial.providerId(),
            initial.providerType(),
            "Renamed Ollama",
            initial.endpoint(),
            initial.credentialReference(),
            true,
            initial.createdAt(),
            LATER,
            2);

    assertThrows(
        IllegalArgumentException.class, () -> service.update(initial.providerId(), 0, replacement));
  }

  @Test
  void updateRejectsChangedCreationTimestamp() {
    ProviderConfiguration initial = configuration("ollama-local", "Local Ollama", true);
    service.register(initial);

    ProviderConfiguration replacement =
        new ProviderConfiguration(
            initial.providerId(),
            initial.providerType(),
            "Renamed Ollama",
            initial.endpoint(),
            initial.credentialReference(),
            true,
            initial.createdAt().minusSeconds(1),
            LATER,
            1);

    assertThrows(
        IllegalArgumentException.class, () -> service.update(initial.providerId(), 0, replacement));
  }

  @Test
  void updateRejectsStaleRevision() {
    ProviderConfiguration initial = configuration("ollama-local", "Local Ollama", true);
    service.register(initial);

    ProviderConfiguration firstReplacement =
        initial.revise(
            "First update", initial.endpoint(), initial.credentialReference(), true, LATER);
    service.update(initial.providerId(), 0, firstReplacement);

    ProviderConfiguration staleReplacement =
        initial.revise(
            "Stale update", initial.endpoint(), initial.credentialReference(), true, LATER);

    assertThrows(
        ProviderConfigurationConflictException.class,
        () -> service.update(initial.providerId(), 0, staleReplacement));
  }

  @Test
  void updateRejectsNegativeExpectedRevision() {
    ProviderConfiguration initial = configuration("ollama-local", "Local Ollama", true);
    service.register(initial);

    ProviderConfiguration replacement =
        initial.revise("Updated", initial.endpoint(), initial.credentialReference(), true, LATER);

    assertThrows(
        IllegalArgumentException.class,
        () -> service.update(initial.providerId(), -1, replacement));
  }

  @Test
  void setEnabledDisablesProviderAndIncrementsRevision() {
    ProviderConfiguration initial = configuration("ollama-local", "Local Ollama", true);
    service.register(initial);

    ProviderConfiguration disabled = service.setEnabled(initial.providerId(), 0, false);

    assertFalse(disabled.enabled());
    assertEquals(1, disabled.revision());
    assertEquals(Optional.of(disabled), store.findById(initial.providerId()));
  }

  @Test
  void setEnabledEnablesProviderAndIncrementsRevision() {
    ProviderConfiguration initial = configuration("ollama-local", "Local Ollama", false);
    service.register(initial);

    ProviderConfiguration enabled = service.setEnabled(initial.providerId(), 0, true);

    assertTrue(enabled.enabled());
    assertEquals(1, enabled.revision());
  }

  @Test
  void setEnabledIsIdempotentWhenStateAlreadyMatches() {
    ProviderConfiguration initial = configuration("ollama-local", "Local Ollama", true);
    service.register(initial);

    ProviderConfiguration unchanged = service.setEnabled(initial.providerId(), 0, true);

    assertEquals(initial, unchanged);
    assertEquals(0, unchanged.revision());
  }

  @Test
  void setEnabledRejectsStaleRevision() {
    ProviderConfiguration initial = configuration("ollama-local", "Local Ollama", true);
    service.register(initial);

    service.setEnabled(initial.providerId(), 0, false);

    assertThrows(
        ProviderConfigurationConflictException.class,
        () -> service.setEnabled(initial.providerId(), 0, true));
  }

  private static ProviderConfiguration configuration(
      String providerId, String displayName, boolean enabled) {

    return ProviderConfiguration.create(
        ProviderId.of(providerId),
        ProviderType.of("ollama"),
        displayName,
        Optional.of(URI.create("http://localhost:11434")),
        Optional.empty(),
        enabled,
        NOW);
  }

  private static final class InMemoryProviderConfigurationStore
      implements ProviderConfigurationStore {

    private final List<ProviderConfiguration> configurations = new ArrayList<>();

    @Override
    public Optional<ProviderConfiguration> findById(ProviderId providerId) {
      return configurations.stream()
          .filter(configuration -> configuration.providerId().equals(providerId))
          .findFirst();
    }

    @Override
    public List<ProviderConfiguration> findAll() {
      return configurations.stream()
          .sorted(Comparator.comparing(ProviderConfiguration::providerId))
          .toList();
    }

    @Override
    public boolean createIfAbsent(ProviderConfiguration configuration) {
      if (findById(configuration.providerId()).isPresent()) {
        return false;
      }

      configurations.add(configuration);
      return true;
    }

    @Override
    public boolean replaceIfUnchanged(ProviderConfiguration replacement, long expectedRevision) {

      Optional<ProviderConfiguration> existing = findById(replacement.providerId());

      if (existing.isEmpty() || existing.get().revision() != expectedRevision) {
        return false;
      }

      configurations.remove(existing.get());
      configurations.add(replacement);
      return true;
    }
  }
}
