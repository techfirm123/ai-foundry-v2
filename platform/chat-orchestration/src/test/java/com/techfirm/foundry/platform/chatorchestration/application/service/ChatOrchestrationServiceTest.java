package com.techfirm.foundry.platform.chatorchestration.application.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.techfirm.foundry.platform.chatorchestration.domain.exception.ChatOrchestrationException;
import com.techfirm.foundry.platform.chatorchestration.port.in.ChatTurnRequest;
import com.techfirm.foundry.platform.chatorchestration.port.in.ChatTurnResult;
import com.techfirm.foundry.platform.conversations.application.service.ConversationManagementService;
import com.techfirm.foundry.platform.conversations.domain.model.Conversation;
import com.techfirm.foundry.platform.conversations.domain.model.ConversationId;
import com.techfirm.foundry.platform.conversations.domain.model.ConversationRole;
import com.techfirm.foundry.platform.conversations.domain.model.ConversationTitle;
import com.techfirm.foundry.platform.conversations.port.in.ConversationManagement;
import com.techfirm.foundry.platform.conversations.port.out.ConversationStore;
import com.techfirm.foundry.platform.modelcatalog.domain.exception.ModelGenerationException;
import com.techfirm.foundry.platform.modelcatalog.domain.generation.ChatMessage;
import com.techfirm.foundry.platform.modelcatalog.domain.generation.GenerationEvent;
import com.techfirm.foundry.platform.modelcatalog.domain.generation.GenerationFinishReason;
import com.techfirm.foundry.platform.modelcatalog.domain.generation.GenerationRequest;
import com.techfirm.foundry.platform.modelcatalog.domain.generation.GenerationResult;
import com.techfirm.foundry.platform.modelcatalog.domain.generation.GenerationUsage;
import com.techfirm.foundry.platform.modelcatalog.domain.model.ModelReference;
import com.techfirm.foundry.platform.modelcatalog.domain.model.ProviderId;
import com.techfirm.foundry.platform.modelcatalog.port.out.ModelGenerator;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.Flow;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class ChatOrchestrationServiceTest {

  private static final Instant BASE_TIME = Instant.parse("2026-12-23T10:00:00Z");

  private static final ModelReference MODEL =
      ModelReference.of(ProviderId.of("ollama"), "qwen3:14b");

  private InMemoryConversationStore store;
  private ConversationManagement conversations;
  private FakeModelGenerator generator;
  private ChatOrchestrationService service;
  private Conversation conversation;

  @BeforeEach
  void setUp() {
    store = new InMemoryConversationStore();
    conversations =
        new ConversationManagementService(store, Clock.fixed(BASE_TIME, ZoneOffset.UTC));
    generator = new FakeModelGenerator();
    service = new ChatOrchestrationService(conversations, generator);

    conversation = conversations.create(ConversationTitle.of("Architecture discussion"));
  }

  @Test
  void shouldGenerateAndPersistAssistantResponse() {
    generator.result =
        new GenerationResult(
            MODEL,
            "Hexagonal architecture separates business logic from infrastructure.",
            GenerationFinishReason.STOP,
            Optional.of(new GenerationUsage(12, 18, 30)));

    ChatTurnResult result =
        service.send(
            ChatTurnRequest.defaults(conversation.id(), MODEL, "Explain hexagonal architecture."));

    assertEquals(2, result.conversation().messages().size());
    assertEquals(2, result.conversation().revision());

    assertEquals(ConversationRole.USER, result.conversation().messages().get(0).role());
    assertEquals(
        "Explain hexagonal architecture.", result.conversation().messages().get(0).content());

    assertEquals(ConversationRole.ASSISTANT, result.conversation().messages().get(1).role());
    assertEquals(
        "Hexagonal architecture separates business logic from infrastructure.",
        result.conversation().messages().get(1).content());

    assertEquals(GenerationFinishReason.STOP, result.finishReason());
    assertEquals(Optional.of(new GenerationUsage(12, 18, 30)), result.usage());

    assertEquals(result.conversation(), conversations.get(conversation.id()));

    assertEquals(MODEL, generator.lastRequest.modelReference());
    assertEquals(1, generator.lastRequest.messages().size());
    assertEquals(ChatMessage.Role.USER, generator.lastRequest.messages().getFirst().role());
    assertEquals(
        "Explain hexagonal architecture.", generator.lastRequest.messages().getFirst().content());
  }

  @Test
  void shouldIncludeExistingConversationHistoryInGenerationRequest() {
    conversations.appendMessage(conversation.id(), ConversationRole.USER, "What is a port?");
    conversations.appendMessage(
        conversation.id(), ConversationRole.ASSISTANT, "A port defines an application boundary.");

    generator.result =
        new GenerationResult(
            MODEL,
            "An adapter implements that boundary.",
            GenerationFinishReason.STOP,
            Optional.empty());

    service.send(
        ChatTurnRequest.defaults(conversation.id(), MODEL, "How does an adapter relate to it?"));

    assertEquals(3, generator.lastRequest.messages().size());
    assertEquals(ChatMessage.Role.USER, generator.lastRequest.messages().get(0).role());
    assertEquals(ChatMessage.Role.ASSISTANT, generator.lastRequest.messages().get(1).role());
    assertEquals(ChatMessage.Role.USER, generator.lastRequest.messages().get(2).role());
  }

  @Test
  void shouldKeepUserMessageWhenGenerationFails() {
    generator.failure = new ModelGenerationException("Provider unavailable.");

    assertThrows(
        ModelGenerationException.class,
        () ->
            service.send(
                ChatTurnRequest.defaults(conversation.id(), MODEL, "This generation will fail.")));

    Conversation persisted = conversations.get(conversation.id());

    assertEquals(1, persisted.messages().size());
    assertEquals(ConversationRole.USER, persisted.messages().getFirst().role());
    assertEquals("This generation will fail.", persisted.messages().getFirst().content());
  }

  @Test
  void shouldNotPersistAssistantMessageForDifferentModelResponse() {
    ModelReference unexpectedModel = ModelReference.of(ProviderId.of("ollama"), "different-model");

    generator.result =
        new GenerationResult(
            unexpectedModel, "Unexpected response.", GenerationFinishReason.STOP, Optional.empty());

    assertThrows(
        ChatOrchestrationException.class,
        () ->
            service.send(
                ChatTurnRequest.defaults(conversation.id(), MODEL, "Check the selected model.")));

    Conversation persisted = conversations.get(conversation.id());

    assertEquals(1, persisted.messages().size());
    assertEquals(ConversationRole.USER, persisted.messages().getFirst().role());
  }

  @Test
  void shouldNotPersistBlankAssistantResponse() {
    generator.result =
        new GenerationResult(MODEL, "   ", GenerationFinishReason.STOP, Optional.empty());

    assertThrows(
        ChatOrchestrationException.class,
        () ->
            service.send(
                ChatTurnRequest.defaults(
                    conversation.id(), MODEL, "Check blank response handling.")));

    Conversation persisted = conversations.get(conversation.id());

    assertEquals(1, persisted.messages().size());
    assertEquals(ConversationRole.USER, persisted.messages().getFirst().role());
  }

  private static final class FakeModelGenerator implements ModelGenerator {

    private GenerationResult result =
        new GenerationResult(
            MODEL, "Hello from the model.", GenerationFinishReason.STOP, Optional.empty());

    private RuntimeException failure;

    private GenerationRequest lastRequest;

    @Override
    public GenerationResult generate(GenerationRequest request) {
      lastRequest = request;

      if (failure != null) {
        throw failure;
      }

      return result;
    }

    @Override
    public Flow.Publisher<GenerationEvent> stream(GenerationRequest request) {
      throw new UnsupportedOperationException(
          "Streaming is covered by the next implementation slice.");
    }
  }

  private static final class InMemoryConversationStore implements ConversationStore {

    private final Map<ConversationId, Conversation> conversations = new HashMap<>();

    @Override
    public Optional<Conversation> findById(ConversationId conversationId) {
      return Optional.ofNullable(conversations.get(conversationId));
    }

    @Override
    public List<Conversation> findAll(int limit, int offset) {
      return conversations.values().stream()
          .sorted(
              Comparator.comparing(Conversation::updatedAt)
                  .reversed()
                  .thenComparing(item -> item.id().toString()))
          .skip(offset)
          .limit(limit)
          .toList();
    }

    @Override
    public boolean createIfAbsent(Conversation value) {
      if (conversations.containsKey(value.id())) {
        return false;
      }

      conversations.put(value.id(), value);
      return true;
    }

    @Override
    public boolean replaceIfUnchanged(Conversation expected, Conversation updated) {
      Conversation current = conversations.get(expected.id());

      if (current == null || current.revision() != expected.revision()) {
        return false;
      }

      conversations.put(updated.id(), updated);
      return true;
    }
  }
}
