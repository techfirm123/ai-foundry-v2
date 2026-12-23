package com.techfirm.foundry.platform.chatorchestration.port.in;

import com.techfirm.foundry.platform.conversations.domain.model.ConversationId;
import com.techfirm.foundry.platform.modelcatalog.domain.generation.ChatMessage;
import com.techfirm.foundry.platform.modelcatalog.domain.generation.GenerationOptions;
import com.techfirm.foundry.platform.modelcatalog.domain.model.ModelReference;
import java.util.Objects;

/** Input for one user-initiated chat turn. */
public record ChatTurnRequest(
    ConversationId conversationId,
    ModelReference modelReference,
    String userMessage,
    GenerationOptions options) {

  public ChatTurnRequest {
    Objects.requireNonNull(conversationId, "Conversation ID is required.");
    Objects.requireNonNull(modelReference, "Model reference is required.");
    Objects.requireNonNull(userMessage, "User message is required.");
    Objects.requireNonNull(options, "Generation options are required.");

    // Reuse the provider-neutral message contract for content validation.
    new ChatMessage(ChatMessage.Role.USER, userMessage);
  }

  public static ChatTurnRequest defaults(
      ConversationId conversationId, ModelReference modelReference, String userMessage) {
    return new ChatTurnRequest(
        conversationId, modelReference, userMessage, GenerationOptions.defaults());
  }
}
