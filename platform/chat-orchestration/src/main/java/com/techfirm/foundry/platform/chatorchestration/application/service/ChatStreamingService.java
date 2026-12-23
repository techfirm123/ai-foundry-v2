package com.techfirm.foundry.platform.chatorchestration.application.service;

import com.techfirm.foundry.platform.chatorchestration.domain.exception.ChatOrchestrationException;
import com.techfirm.foundry.platform.chatorchestration.port.in.ChatCompleted;
import com.techfirm.foundry.platform.chatorchestration.port.in.ChatStreamEvent;
import com.techfirm.foundry.platform.chatorchestration.port.in.ChatStreaming;
import com.techfirm.foundry.platform.chatorchestration.port.in.ChatToken;
import com.techfirm.foundry.platform.chatorchestration.port.in.ChatTurnRequest;
import com.techfirm.foundry.platform.conversations.domain.model.Conversation;
import com.techfirm.foundry.platform.conversations.domain.model.ConversationId;
import com.techfirm.foundry.platform.conversations.domain.model.ConversationMessage;
import com.techfirm.foundry.platform.conversations.domain.model.ConversationRole;
import com.techfirm.foundry.platform.conversations.port.in.ConversationManagement;
import com.techfirm.foundry.platform.modelcatalog.domain.generation.ChatMessage;
import com.techfirm.foundry.platform.modelcatalog.domain.generation.GenerationCompleted;
import com.techfirm.foundry.platform.modelcatalog.domain.generation.GenerationEvent;
import com.techfirm.foundry.platform.modelcatalog.domain.generation.GenerationRequest;
import com.techfirm.foundry.platform.modelcatalog.domain.generation.GenerationToken;
import com.techfirm.foundry.platform.modelcatalog.port.out.ModelGenerator;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.Flow;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * Coordinates streaming generation and conversation persistence.
 *
 * <p>The user message is persisted before the returned publisher is subscribed. The assistant
 * message is persisted only after a successful GenerationCompleted event.
 */
public final class ChatStreamingService implements ChatStreaming {

  private static final int MAX_RESPONSE_LENGTH = 1_000_000;

  private final ConversationManagement conversations;
  private final ModelGenerator modelGenerator;

  public ChatStreamingService(ConversationManagement conversations, ModelGenerator modelGenerator) {
    this.conversations =
        Objects.requireNonNull(conversations, "Conversation management is required.");
    this.modelGenerator = Objects.requireNonNull(modelGenerator, "Model generator is required.");
  }

  @Override
  public Flow.Publisher<ChatStreamEvent> stream(ChatTurnRequest request) {
    Objects.requireNonNull(request, "Chat turn request is required.");

    Conversation withUserMessage =
        conversations.appendMessage(
            request.conversationId(), ConversationRole.USER, request.userMessage());

    List<ChatMessage> transcript =
        withUserMessage.messages().stream().map(ChatStreamingService::toChatMessage).toList();

    GenerationRequest generationRequest =
        new GenerationRequest(request.modelReference(), transcript, request.options());

    Flow.Publisher<GenerationEvent> generation =
        Objects.requireNonNull(
            modelGenerator.stream(generationRequest),
            "Model generator returned no streaming publisher.");

    AtomicBoolean subscribed = new AtomicBoolean();

    return subscriber -> {
      Objects.requireNonNull(subscriber, "Subscriber is required.");

      if (!subscribed.compareAndSet(false, true)) {
        subscriber.onSubscribe(EmptySubscription.INSTANCE);
        subscriber.onError(
            new IllegalStateException("A chat stream supports only one subscriber."));
        return;
      }

      GenerationBridge bridge = new GenerationBridge(subscriber, request.conversationId());

      try {
        generation.subscribe(bridge);
      } catch (RuntimeException exception) {
        bridge.failSubscription(exception);
      }
    };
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

  private final class GenerationBridge implements Flow.Subscriber<GenerationEvent> {

    private final Flow.Subscriber<? super ChatStreamEvent> downstream;
    private final ConversationId conversationId;
    private final StringBuilder response = new StringBuilder();
    private final AtomicBoolean terminated = new AtomicBoolean();

    private Flow.Subscription upstream;
    private boolean downstreamSubscribed;
    private boolean completionReceived;

    private GenerationBridge(
        Flow.Subscriber<? super ChatStreamEvent> downstream, ConversationId conversationId) {
      this.downstream = downstream;
      this.conversationId = conversationId;
    }

    @Override
    public void onSubscribe(Flow.Subscription subscription) {
      if (upstream != null || terminated.get()) {
        subscription.cancel();
        return;
      }

      upstream = subscription;
      downstreamSubscribed = true;
      downstream.onSubscribe(subscription);
    }

    @Override
    public void onNext(GenerationEvent event) {
      if (terminated.get() || completionReceived) {
        return;
      }

      try {
        if (event instanceof GenerationToken token) {
          emitToken(token);
          return;
        }

        if (event instanceof GenerationCompleted completed) {
          complete(completed);
          return;
        }

        fail(new ChatOrchestrationException("Model generator emitted an unsupported event."));
      } catch (RuntimeException exception) {
        fail(exception);
      }
    }

    @Override
    public void onError(Throwable throwable) {
      if (terminated.compareAndSet(false, true)) {
        downstream.onError(throwable);
      }
    }

    @Override
    public void onComplete() {
      if (terminated.get()) {
        return;
      }

      if (!completionReceived) {
        fail(
            new ChatOrchestrationException(
                "Model generation stream ended without a completion event."));
        return;
      }

      if (terminated.compareAndSet(false, true)) {
        downstream.onComplete();
      }
    }

    private void emitToken(GenerationToken token) {
      if ((long) response.length() + token.text().length() > MAX_RESPONSE_LENGTH) {
        throw new ChatOrchestrationException(
            "Generated response exceeds the maximum supported length.");
      }

      response.append(token.text());
      downstream.onNext(new ChatToken(token.text()));
    }

    private void complete(GenerationCompleted completed) {
      if (response.toString().isBlank()) {
        throw new ChatOrchestrationException(
            "Model generator completed without producing an assistant response.");
      }

      Conversation saved =
          conversations.appendMessage(
              conversationId, ConversationRole.ASSISTANT, response.toString());

      completionReceived = true;

      downstream.onNext(
          new ChatCompleted(
              saved.id().toString(),
              saved.revision(),
              completed.finishReason(),
              completed.usage()));
    }

    private void fail(RuntimeException exception) {
      if (!terminated.compareAndSet(false, true)) {
        return;
      }

      if (upstream != null) {
        upstream.cancel();
      }

      downstream.onError(exception);
    }

    private void failSubscription(RuntimeException exception) {
      if (!terminated.compareAndSet(false, true)) {
        return;
      }

      if (upstream != null) {
        upstream.cancel();
      }

      if (!downstreamSubscribed) {
        downstreamSubscribed = true;
        downstream.onSubscribe(EmptySubscription.INSTANCE);
      }

      downstream.onError(exception);
    }
  }

  private enum EmptySubscription implements Flow.Subscription {
    INSTANCE;

    @Override
    public void request(long count) {}

    @Override
    public void cancel() {}
  }
}
