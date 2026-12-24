package com.techfirm.foundry.runtime.adapter.model;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.mockito.Mockito.when;

import com.techfirm.foundry.platform.modelcatalog.domain.generation.GenerationEvent;
import com.techfirm.foundry.platform.modelcatalog.domain.generation.GenerationRequest;
import com.techfirm.foundry.platform.modelcatalog.domain.generation.GenerationResult;
import com.techfirm.foundry.platform.modelcatalog.domain.model.ModelDescriptor;
import com.techfirm.foundry.platform.modelcatalog.domain.model.ProviderHealth;
import com.techfirm.foundry.platform.modelcatalog.domain.model.ProviderId;
import com.techfirm.foundry.platform.modelcatalog.port.out.ModelGenerator;
import com.techfirm.foundry.platform.modelcatalog.port.out.ModelProvider;
import com.techfirm.foundry.platform.providermanagement.domain.model.ProviderConfiguration;
import com.techfirm.foundry.platform.providermanagement.domain.model.ProviderType;
import com.techfirm.foundry.platform.providermanagement.port.out.ProviderConfigurationStore;
import com.techfirm.foundry.runtime.adapter.ollama.OllamaProviderProperties;
import java.net.URI;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.Flow;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.boot.DefaultApplicationArguments;

@ExtendWith(MockitoExtension.class)
class ProviderRuntimeBootstrapTest {

  private static final Instant NOW = Instant.parse("2026-12-24T00:00:00Z");

  @Mock private ProviderConfigurationStore store;
  @Mock private RuntimeModelProviderFactory adapterFactory;

  private RuntimeModelProviderRegistry registry;
  private OllamaProviderProperties properties;
  private ProviderRuntimeBootstrap bootstrap;

  @BeforeEach
  void setUp() {
    registry = new RuntimeModelProviderRegistry();
    properties = new OllamaProviderProperties();
    properties.setEnabled(false);

    bootstrap =
        new ProviderRuntimeBootstrap(
            store, registry, adapterFactory, properties, Clock.fixed(NOW, ZoneOffset.UTC));
  }

  @Test
  void shouldRestoreEnabledPersistedProvidersAndRemoveDisabledOnes() throws Exception {
    ProviderConfiguration enabled = configuration("ollama-local", true);
    ProviderConfiguration disabled = configuration("ollama-work", false);

    registry.register(
        ProviderId.of("stale-provider"), provider(ProviderId.of("stale-provider")), generator());

    when(store.findAll()).thenReturn(List.of(enabled, disabled));
    when(adapterFactory.create(enabled))
        .thenReturn(
            new RuntimeModelProviderFactory.RuntimeProviderAdapter(
                provider(enabled.providerId()), generator()));

    bootstrap.run(new DefaultApplicationArguments(new String[0]));

    assertEquals(List.of(enabled.providerId()), registry.listProviders());
    assertFalse(registry.listProviders().contains(disabled.providerId()));
  }

  @Test
  void shouldContinueRestoringProvidersWhenOneProviderCannotBeInitialized() throws Exception {
    ProviderConfiguration unavailable = configuration("unsupported-provider", true);
    ProviderConfiguration available = configuration("ollama-local", true);

    // Simulate an adapter left in the registry from an earlier initialization attempt.
    registry.register(unavailable.providerId(), provider(unavailable.providerId()), generator());

    when(store.findAll()).thenReturn(List.of(unavailable, available));
    when(adapterFactory.create(unavailable))
        .thenThrow(new UnsupportedOperationException("Unsupported provider type."));
    when(adapterFactory.create(available))
        .thenReturn(
            new RuntimeModelProviderFactory.RuntimeProviderAdapter(
                provider(available.providerId()), generator()));

    bootstrap.run(new DefaultApplicationArguments(new String[0]));

    assertEquals(List.of(available.providerId()), registry.listProviders());
    assertFalse(registry.listProviders().contains(unavailable.providerId()));
  }

  @Test
  void shouldStartWithNoActiveProvidersWhenEveryEnabledProviderFailsToInitialize()
      throws Exception {
    ProviderConfiguration unavailable = configuration("unsupported-provider", true);

    when(store.findAll()).thenReturn(List.of(unavailable));
    when(adapterFactory.create(unavailable))
        .thenThrow(new UnsupportedOperationException("Unsupported provider type."));

    bootstrap.run(new DefaultApplicationArguments(new String[0]));

    assertEquals(List.of(), registry.listProviders());
  }

  private static ProviderConfiguration configuration(String id, boolean enabled) {
    return ProviderConfiguration.create(
        ProviderId.of(id),
        ProviderType.of("ollama"),
        id,
        Optional.of(URI.create("http://localhost:11434")),
        Optional.empty(),
        enabled,
        NOW);
  }

  private static ModelProvider provider(ProviderId id) {
    return new ModelProvider() {
      @Override
      public ProviderId providerId() {
        return id;
      }

      @Override
      public ProviderHealth checkHealth() {
        return ProviderHealth.available(id);
      }

      @Override
      public List<ModelDescriptor> listModels() {
        return List.of();
      }
    };
  }

  private static ModelGenerator generator() {
    return new ModelGenerator() {
      @Override
      public GenerationResult generate(GenerationRequest request) {
        throw new UnsupportedOperationException();
      }

      @Override
      public Flow.Publisher<GenerationEvent> stream(GenerationRequest request) {
        throw new UnsupportedOperationException();
      }
    };
  }
}
