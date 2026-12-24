package com.techfirm.foundry.runtime.adapter.model;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.techfirm.foundry.platform.modelcatalog.domain.exception.ModelGenerationException;
import com.techfirm.foundry.platform.modelcatalog.domain.exception.ModelProviderNotFoundException;
import com.techfirm.foundry.platform.modelcatalog.domain.generation.ChatMessage;
import com.techfirm.foundry.platform.modelcatalog.domain.generation.GenerationEvent;
import com.techfirm.foundry.platform.modelcatalog.domain.generation.GenerationFinishReason;
import com.techfirm.foundry.platform.modelcatalog.domain.generation.GenerationOptions;
import com.techfirm.foundry.platform.modelcatalog.domain.generation.GenerationRequest;
import com.techfirm.foundry.platform.modelcatalog.domain.generation.GenerationResult;
import com.techfirm.foundry.platform.modelcatalog.domain.model.ModelDescriptor;
import com.techfirm.foundry.platform.modelcatalog.domain.model.ModelReference;
import com.techfirm.foundry.platform.modelcatalog.domain.model.ProviderHealth;
import com.techfirm.foundry.platform.modelcatalog.domain.model.ProviderId;
import com.techfirm.foundry.platform.modelcatalog.port.out.ModelGenerator;
import com.techfirm.foundry.platform.modelcatalog.port.out.ModelProvider;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.Flow;
import org.junit.jupiter.api.Test;

class RuntimeModelProviderRegistryTest {

  private static final ProviderId OLLAMA_LOCAL = ProviderId.of("ollama-local");
  private static final ProviderId OLLAMA_WORK = ProviderId.of("ollama-work");

  private final RuntimeModelProviderRegistry registry = new RuntimeModelProviderRegistry();

  @Test
  void shouldRegisterAndDiscoverProvider() {
    registry.register(OLLAMA_LOCAL, provider(OLLAMA_LOCAL), generator());

    assertEquals(List.of(OLLAMA_LOCAL), registry.listProviders());
    assertEquals(OLLAMA_LOCAL, registry.checkProvider(OLLAMA_LOCAL).providerId());
  }

  @Test
  void shouldRejectDuplicateProviderRegistration() {
    registry.register(OLLAMA_LOCAL, provider(OLLAMA_LOCAL), generator());

    assertThrows(
        IllegalArgumentException.class,
        () -> registry.register(OLLAMA_LOCAL, provider(OLLAMA_LOCAL), generator()));
  }

  @Test
  void shouldRejectProviderWithMismatchedIdentity() {
    assertThrows(
        IllegalArgumentException.class,
        () -> registry.register(OLLAMA_LOCAL, provider(OLLAMA_WORK), generator()));
  }

  @Test
  void shouldRouteGenerationUsingModelProviderId() {
    RecordingGenerator localGenerator = new RecordingGenerator("local response");
    RecordingGenerator workGenerator = new RecordingGenerator("work response");

    registry.register(OLLAMA_LOCAL, provider(OLLAMA_LOCAL), localGenerator);
    registry.register(OLLAMA_WORK, provider(OLLAMA_WORK), workGenerator);

    GenerationResult localResult = registry.generate(request(OLLAMA_LOCAL));
    GenerationResult workResult = registry.generate(request(OLLAMA_WORK));

    assertEquals("local response", localResult.content());
    assertEquals("work response", workResult.content());
    assertEquals(1, localGenerator.invocations);
    assertEquals(1, workGenerator.invocations);
  }

  @Test
  void shouldReplaceProviderRegistration() {
    RecordingGenerator original = new RecordingGenerator("original");
    RecordingGenerator replacement = new RecordingGenerator("replacement");

    registry.register(OLLAMA_LOCAL, provider(OLLAMA_LOCAL), original);
    registry.replace(OLLAMA_LOCAL, provider(OLLAMA_LOCAL), replacement);

    assertEquals("replacement", registry.generate(request(OLLAMA_LOCAL)).content());
    assertEquals(0, original.invocations);
    assertEquals(1, replacement.invocations);
  }

  @Test
  void shouldUnregisterProvider() {
    registry.register(OLLAMA_LOCAL, provider(OLLAMA_LOCAL), generator());

    assertTrue(registry.unregister(OLLAMA_LOCAL));
    assertFalse(registry.unregister(OLLAMA_LOCAL));
    assertEquals(List.of(), registry.listProviders());

    assertThrows(ModelProviderNotFoundException.class, () -> registry.checkProvider(OLLAMA_LOCAL));
  }

  @Test
  void shouldRejectGenerationForUnregisteredProvider() {
    assertThrows(ModelGenerationException.class, () -> registry.generate(request(OLLAMA_LOCAL)));
  }

  private static ModelProvider provider(ProviderId providerId) {
    return new ModelProvider() {
      @Override
      public ProviderId providerId() {
        return providerId;
      }

      @Override
      public ProviderHealth checkHealth() {
        return ProviderHealth.available(providerId);
      }

      @Override
      public List<ModelDescriptor> listModels() {
        return List.of(
            new ModelDescriptor(
                ModelReference.of(providerId, "qwen3:14b"), "Qwen 3 14B", Optional.empty()));
      }
    };
  }

  private static ModelGenerator generator() {
    return new RecordingGenerator("generated response");
  }

  private static GenerationRequest request(ProviderId providerId) {
    return new GenerationRequest(
        ModelReference.of(providerId, "qwen3:14b"),
        List.of(new ChatMessage(ChatMessage.Role.USER, "Hello")),
        GenerationOptions.defaults());
  }

  private static final class RecordingGenerator implements ModelGenerator {

    private final String response;
    private int invocations;

    private RecordingGenerator(String response) {
      this.response = response;
    }

    @Override
    public GenerationResult generate(GenerationRequest request) {
      invocations++;
      return new GenerationResult(
          request.modelReference(), response, GenerationFinishReason.STOP, Optional.empty());
    }

    @Override
    public Flow.Publisher<GenerationEvent> stream(GenerationRequest request) {
      return subscriber ->
          subscriber.onSubscribe(
              new Flow.Subscription() {
                @Override
                public void request(long count) {}

                @Override
                public void cancel() {}
              });
    }
  }
}
