package com.techfirm.foundry.platform.providermanagement.domain.model;

import java.util.Objects;
import java.util.UUID;

/**
 * Opaque reference to a credential stored by an external secret store.
 *
 * <p>This value is not a credential and must never contain a secret.
 */
public record CredentialReference(UUID value) {

  public CredentialReference {
    Objects.requireNonNull(value, "Credential reference is required.");
  }

  public static CredentialReference create() {
    return new CredentialReference(UUID.randomUUID());
  }

  public static CredentialReference of(UUID value) {
    return new CredentialReference(value);
  }

  public static CredentialReference parse(String value) {
    Objects.requireNonNull(value, "Credential reference is required.");
    return new CredentialReference(UUID.fromString(value));
  }

  @Override
  public String toString() {
    return value.toString();
  }
}
