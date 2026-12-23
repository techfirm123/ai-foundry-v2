package com.techfirm.foundry.platform.contracts.identity;

import java.util.UUID;

/**
 * Opaque identifier for a Foundry platform user.
 *
 * <p>A user ID identifies a platform principal. It does not by itself prove authentication or grant
 * access to any resource.
 *
 * @param value UUID value
 */
public record UserId(UUID value) {

  public UserId {
    if (value == null) {
      throw new IllegalArgumentException("User ID is required.");
    }
  }

  /**
   * Creates a user ID from a UUID.
   *
   * @param value UUID value
   * @return user ID
   */
  public static UserId of(UUID value) {
    return new UserId(value);
  }

  /**
   * Parses a canonical UUID string.
   *
   * @param value canonical UUID string
   * @return user ID
   */
  public static UserId parse(String value) {
    if (value == null) {
      throw new IllegalArgumentException("User ID is required.");
    }

    try {
      UUID uuid = UUID.fromString(value);
      if (!uuid.toString().equals(value)) {
        throw new IllegalArgumentException("User ID must be a canonical UUID.");
      }
      return new UserId(uuid);
    } catch (IllegalArgumentException exception) {
      throw new IllegalArgumentException("User ID must be a canonical UUID.", exception);
    }
  }
}
