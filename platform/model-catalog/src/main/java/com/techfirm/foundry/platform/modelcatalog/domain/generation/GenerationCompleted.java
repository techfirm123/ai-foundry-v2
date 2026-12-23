package com.techfirm.foundry.platform.modelcatalog.domain.generation;

import java.util.Objects;
import java.util.Optional;

/** Final event emitted when streaming generation completes successfully. */
public record GenerationCompleted(
    GenerationFinishReason finishReason, Optional<GenerationUsage> usage)
    implements GenerationEvent {

  public GenerationCompleted {
    Objects.requireNonNull(finishReason, "Finish reason is required.");
    Objects.requireNonNull(usage, "Usage is required.");
  }
}
