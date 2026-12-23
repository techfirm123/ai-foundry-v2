package com.techfirm.foundry.platform.chatorchestration.application.service;

import com.techfirm.foundry.platform.chatorchestration.domain.exception.ChatOrchestrationException;
import com.techfirm.foundry.platform.chatorchestration.port.in.ChatOrchestration;
import com.techfirm.foundry.platform.chatorchestration.port.in.ChatTurnRequest;
import com.techfirm.foundry.platform.chatorchestration.port.in.ChatTurnResult;
import com.techfirm.foundry.platform.conversations.domain.model.Conversation;
import com.techfirm.foundry.platform.conversations.domain.model.ConversationMessage;
import com.techfirm.foundry.platform.conversations.domain.model.ConversationRole;
import com.techfirm.foundry.platform.conversations.port.in.ConversationManagement;
import com.techfirm.foundry.platform.modelcatalog.domain.generation.ChatMessage;
import com.techfirm.foundry.platform.modelcatalog.domain.generation.GenerationRequest;
import com.techfirm.foundry.platform.modelcatalog.domain.generation.GenerationResult;
import com.techfirm.foundry.platform.modelcatalog.port.out.ModelGenerator;
import java.util.List;
import java.util.Objects;

/**
 * Coordinates conversation persistence and provider-neutral model generation.
 *
 * <p>The user message is persisted before generation starts. The assistant message is persisted
 * only after generation returns a valid completed response.
 */
public final class ChatOrchestrationService implements ChatOrchestration {

  private final ConversationManagement conversations;
  private final ModelGenerator modelGenerator;

  public ChatOrchestrationService(
      ConversationManagement conversations, ModelGenerator modelGenerator) {
    this.conversations =
        Objects.requireNonNull(conversations, "Conversation management is required.");
    this.modelGenerator = Objects.requireNonNull(modelGenerator, "Model generator is required.");
  }

  @Override
  public ChatTurnResult send(ChatTurnRequest request) {
    Objects.requireNonNull(request, "Chat turn request is required.");

    // Persist the user's message first. If generation fails, the prompt remains in history.
    Conversation withUserMessage =
        conversations.appendMessage(
            request.conversationId(), ConversationRole.USER, request.userMessage());

    List<ChatMessage> transcript =
        withUserMessage.messages().stream().map(ChatOrchestrationService::toChatMessage).toList();

    GenerationRequest generationRequest =
        new GenerationRequest(request.modelReference(), transcript, request.options());

    // Provider failures deliberately propagate. No assistant message is written on failure.
    GenerationResult generationResult = modelGenerator.generate(generationRequest);

    validateGenerationResult(request, generationResult);

    Conversation completedConversation =
        conversations.appendMessage(
            request.conversationId(), ConversationRole.ASSISTANT, generationResult.content());

    return new ChatTurnResult(
        completedConversation, generationResult.finishReason(), generationResult.usage());
  }

  private static ChatMessage toChatMessage(ConversationMessage message) {
    ChatMessage.Role role =
        switch (message.role()) {
          case SYSTEM -> ChatMessage.Role.SYSTEM;
          case USER -> ChatMessage.Role.USER;
          case ASSISTANT -> ChatMessage.Role.ASSISTANT;
        };

    return new ChatMessage(role, message.content());
  }

  private static void validateGenerationResult(
      ChatTurnRequest request, GenerationResult generationResult) {
    if (generationResult == null) {
      throw new ChatOrchestrationException("Model generator returned no generation result.");
    }

    if (!request.modelReference().equals(generationResult.modelReference())) {
      throw new ChatOrchestrationException(
          "Model generator returned a response for a different model.");
    }

    if (generationResult.content().isBlank()) {
      throw new ChatOrchestrationException("Model generator returned an empty assistant response.");
    }
  }
}
