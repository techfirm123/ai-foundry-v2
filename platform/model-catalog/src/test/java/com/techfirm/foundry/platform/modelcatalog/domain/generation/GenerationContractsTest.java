package com.techfirm.foundry.platform.modelcatalog.domain.generation;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.techfirm.foundry.platform.modelcatalog.domain.model.ModelReference;
import com.techfirm.foundry.platform.modelcatalog.domain.model.ProviderId;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;

class GenerationContractsTest {

  private static final ModelReference MODEL =
      ModelReference.of(ProviderId.of("ollama"), "qwen3.5:9b");

  @Test
  void shouldCreateValidChatMessage() {
    ChatMessage message = new ChatMessage(ChatMessage.Role.USER, "Hello");

    assertEquals(ChatMessage.Role.USER, message.role());
    assertEquals("Hello", message.content());
  }

  @Test
  void shouldRejectBlankChatMessage() {
    assertThrows(
        IllegalArgumentException.class, () -> new ChatMessage(ChatMessage.Role.USER, "  "));
  }

  @Test
  void shouldCreateDefaultGenerationOptions() {
    GenerationOptions options = GenerationOptions.defaults();

    assertTrue(options.maxOutputTokens().isEmpty());
    assertTrue(options.temperature().isEmpty());
    assertTrue(options.topP().isEmpty());
    assertTrue(options.stopSequences().isEmpty());
  }

  @Test
  void shouldRejectInvalidGenerationOptions() {
    assertThrows(
        IllegalArgumentException.class,
        () -> new GenerationOptions(Optional.of(0), Optional.empty(), Optional.empty(), List.of()));

    assertThrows(
        IllegalArgumentException.class,
        () ->
            new GenerationOptions(Optional.empty(), Optional.of(2.1), Optional.empty(), List.of()));

    assertThrows(
        IllegalArgumentException.class,
        () ->
            new GenerationOptions(Optional.empty(), Optional.empty(), Optional.of(0.0), List.of()));
  }

  @Test
  void shouldDefensivelyCopyStopSequences() {
    List<String> stopSequences = new ArrayList<>(List.of("END"));

    GenerationOptions options =
        new GenerationOptions(Optional.empty(), Optional.empty(), Optional.empty(), stopSequences);

    stopSequences.add("STOP");

    assertEquals(List.of("END"), options.stopSequences());
  }

  @Test
  void shouldCreateValidGenerationRequest() {
    GenerationRequest request =
        new GenerationRequest(
            MODEL,
            List.of(new ChatMessage(ChatMessage.Role.USER, "Explain Java.")),
            GenerationOptions.defaults());

    assertEquals(MODEL, request.modelReference());
    assertEquals(1, request.messages().size());
  }

  @Test
  void shouldRejectGenerationRequestWithoutUserMessage() {
    assertThrows(
        IllegalArgumentException.class,
        () ->
            new GenerationRequest(
                MODEL,
                List.of(new ChatMessage(ChatMessage.Role.SYSTEM, "Be helpful.")),
                GenerationOptions.defaults()));
  }

  @Test
  void shouldDefensivelyCopyConversationMessages() {
    List<ChatMessage> messages =
        new ArrayList<>(List.of(new ChatMessage(ChatMessage.Role.USER, "Hello")));

    GenerationRequest request =
        new GenerationRequest(MODEL, messages, GenerationOptions.defaults());

    messages.add(new ChatMessage(ChatMessage.Role.ASSISTANT, "Hi"));

    assertEquals(1, request.messages().size());
  }

  @Test
  void shouldCreateValidGenerationResult() {
    GenerationResult result =
        new GenerationResult(
            MODEL,
            "Hello!",
            GenerationFinishReason.STOP,
            Optional.of(new GenerationUsage(10, 5, 15)));

    assertEquals(MODEL, result.modelReference());
    assertEquals("Hello!", result.content());
    assertEquals(GenerationFinishReason.STOP, result.finishReason());
    assertEquals(15, result.usage().orElseThrow().totalTokens());
  }

  @Test
  void shouldRejectInvalidGenerationUsage() {
    assertThrows(IllegalArgumentException.class, () -> new GenerationUsage(-1, 5, 4));

    assertThrows(IllegalArgumentException.class, () -> new GenerationUsage(10, 5, 14));
  }

  @Test
  void shouldCreateStreamingEvents() {
    GenerationToken token = new GenerationToken("Hello");
    GenerationCompleted completed =
        new GenerationCompleted(
            GenerationFinishReason.STOP, Optional.of(new GenerationUsage(10, 5, 15)));

    assertEquals("Hello", token.text());
    assertEquals(GenerationFinishReason.STOP, completed.finishReason());
    assertEquals(15, completed.usage().orElseThrow().totalTokens());
  }

  @Test
  void shouldRejectEmptyStreamingToken() {
    assertThrows(IllegalArgumentException.class, () -> new GenerationToken(""));
  }
}
