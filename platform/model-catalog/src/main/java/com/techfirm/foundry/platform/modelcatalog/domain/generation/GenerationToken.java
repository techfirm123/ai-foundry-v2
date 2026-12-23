package com.techfirm.foundry.platform.modelcatalog.domain.generation;

import java.util.Objects;

/** A text delta emitted during streaming generation. */
public record GenerationToken(String text) implements GenerationEvent {

  public GenerationToken {
    Objects.requireNonNull(text, "Generated text is required.");

    if (text.isEmpty()) {
      throw new IllegalArgumentException("Generated text must not be empty.");
    }
  }
}
