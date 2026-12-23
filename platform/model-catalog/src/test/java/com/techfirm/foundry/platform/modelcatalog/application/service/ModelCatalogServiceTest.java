package com.techfirm.foundry.platform.modelcatalog.application.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.techfirm.foundry.platform.modelcatalog.domain.exception.ModelProviderNotFoundException;
import com.techfirm.foundry.platform.modelcatalog.domain.model.ModelDescriptor;
import com.techfirm.foundry.platform.modelcatalog.domain.model.ModelReference;
import com.techfirm.foundry.platform.modelcatalog.domain.model.ProviderHealth;
import com.techfirm.foundry.platform.modelcatalog.domain.model.ProviderId;
import com.techfirm.foundry.platform.modelcatalog.domain.model.ProviderStatus;
import com.techfirm.foundry.platform.modelcatalog.port.out.ModelProvider;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;

class ModelCatalogServiceTest {

  private static final ProviderId OLLAMA = ProviderId.of("ollama");

  @Test
  void listsProvidersInSortedOrder() {
    ModelCatalogService service =
        new ModelCatalogService(List.of(new FakeProvider("ollama"), new FakeProvider("openai")));

    assertEquals(
        List.of(ProviderId.of("ollama"), ProviderId.of("openai")), service.listProviders());
  }

  @Test
  void rejectsDuplicateProviderIds() {
    assertThrows(
        IllegalArgumentException.class,
        () ->
            new ModelCatalogService(
                List.of(new FakeProvider("ollama"), new FakeProvider("ollama"))));
  }

  @Test
  void returnsProviderHealth() {
    ModelCatalogService service = new ModelCatalogService(List.of(new FakeProvider("ollama")));

    ProviderHealth health = service.checkProvider(OLLAMA);

    assertEquals(OLLAMA, health.providerId());
    assertEquals(ProviderStatus.AVAILABLE, health.status());
  }

  @Test
  void returnsModelsInSortedOrder() {
    ModelCatalogService service = new ModelCatalogService(List.of(new FakeProvider("ollama")));

    List<ModelDescriptor> models = service.listModels(OLLAMA);

    assertEquals(
        List.of("llama3.2:3b", "qwen3:14b"),
        models.stream().map(model -> model.reference().modelId()).toList());
  }

  @Test
  void rejectsUnknownProvider() {
    ModelCatalogService service = new ModelCatalogService(List.of(new FakeProvider("ollama")));

    assertThrows(
        ModelProviderNotFoundException.class, () -> service.listModels(ProviderId.of("unknown")));
  }

  @Test
  void rejectsProviderReturningHealthForAnotherProvider() {
    ModelProvider invalidProvider =
        new FakeProvider("ollama") {
          @Override
          public ProviderHealth checkHealth() {
            return ProviderHealth.available(ProviderId.of("openai"));
          }
        };

    ModelCatalogService service = new ModelCatalogService(List.of(invalidProvider));

    assertThrows(IllegalStateException.class, () -> service.checkProvider(OLLAMA));
  }

  @Test
  void rejectsProviderReturningModelForAnotherProvider() {
    ModelProvider invalidProvider =
        new FakeProvider("ollama") {
          @Override
          public List<ModelDescriptor> listModels() {
            return List.of(
                new ModelDescriptor(
                    ModelReference.of(ProviderId.of("openai"), "gpt-4.1"),
                    "GPT 4.1",
                    Optional.empty()));
          }
        };

    ModelCatalogService service = new ModelCatalogService(List.of(invalidProvider));

    assertThrows(IllegalStateException.class, () -> service.listModels(OLLAMA));
  }

  private static class FakeProvider implements ModelProvider {

    private final ProviderId providerId;

    private FakeProvider(String providerId) {
      this.providerId = ProviderId.of(providerId);
    }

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
              ModelReference.of(providerId, "qwen3:14b"), "Qwen 3 14B", Optional.empty()),
          new ModelDescriptor(
              ModelReference.of(providerId, "llama3.2:3b"), "Llama 3.2 3B", Optional.empty()));
    }
  }
}
