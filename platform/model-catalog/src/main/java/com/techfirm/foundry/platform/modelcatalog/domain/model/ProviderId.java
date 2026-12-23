package com.techfirm.foundry.platform.modelcatalog.domain.model;

import java.util.Objects;
import java.util.regex.Pattern;

public record ProviderId(String value) implements Comparable<ProviderId> {

  private static final Pattern FORMAT = Pattern.compile("[a-z][a-z0-9-]{1,63}");

  public ProviderId {
    Objects.requireNonNull(value, "Provider ID is required.");

    if (!FORMAT.matcher(value).matches()) {
      throw new IllegalArgumentException(
          "Provider ID must contain 2 to 64 lowercase letters, numbers, or hyphens and start with a letter.");
    }
  }

  public static ProviderId of(String value) {
    return new ProviderId(value);
  }

  @Override
  public int compareTo(ProviderId other) {
    return value.compareTo(other.value);
  }
}
