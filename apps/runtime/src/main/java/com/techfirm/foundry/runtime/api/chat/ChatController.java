package com.techfirm.foundry.runtime.api.chat;

import com.techfirm.foundry.platform.chatorchestration.port.in.ChatCompleted;
import com.techfirm.foundry.platform.chatorchestration.port.in.ChatStreamEvent;
import com.techfirm.foundry.platform.chatorchestration.port.in.ChatStreaming;
import com.techfirm.foundry.platform.chatorchestration.port.in.ChatToken;
import com.techfirm.foundry.platform.chatorchestration.port.in.ChatTurnRequest;
import com.techfirm.foundry.platform.conversations.domain.model.ConversationId;
import com.techfirm.foundry.platform.modelcatalog.domain.generation.GenerationOptions;
import com.techfirm.foundry.platform.modelcatalog.domain.model.ModelReference;
import com.techfirm.foundry.platform.modelcatalog.domain.model.ProviderId;
import java.io.IOException;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.Flow;
import java.util.concurrent.atomic.AtomicReference;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

@RestController
@RequestMapping("/api/v1/conversations/{conversationId}/chat")
public class ChatController {

  private static final long STREAM_TIMEOUT_MILLIS = 300_000L;

  private final ChatStreaming chatStreaming;

  public ChatController(ChatStreaming chatStreaming) {
    this.chatStreaming = chatStreaming;
  }

  @PostMapping(value = "/stream", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
  public SseEmitter stream(@PathVariable String conversationId, @RequestBody ChatRequest request) {

    ChatTurnRequest turnRequest = toTurnRequest(conversationId, request);
    SseEmitter emitter = new SseEmitter(STREAM_TIMEOUT_MILLIS);
    AtomicReference<Flow.Subscription> subscriptionReference = new AtomicReference<>();

    Runnable cancelSubscription =
        () -> {
          Flow.Subscription subscription = subscriptionReference.get();

          if (subscription != null) {
            subscription.cancel();
          }
        };

    emitter.onCompletion(cancelSubscription);
    emitter.onTimeout(
        () -> {
          cancelSubscription.run();
          emitter.complete();
        });
    emitter.onError(ignored -> cancelSubscription.run());

    chatStreaming.stream(turnRequest)
        .subscribe(
            new Flow.Subscriber<>() {

              @Override
              public void onSubscribe(Flow.Subscription subscription) {
                if (!subscriptionReference.compareAndSet(null, subscription)) {
                  subscription.cancel();
                  return;
                }

                subscription.request(Long.MAX_VALUE);
              }

              @Override
              public void onNext(ChatStreamEvent event) {
                try {
                  if (event instanceof ChatToken token) {
                    emitter.send(
                        SseEmitter.event()
                            .id(UUID.randomUUID().toString())
                            .name("token")
                            .data(new TokenResponse(token.text())));
                    return;
                  }

                  if (event instanceof ChatCompleted completed) {
                    emitter.send(
                        SseEmitter.event()
                            .id(UUID.randomUUID().toString())
                            .name("completed")
                            .data(toResponse(completed)));
                    return;
                  }

                  throw new IllegalStateException("Unsupported chat stream event.");
                } catch (IOException | RuntimeException exception) {
                  cancelSubscription.run();
                  emitter.completeWithError(exception);
                }
              }

              @Override
              public void onError(Throwable throwable) {
                try {
                  emitter.send(
                      SseEmitter.event()
                          .name("error")
                          .data(
                              new StreamErrorResponse(
                                  "CHAT_GENERATION_FAILED", "Model generation failed.")));
                  emitter.complete();
                } catch (IOException | IllegalStateException exception) {
                  emitter.completeWithError(exception);
                }
              }

              @Override
              public void onComplete() {
                emitter.complete();
              }
            });

    return emitter;
  }

  private static ChatTurnRequest toTurnRequest(String conversationId, ChatRequest request) {
    if (request == null) {
      throw new IllegalArgumentException("Chat request is required.");
    }

    if (request.providerId() == null || request.providerId().isBlank()) {
      throw new IllegalArgumentException("Provider ID is required.");
    }

    if (request.modelId() == null || request.modelId().isBlank()) {
      throw new IllegalArgumentException("Model ID is required.");
    }

    if (request.message() == null || request.message().isBlank()) {
      throw new IllegalArgumentException("Message is required.");
    }

    List<String> stopSequences =
        request.stopSequences() == null ? List.of() : request.stopSequences();

    GenerationOptions options =
        new GenerationOptions(
            Optional.ofNullable(request.maxOutputTokens()),
            Optional.ofNullable(request.temperature()),
            Optional.ofNullable(request.topP()),
            stopSequences);

    return new ChatTurnRequest(
        ConversationId.parse(conversationId),
        ModelReference.of(ProviderId.of(request.providerId()), request.modelId()),
        request.message(),
        options);
  }

  private static CompletedResponse toResponse(ChatCompleted completed) {
    return new CompletedResponse(
        completed.conversationId(),
        completed.conversationRevision(),
        completed.finishReason().name(),
        completed
            .usage()
            .map(
                usage ->
                    new UsageResponse(
                        usage.inputTokens(), usage.outputTokens(), usage.totalTokens()))
            .orElse(null));
  }

  public record ChatRequest(
      String providerId,
      String modelId,
      String message,
      Integer maxOutputTokens,
      Double temperature,
      Double topP,
      List<String> stopSequences) {}

  public record TokenResponse(String text) {}

  public record CompletedResponse(
      String conversationId, long conversationRevision, String finishReason, UsageResponse usage) {}

  public record UsageResponse(int inputTokens, int outputTokens, int totalTokens) {}

  public record StreamErrorResponse(String code, String message) {}
}
