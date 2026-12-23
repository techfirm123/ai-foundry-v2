package com.techfirm.foundry.platform.modelcatalog.domain.generation;

import com.techfirm.foundry.platform.modelcatalog.domain.model.ModelReference;
import java.util.Objects;
import java.util.Optional;

/** Completed response from a model generation request. */
public record GenerationResult(
    ModelReference modelReference,
    String content,
    GenerationFinishReason finishReason,
    Optional<GenerationUsage> usage) {

  public GenerationResult {
    Objects.requireNonNull(modelReference, "Model reference is required.");
    Objects.requireNonNull(content, "Generated content is required.");
    Objects.requireNonNull(finishReason, "Finish reason is required.");
    Objects.requireNonNull(usage, "Usage is required.");

    if (content.length() > 1_000_000) {
      throw new IllegalArgumentException("Generated content exceeds the maximum length.");
    }
  }
}
