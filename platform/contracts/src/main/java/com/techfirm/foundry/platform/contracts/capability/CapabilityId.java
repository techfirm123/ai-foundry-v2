package com.techfirm.foundry.platform.contracts.capability;

import java.util.regex.Pattern;

/**
 * Stable namespaced identifier for a platform capability.
 *
 * <p>Capability IDs use dot-separated lowercase namespaces. Examples include {@code model.invoke},
 * {@code memory.read}, and {@code tool.execute}.
 *
 * <p>A capability ID identifies a capability only. It does not grant permission to invoke that
 * capability.
 *
 * @param value canonical capability identifier
 */
public record CapabilityId(String value) {

  private static final Pattern VALID_CAPABILITY_ID =
      Pattern.compile("^[a-z][a-z0-9]*(?:-[a-z0-9]+)*" + "(?:\\.[a-z][a-z0-9]*(?:-[a-z0-9]+)*)+$");

  private static final int MIN_LENGTH = 3;

  private static final int MAX_LENGTH = 128;

  public CapabilityId {
    if (value == null
        || value.length() < MIN_LENGTH
        || value.length() > MAX_LENGTH
        || !VALID_CAPABILITY_ID.matcher(value).matches()) {
      throw new IllegalArgumentException(
          "Capability ID must be a 3-128 character, " + "dot-separated lowercase identifier.");
    }
  }

  /**
   * Creates a validated capability ID.
   *
   * @param value canonical capability identifier
   * @return capability ID
   */
  public static CapabilityId of(String value) {
    return new CapabilityId(value);
  }
}
