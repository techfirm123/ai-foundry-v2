package com.techfirm.foundry.platform.chatorchestration.port.in;

import com.techfirm.foundry.platform.conversations.domain.model.Conversation;
import com.techfirm.foundry.platform.modelcatalog.domain.generation.GenerationFinishReason;
import com.techfirm.foundry.platform.modelcatalog.domain.generation.GenerationUsage;
import java.util.Objects;
import java.util.Optional;

/** Result of a successfully completed chat turn. */
public record ChatTurnResult(
    Conversation conversation,
    GenerationFinishReason finishReason,
    Optional<GenerationUsage> usage) {

  public ChatTurnResult {
    Objects.requireNonNull(conversation, "Conversation is required.");
    Objects.requireNonNull(finishReason, "Generation finish reason is required.");
    Objects.requireNonNull(usage, "Generation usage is required.");
  }
}
