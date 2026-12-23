package com.techfirm.foundry.platform.providermanagement.domain.model;

import java.util.Objects;
import java.util.regex.Pattern;

/**
 * Identifies the integration type implemented by a provider adapter.
 *
 * <p>Examples include ollama, openai and anthropic.
 */
public record ProviderType(String value) {

  private static final Pattern FORMAT = Pattern.compile("[a-z][a-z0-9-]{1,63}");

  public ProviderType {
    Objects.requireNonNull(value, "Provider type is required.");

    if (!FORMAT.matcher(value).matches()) {
      throw new IllegalArgumentException(
          "Provider type must contain 2 to 64 lowercase letters, numbers, or hyphens and start with a letter.");
    }
  }

  public static ProviderType of(String value) {
    return new ProviderType(value);
  }
}
