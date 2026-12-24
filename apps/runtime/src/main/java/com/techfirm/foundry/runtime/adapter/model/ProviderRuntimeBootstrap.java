package com.techfirm.foundry.runtime.adapter.model;

import com.techfirm.foundry.platform.modelcatalog.domain.model.ProviderId;
import com.techfirm.foundry.platform.providermanagement.domain.model.ProviderConfiguration;
import com.techfirm.foundry.platform.providermanagement.domain.model.ProviderType;
import com.techfirm.foundry.platform.providermanagement.port.out.ProviderConfigurationStore;
import com.techfirm.foundry.runtime.adapter.ollama.OllamaProviderProperties;
import java.time.Clock;
import java.util.HashSet;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;

/**
 * Restores enabled provider configurations into the runtime registry during application startup.
 */
public class ProviderRuntimeBootstrap implements ApplicationRunner {

  private static final ProviderId DEFAULT_OLLAMA_ID = ProviderId.of("ollama");

  private final ProviderConfigurationStore store;
  private final RuntimeModelProviderRegistry registry;
  private final RuntimeModelProviderFactory adapterFactory;
  private final OllamaProviderProperties ollamaProperties;
  private final Clock clock;

  public ProviderRuntimeBootstrap(
      ProviderConfigurationStore store,
      RuntimeModelProviderRegistry registry,
      RuntimeModelProviderFactory adapterFactory,
      OllamaProviderProperties ollamaProperties,
      Clock clock) {
    this.store = Objects.requireNonNull(store, "Provider configuration store is required.");
    this.registry = Objects.requireNonNull(registry, "Runtime provider registry is required.");
    this.adapterFactory =
        Objects.requireNonNull(adapterFactory, "Runtime provider factory is required.");
    this.ollamaProperties =
        Objects.requireNonNull(ollamaProperties, "Ollama properties are required.");
    this.clock = Objects.requireNonNull(clock, "Clock is required.");
  }

  @Override
  public void run(ApplicationArguments args) {
    seedDefaultOllamaConfiguration();

    Set<ProviderId> enabledProviderIds = new HashSet<>();

    for (ProviderConfiguration configuration : store.findAll()) {
      if (!configuration.enabled()) {
        continue;
      }

      RuntimeModelProviderFactory.RuntimeProviderAdapter adapter =
          adapterFactory.create(configuration);

      registry.replace(configuration.providerId(), adapter.provider(), adapter.generator());

      enabledProviderIds.add(configuration.providerId());
    }

    for (ProviderId registeredProviderId : registry.listProviders()) {
      if (!enabledProviderIds.contains(registeredProviderId)) {
        registry.unregister(registeredProviderId);
      }
    }
  }

  private void seedDefaultOllamaConfiguration() {
    if (!ollamaProperties.isEnabled()) {
      return;
    }

    Optional<ProviderConfiguration> existing = store.findById(DEFAULT_OLLAMA_ID);

    if (existing.isPresent()) {
      return;
    }

    ProviderConfiguration defaultConfiguration =
        ProviderConfiguration.create(
            DEFAULT_OLLAMA_ID,
            ProviderType.of("ollama"),
            "Local Ollama",
            Optional.of(ollamaProperties.getBaseUrl()),
            Optional.empty(),
            true,
            clock.instant());

    store.createIfAbsent(defaultConfiguration);
  }
}
