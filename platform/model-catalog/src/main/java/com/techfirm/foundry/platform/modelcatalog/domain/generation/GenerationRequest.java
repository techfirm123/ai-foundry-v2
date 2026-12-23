package com.techfirm.foundry.platform.modelcatalog.domain.generation;

import com.techfirm.foundry.platform.modelcatalog.domain.model.ModelReference;
import java.util.List;
import java.util.Objects;

/** A provider-neutral request to generate a model response. */
public record GenerationRequest(
    ModelReference modelReference, List<ChatMessage> messages, GenerationOptions options) {

  private static final int MAX_MESSAGES = 256;

  public GenerationRequest {
    Objects.requireNonNull(modelReference, "Model reference is required.");
    Objects.requireNonNull(messages, "Messages are required.");
    Objects.requireNonNull(options, "Generation options are required.");

    messages = List.copyOf(messages);

    if (messages.isEmpty()) {
      throw new IllegalArgumentException("At least one conversation message is required.");
    }

    if (messages.size() > MAX_MESSAGES) {
      throw new IllegalArgumentException(
          "A generation request cannot contain more than " + MAX_MESSAGES + " messages.");
    }

    if (messages.stream().noneMatch(message -> message.role() == ChatMessage.Role.USER)) {
      throw new IllegalArgumentException("At least one user message is required.");
    }
  }
}
