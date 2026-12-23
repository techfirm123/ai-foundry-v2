package com.techfirm.foundry.platform.chatorchestration.port.in;

import com.techfirm.foundry.platform.modelcatalog.domain.generation.GenerationFinishReason;
import com.techfirm.foundry.platform.modelcatalog.domain.generation.GenerationUsage;
import java.util.Objects;
import java.util.Optional;

/** Final event emitted after the assistant response has been persisted. */
public record ChatCompleted(
    String conversationId,
    long conversationRevision,
    GenerationFinishReason finishReason,
    Optional<GenerationUsage> usage)
    implements ChatStreamEvent {

  public ChatCompleted {
    Objects.requireNonNull(conversationId, "Conversation ID is required.");
    Objects.requireNonNull(finishReason, "Finish reason is required.");
    Objects.requireNonNull(usage, "Usage is required.");

    if (conversationRevision < 0) {
      throw new IllegalArgumentException("Conversation revision cannot be negative.");
    }
  }
}
