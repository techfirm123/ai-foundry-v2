package com.techfirm.foundry.runtime.api.chat;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.techfirm.foundry.platform.chatorchestration.port.in.ChatStreaming;
import com.techfirm.foundry.platform.chatorchestration.port.in.ChatTurnRequest;
import java.util.concurrent.Flow;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

class ChatControllerTest {

  private ChatStreaming chatStreaming;
  private ChatController controller;
  private AtomicReference<ChatTurnRequest> capturedRequest;

  @BeforeEach
  void setUp() {
    capturedRequest = new AtomicReference<>();

    chatStreaming =
        request -> {
          capturedRequest.set(request);

          return subscriber -> {
            subscriber.onSubscribe(
                new Flow.Subscription() {
                  @Override
                  public void request(long count) {}

                  @Override
                  public void cancel() {}
                });
            subscriber.onComplete();
          };
        };

    controller = new ChatController(chatStreaming);
  }

  @Test
  void shouldCreateStreamingRequestWithProviderAndGenerationOptions() {
    ChatController.ChatRequest request =
        new ChatController.ChatRequest(
            "ollama",
            "qwen3:14b",
            "Explain virtual threads.",
            2048,
            0.7,
            0.9,
            java.util.List.of("END"));

    SseEmitter emitter = controller.stream("123e4567-e89b-12d3-a456-426614174000", request);

    assertNotNull(emitter);
    assertNotNull(capturedRequest.get());
    assertEquals("Explain virtual threads.", capturedRequest.get().userMessage());
    assertEquals("qwen3:14b", capturedRequest.get().modelReference().modelId());
    assertEquals(java.util.Optional.of(2048), capturedRequest.get().options().maxOutputTokens());
    assertEquals(java.util.Optional.of(0.7), capturedRequest.get().options().temperature());
    assertEquals(java.util.Optional.of(0.9), capturedRequest.get().options().topP());
    assertEquals(java.util.List.of("END"), capturedRequest.get().options().stopSequences());
  }

  @Test
  void shouldRejectBlankMessageBeforeStartingStream() {
    ChatController.ChatRequest request =
        new ChatController.ChatRequest("ollama", "qwen3:14b", " ", null, null, null, null);

    assertThrows(
        IllegalArgumentException.class,
        () -> controller.stream("123e4567-e89b-12d3-a456-426614174000", request));

    assertEquals(null, capturedRequest.get());
  }
}
