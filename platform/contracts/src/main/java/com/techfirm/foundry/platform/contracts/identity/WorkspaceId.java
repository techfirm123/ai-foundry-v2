package com.techfirm.foundry.platform.contracts.identity;

import java.util.UUID;

/**
 * Opaque identifier for a Foundry workspace.
 *
 * <p>Workspace IDs are platform-generated identities. They are not workspace names, slugs, or
 * authorization credentials.
 *
 * @param value UUID value
 */
public record WorkspaceId(UUID value) {

  public WorkspaceId {
    if (value == null) {
      throw new IllegalArgumentException("Workspace ID is required.");
    }
  }

  /**
   * Creates a workspace ID from a UUID.
   *
   * @param value UUID value
   * @return workspace ID
   */
  public static WorkspaceId of(UUID value) {
    return new WorkspaceId(value);
  }

  /**
   * Parses a canonical UUID string.
   *
   * @param value canonical UUID string
   * @return workspace ID
   */
  public static WorkspaceId parse(String value) {
    return new WorkspaceId(parseCanonicalUuid(value, "Workspace ID"));
  }

  private static UUID parseCanonicalUuid(String value, String label) {
    if (value == null) {
      throw new IllegalArgumentException(label + " is required.");
    }

    try {
      UUID uuid = UUID.fromString(value);
      if (!uuid.toString().equals(value)) {
        throw new IllegalArgumentException(label + " must be a canonical UUID.");
      }
      return uuid;
    } catch (IllegalArgumentException exception) {
      throw new IllegalArgumentException(label + " must be a canonical UUID.", exception);
    }
  }
}
