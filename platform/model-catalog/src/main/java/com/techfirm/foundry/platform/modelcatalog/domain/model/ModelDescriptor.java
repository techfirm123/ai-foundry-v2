package com.techfirm.foundry.platform.modelcatalog.domain.model;

import java.util.Objects;
import java.util.Optional;

public record ModelDescriptor(
    ModelReference reference, String displayName, Optional<String> description) {

  public ModelDescriptor {
    Objects.requireNonNull(reference, "Model reference is required.");
    Objects.requireNonNull(displayName, "Display name is required.");
    Objects.requireNonNull(description, "Description is required.");

    displayName = displayName.trim();

    if (displayName.isEmpty() || displayName.length() > 120) {
      throw new IllegalArgumentException("Display name must contain 1 to 120 characters.");
    }

    description = description.map(String::trim).filter(value -> !value.isEmpty());
  }
}
