package com.techfirm.foundry.platform.chatorchestration.application.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.techfirm.foundry.platform.chatorchestration.port.in.ChatCompleted;
import com.techfirm.foundry.platform.chatorchestration.port.in.ChatStreamEvent;
import com.techfirm.foundry.platform.chatorchestration.port.in.ChatToken;
import com.techfirm.foundry.platform.chatorchestration.port.in.ChatTurnRequest;
import com.techfirm.foundry.platform.conversations.application.service.ConversationManagementService;
import com.techfirm.foundry.platform.conversations.domain.model.Conversation;
import com.techfirm.foundry.platform.conversations.domain.model.ConversationId;
import com.techfirm.foundry.platform.conversations.domain.model.ConversationRole;
import com.techfirm.foundry.platform.conversations.domain.model.ConversationTitle;
import com.techfirm.foundry.platform.conversations.port.in.ConversationManagement;
import com.techfirm.foundry.platform.conversations.port.out.ConversationStore;
import com.techfirm.foundry.platform.modelcatalog.domain.exception.ModelGenerationException;
import com.techfirm.foundry.platform.modelcatalog.domain.generation.GenerationCompleted;
import com.techfirm.foundry.platform.modelcatalog.domain.generation.GenerationEvent;
import com.techfirm.foundry.platform.modelcatalog.domain.generation.GenerationFinishReason;
import com.techfirm.foundry.platform.modelcatalog.domain.generation.GenerationRequest;
import com.techfirm.foundry.platform.modelcatalog.domain.generation.GenerationToken;
import com.techfirm.foundry.platform.modelcatalog.domain.model.ModelReference;
import com.techfirm.foundry.platform.modelcatalog.domain.model.ProviderId;
import com.techfirm.foundry.platform.modelcatalog.port.out.ModelGenerator;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.Flow;
import java.util.concurrent.atomic.AtomicBoolean;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class ChatStreamingServiceTest {

  private static final Instant BASE_TIME = Instant.parse("2026-12-23T10:00:00Z");

  private static final ModelReference MODEL =
      ModelReference.of(ProviderId.of("ollama"), "qwen3:14b");

  private InMemoryConversationStore store;
  private ConversationManagement conversations;
  private FakeModelGenerator generator;
  private ChatStreamingService service;
  private Conversation conversation;

  @BeforeEach
  void setUp() {
    store = new InMemoryConversationStore();
    conversations =
        new ConversationManagementService(store, Clock.fixed(BASE_TIME, ZoneOffset.UTC));
    generator = new FakeModelGenerator();
    service = new ChatStreamingService(conversations, generator);
    conversation = conversations.create(ConversationTitle.of("Streaming discussion"));
  }

  @Test
  void shouldStreamTokensAndPersistAssistantOnlyAfterCompletion() {
    generator.publisher =
        new EventPublisher(
            List.of(
                new GenerationToken("Hello "),
                new GenerationToken("from Foundry."),
                new GenerationCompleted(GenerationFinishReason.STOP, Optional.empty())));

    RecordingSubscriber subscriber = new RecordingSubscriber();

    service.stream(ChatTurnRequest.defaults(conversation.id(), MODEL, "Say hello."))
        .subscribe(subscriber);

    assertTrue(subscriber.completed);
    assertEquals(3, subscriber.events.size());

    assertEquals("Hello ", assertInstanceOf(ChatToken.class, subscriber.events.get(0)).text());
    assertEquals(
        "from Foundry.", assertInstanceOf(ChatToken.class, subscriber.events.get(1)).text());

    ChatCompleted completed = assertInstanceOf(ChatCompleted.class, subscriber.events.get(2));

    assertEquals(conversation.id().toString(), completed.conversationId());
    assertEquals(2, completed.conversationRevision());
    assertEquals(GenerationFinishReason.STOP, completed.finishReason());

    Conversation persisted = conversations.get(conversation.id());

    assertEquals(2, persisted.messages().size());
    assertEquals(ConversationRole.USER, persisted.messages().get(0).role());
    assertEquals(ConversationRole.ASSISTANT, persisted.messages().get(1).role());
    assertEquals("Hello from Foundry.", persisted.messages().get(1).content());
  }

  @Test
  void shouldNotPersistAssistantWhenGenerationFails() {
    generator.publisher = new ErrorPublisher(new ModelGenerationException("Provider failed."));

    RecordingSubscriber subscriber = new RecordingSubscriber();

    service.stream(ChatTurnRequest.defaults(conversation.id(), MODEL, "This will fail."))
        .subscribe(subscriber);

    assertInstanceOf(ModelGenerationException.class, subscriber.error);

    Conversation persisted = conversations.get(conversation.id());

    assertEquals(1, persisted.messages().size());
    assertEquals(ConversationRole.USER, persisted.messages().getFirst().role());
  }

  @Test
  void shouldCancelProviderWhenSubscriberCancels() {
    EventPublisher publisher =
        new EventPublisher(
            List.of(
                new GenerationToken("Partial response."),
                new GenerationCompleted(GenerationFinishReason.STOP, Optional.empty())));
    generator.publisher = publisher;

    RecordingSubscriber subscriber = new RecordingSubscriber();
    subscriber.cancelAfterFirstEvent = true;

    service.stream(ChatTurnRequest.defaults(conversation.id(), MODEL, "Cancel this response."))
        .subscribe(subscriber);

    assertTrue(publisher.cancelled.get());

    Conversation persisted = conversations.get(conversation.id());

    assertEquals(1, persisted.messages().size());
    assertEquals(ConversationRole.USER, persisted.messages().getFirst().role());
  }

  @Test
  void shouldNotPersistAssistantWhenCompletionHasNoContent() {
    generator.publisher =
        new EventPublisher(
            List.of(new GenerationCompleted(GenerationFinishReason.STOP, Optional.empty())));

    RecordingSubscriber subscriber = new RecordingSubscriber();

    service.stream(ChatTurnRequest.defaults(conversation.id(), MODEL, "Empty response test."))
        .subscribe(subscriber);

    assertInstanceOf(RuntimeException.class, subscriber.error);

    Conversation persisted = conversations.get(conversation.id());

    assertEquals(1, persisted.messages().size());
    assertEquals(ConversationRole.USER, persisted.messages().getFirst().role());
  }

  @Test
  void shouldRejectSecondSubscriber() {
    generator.publisher = new EventPublisher(List.of());

    Flow.Publisher<ChatStreamEvent> publisher =
        service.stream(ChatTurnRequest.defaults(conversation.id(), MODEL, "One subscriber only."));

    RecordingSubscriber first = new RecordingSubscriber();
    publisher.subscribe(first);

    RecordingSubscriber second = new RecordingSubscriber();
    publisher.subscribe(second);

    assertInstanceOf(IllegalStateException.class, second.error);
  }

  private static final class RecordingSubscriber implements Flow.Subscriber<ChatStreamEvent> {

    private final List<ChatStreamEvent> events = new ArrayList<>();
    private Flow.Subscription subscription;
    private Throwable error;
    private boolean completed;
    private boolean cancelAfterFirstEvent;

    @Override
    public void onSubscribe(Flow.Subscription subscription) {
      this.subscription = subscription;
      subscription.request(Long.MAX_VALUE);
    }

    @Override
    public void onNext(ChatStreamEvent event) {
      events.add(event);

      if (cancelAfterFirstEvent && events.size() == 1) {
        subscription.cancel();
      }
    }

    @Override
    public void onError(Throwable throwable) {
      error = throwable;
    }

    @Override
    public void onComplete() {
      completed = true;
    }
  }

  private static final class EventPublisher implements Flow.Publisher<GenerationEvent> {

    private final List<GenerationEvent> events;
    private final AtomicBoolean cancelled = new AtomicBoolean();

    private EventPublisher(List<GenerationEvent> events) {
      this.events = events;
    }

    @Override
    public void subscribe(Flow.Subscriber<? super GenerationEvent> subscriber) {
      subscriber.onSubscribe(
          new Flow.Subscription() {
            private boolean emitted;

            @Override
            public void request(long count) {
              if (emitted || cancelled.get()) {
                return;
              }

              emitted = true;

              for (GenerationEvent event : events) {
                if (cancelled.get()) {
                  return;
                }

                subscriber.onNext(event);
              }

              if (!cancelled.get()) {
                subscriber.onComplete();
              }
            }

            @Override
            public void cancel() {
              cancelled.set(true);
            }
          });
    }
  }

  private static final class ErrorPublisher implements Flow.Publisher<GenerationEvent> {

    private final RuntimeException failure;

    private ErrorPublisher(RuntimeException failure) {
      this.failure = failure;
    }

    @Override
    public void subscribe(Flow.Subscriber<? super GenerationEvent> subscriber) {
      subscriber.onSubscribe(
          new Flow.Subscription() {
            private boolean emitted;

            @Override
            public void request(long count) {
              if (!emitted) {
                emitted = true;
                subscriber.onError(failure);
              }
            }

            @Override
            public void cancel() {}
          });
    }
  }

  private static final class FakeModelGenerator implements ModelGenerator {

    private Flow.Publisher<GenerationEvent> publisher = new EventPublisher(List.of());

    @Override
    public com.techfirm.foundry.platform.modelcatalog.domain.generation.GenerationResult generate(
        GenerationRequest request) {
      throw new UnsupportedOperationException("Synchronous generation is not used in this test.");
    }

    @Override
    public Flow.Publisher<GenerationEvent> stream(GenerationRequest request) {
      return publisher;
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
