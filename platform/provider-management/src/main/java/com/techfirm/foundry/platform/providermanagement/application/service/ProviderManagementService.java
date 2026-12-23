package com.techfirm.foundry.platform.providermanagement.application.service;

import com.techfirm.foundry.platform.modelcatalog.domain.model.ProviderId;
import com.techfirm.foundry.platform.providermanagement.domain.exception.DuplicateProviderConfigurationException;
import com.techfirm.foundry.platform.providermanagement.domain.exception.ProviderConfigurationConflictException;
import com.techfirm.foundry.platform.providermanagement.domain.exception.ProviderConfigurationNotFoundException;
import com.techfirm.foundry.platform.providermanagement.domain.model.ProviderConfiguration;
import com.techfirm.foundry.platform.providermanagement.port.in.ProviderManagement;
import com.techfirm.foundry.platform.providermanagement.port.out.ProviderConfigurationStore;
import java.time.Clock;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;

/** Application service implementing provider configuration management use cases. */
public final class ProviderManagementService implements ProviderManagement {

  private final ProviderConfigurationStore store;
  private final Clock clock;

  public ProviderManagementService(ProviderConfigurationStore store, Clock clock) {
    this.store = Objects.requireNonNull(store, "Provider configuration store is required.");
    this.clock = Objects.requireNonNull(clock, "Clock is required.");
  }

  @Override
  public ProviderConfiguration register(ProviderConfiguration configuration) {
    Objects.requireNonNull(configuration, "Provider configuration is required.");

    if (configuration.revision() != 0
        || !configuration.createdAt().equals(configuration.updatedAt())) {
      throw new IllegalArgumentException(
          "A new provider configuration must have revision zero and matching timestamps.");
    }

    if (!store.createIfAbsent(configuration)) {
      throw new DuplicateProviderConfigurationException(configuration.providerId());
    }

    return configuration;
  }

  @Override
  public ProviderConfiguration get(ProviderId providerId) {
    Objects.requireNonNull(providerId, "Provider ID is required.");

    return store
        .findById(providerId)
        .orElseThrow(() -> new ProviderConfigurationNotFoundException(providerId));
  }

  @Override
  public List<ProviderConfiguration> list() {
    return store.findAll().stream()
        .map(
            configuration ->
                Objects.requireNonNull(
                    configuration, "Provider configuration store returned a null entry."))
        .sorted(Comparator.comparing(ProviderConfiguration::providerId))
        .toList();
  }

  @Override
  public ProviderConfiguration update(
      ProviderId providerId, long expectedRevision, ProviderConfiguration replacement) {

    Objects.requireNonNull(providerId, "Provider ID is required.");
    Objects.requireNonNull(replacement, "Replacement configuration is required.");

    if (expectedRevision < 0) {
      throw new IllegalArgumentException("Expected revision cannot be negative.");
    }

    ProviderConfiguration current = get(providerId);

    if (current.revision() != expectedRevision) {
      throw new ProviderConfigurationConflictException(providerId);
    }

    validateReplacement(providerId, expectedRevision, current, replacement);

    if (!store.replaceIfUnchanged(replacement, expectedRevision)) {
      throw new ProviderConfigurationConflictException(providerId);
    }

    return replacement;
  }

  @Override
  public ProviderConfiguration setEnabled(
      ProviderId providerId, long expectedRevision, boolean enabled) {

    Objects.requireNonNull(providerId, "Provider ID is required.");

    if (expectedRevision < 0) {
      throw new IllegalArgumentException("Expected revision cannot be negative.");
    }

    ProviderConfiguration current = get(providerId);

    if (current.revision() != expectedRevision) {
      throw new ProviderConfigurationConflictException(providerId);
    }

    if (current.enabled() == enabled) {
      return current;
    }

    ProviderConfiguration replacement = current.withEnabled(enabled, clock.instant());

    if (!store.replaceIfUnchanged(replacement, expectedRevision)) {
      throw new ProviderConfigurationConflictException(providerId);
    }

    return replacement;
  }

  private static void validateReplacement(
      ProviderId providerId,
      long expectedRevision,
      ProviderConfiguration current,
      ProviderConfiguration replacement) {

    if (!replacement.providerId().equals(providerId)) {
      throw new IllegalArgumentException(
          "Replacement provider ID must match the requested provider ID.");
    }

    if (!replacement.providerType().equals(current.providerType())) {
      throw new IllegalArgumentException("Provider type cannot be changed after registration.");
    }

    if (replacement.revision() != expectedRevision + 1) {
      throw new IllegalArgumentException(
          "Replacement revision must be exactly one greater than the expected revision.");
    }

    if (!replacement.createdAt().equals(current.createdAt())) {
      throw new IllegalArgumentException(
          "Provider configuration creation timestamp cannot be changed.");
    }

    if (replacement.updatedAt().isBefore(current.updatedAt())) {
      throw new IllegalArgumentException(
          "Provider configuration update timestamp cannot move backwards.");
    }
  }
}
