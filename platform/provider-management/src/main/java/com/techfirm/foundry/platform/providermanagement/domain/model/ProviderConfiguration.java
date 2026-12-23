package com.techfirm.foundry.platform.providermanagement.domain.model;

import com.techfirm.foundry.platform.modelcatalog.domain.model.ProviderId;
import java.net.URI;
import java.time.Instant;
import java.util.Objects;
import java.util.Optional;

/**
 * Persistable, provider-neutral configuration for one provider instance.
 *
 * <p>Credentials are represented only by opaque references. Secret material must be stored outside
 * the provider configuration database.
 */
public record ProviderConfiguration(
    ProviderId providerId,
    ProviderType providerType,
    String displayName,
    Optional<URI> endpoint,
    Optional<CredentialReference> credentialReference,
    boolean enabled,
    Instant createdAt,
    Instant updatedAt,
    long revision) {

  public ProviderConfiguration {
    Objects.requireNonNull(providerId, "Provider ID is required.");
    Objects.requireNonNull(providerType, "Provider type is required.");
    Objects.requireNonNull(displayName, "Display name is required.");
    Objects.requireNonNull(endpoint, "Endpoint is required.");
    Objects.requireNonNull(credentialReference, "Credential reference is required.");
    Objects.requireNonNull(createdAt, "Creation timestamp is required.");
    Objects.requireNonNull(updatedAt, "Update timestamp is required.");

    displayName = displayName.trim();

    if (displayName.isEmpty() || displayName.length() > 120) {
      throw new IllegalArgumentException("Display name must contain 1 to 120 characters.");
    }

    endpoint.ifPresent(ProviderConfiguration::validateEndpoint);

    if (updatedAt.isBefore(createdAt)) {
      throw new IllegalArgumentException("Update timestamp cannot precede creation timestamp.");
    }

    if (revision < 0) {
      throw new IllegalArgumentException("Revision cannot be negative.");
    }
  }

  public static ProviderConfiguration create(
      ProviderId providerId,
      ProviderType providerType,
      String displayName,
      Optional<URI> endpoint,
      Optional<CredentialReference> credentialReference,
      boolean enabled,
      Instant now) {

    Objects.requireNonNull(now, "Creation timestamp is required.");

    return new ProviderConfiguration(
        providerId, providerType, displayName, endpoint, credentialReference, enabled, now, now, 0);
  }

  public ProviderConfiguration revise(
      String newDisplayName,
      Optional<URI> newEndpoint,
      Optional<CredentialReference> newCredentialReference,
      boolean newEnabled,
      Instant now) {

    Objects.requireNonNull(now, "Update timestamp is required.");

    if (now.isBefore(updatedAt)) {
      throw new IllegalArgumentException("Update timestamp cannot move backwards.");
    }

    return new ProviderConfiguration(
        providerId,
        providerType,
        newDisplayName,
        newEndpoint,
        newCredentialReference,
        newEnabled,
        createdAt,
        now,
        revision + 1);
  }

  public ProviderConfiguration withEnabled(boolean newEnabled, Instant now) {
    return revise(displayName, endpoint, credentialReference, newEnabled, now);
  }

  private static void validateEndpoint(URI endpoint) {
    String scheme = endpoint.getScheme();

    if (!endpoint.isAbsolute()
        || endpoint.getHost() == null
        || scheme == null
        || (!scheme.equalsIgnoreCase("http") && !scheme.equalsIgnoreCase("https"))) {
      throw new IllegalArgumentException(
          "Provider endpoint must be an absolute HTTP or HTTPS URI.");
    }

    if (endpoint.getUserInfo() != null) {
      throw new IllegalArgumentException(
          "Provider endpoint must not contain embedded credentials.");
    }

    if (endpoint.getFragment() != null) {
      throw new IllegalArgumentException("Provider endpoint must not contain a URI fragment.");
    }
  }
}
