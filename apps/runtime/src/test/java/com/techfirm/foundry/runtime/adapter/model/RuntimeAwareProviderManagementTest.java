package com.techfirm.foundry.runtime.adapter.model;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.verify;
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
import com.techfirm.foundry.platform.providermanagement.port.in.ProviderManagement;
import java.net.URI;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.Flow;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class RuntimeAwareProviderManagementTest {

  private static final ProviderId PROVIDER_ID = ProviderId.of("ollama-local");
  private static final Instant NOW = Instant.parse("2026-12-24T00:00:00Z");

  @Mock private ProviderManagement delegate;
  @Mock private RuntimeModelProviderFactory adapterFactory;

  private RuntimeModelProviderRegistry registry;
  private RuntimeAwareProviderManagement management;

  @BeforeEach
  void setUp() {
    registry = new RuntimeModelProviderRegistry();
    management = new RuntimeAwareProviderManagement(delegate, registry, adapterFactory);
  }

  @Test
  void shouldActivateProviderAfterSuccessfulRegistration() {
    ProviderConfiguration configuration = configuration(true);
    RuntimeModelProviderFactory.RuntimeProviderAdapter adapter = adapter();

    when(adapterFactory.create(configuration)).thenReturn(adapter);
    when(delegate.register(configuration)).thenReturn(configuration);

    ProviderConfiguration result = management.register(configuration);

    assertEquals(configuration, result);
    assertEquals(List.of(PROVIDER_ID), registry.listProviders());
    verify(delegate).register(configuration);
  }

  @Test
  void shouldNotActivateDisabledProviderDuringRegistration() {
    ProviderConfiguration configuration = configuration(false);

    when(delegate.register(configuration)).thenReturn(configuration);

    management.register(configuration);

    assertTrue(registry.listProviders().isEmpty());
  }

  @Test
  void shouldDeactivateProviderAfterSuccessfulDisable() {
    ProviderConfiguration current = configuration(true);
    ProviderConfiguration disabled = current.withEnabled(false, NOW.plusSeconds(10));

    registry.register(PROVIDER_ID, provider(), generator());

    when(delegate.get(PROVIDER_ID)).thenReturn(current);
    when(delegate.setEnabled(PROVIDER_ID, 0, false)).thenReturn(disabled);

    ProviderConfiguration result = management.setEnabled(PROVIDER_ID, 0, false);

    assertEquals(disabled, result);
    assertTrue(registry.listProviders().isEmpty());
  }

  @Test
  void shouldActivateProviderWhenEnabled() {
    ProviderConfiguration current = configuration(false);
    ProviderConfiguration enabled = current.withEnabled(true, NOW.plusSeconds(10));
    RuntimeModelProviderFactory.RuntimeProviderAdapter adapter = adapter();

    when(delegate.get(PROVIDER_ID)).thenReturn(current);
    when(adapterFactory.create(org.mockito.ArgumentMatchers.any())).thenReturn(adapter);
    when(delegate.setEnabled(PROVIDER_ID, 0, true)).thenReturn(enabled);

    ProviderConfiguration result = management.setEnabled(PROVIDER_ID, 0, true);

    assertEquals(enabled, result);
    assertEquals(List.of(PROVIDER_ID), registry.listProviders());
  }

  @Test
  void shouldReplaceRuntimeAdapterAfterSuccessfulUpdate() {
    ProviderConfiguration current = configuration(true);
    ProviderConfiguration replacement =
        current.revise(
            "Updated Ollama",
            Optional.of(URI.create("http://localhost:11435")),
            Optional.empty(),
            true,
            NOW.plusSeconds(10));

    RuntimeModelProviderFactory.RuntimeProviderAdapter adapter = adapter();

    when(adapterFactory.create(replacement)).thenReturn(adapter);
    when(delegate.update(PROVIDER_ID, 0, replacement)).thenReturn(replacement);

    ProviderConfiguration result = management.update(PROVIDER_ID, 0, replacement);

    assertEquals(replacement, result);
    assertEquals(List.of(PROVIDER_ID), registry.listProviders());
  }

  private static ProviderConfiguration configuration(boolean enabled) {
    return ProviderConfiguration.create(
        PROVIDER_ID,
        ProviderType.of("ollama"),
        "Local Ollama",
        Optional.of(URI.create("http://localhost:11434")),
        Optional.empty(),
        enabled,
        NOW);
  }

  private static RuntimeModelProviderFactory.RuntimeProviderAdapter adapter() {
    return new RuntimeModelProviderFactory.RuntimeProviderAdapter(provider(), generator());
  }

  private static ModelProvider provider() {
    return new ModelProvider() {
      @Override
      public ProviderId providerId() {
        return PROVIDER_ID;
      }

      @Override
      public ProviderHealth checkHealth() {
        return ProviderHealth.available(PROVIDER_ID);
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
