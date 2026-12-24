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
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;

/**
 * Restores enabled provider configurations into the runtime registry during application startup.
 *
 * <p>Provider initialization is isolated: a provider that cannot be restored remains persisted but
 * unavailable at runtime. Other providers can still be restored and the application can start.
 */
public class ProviderRuntimeBootstrap implements ApplicationRunner {

  private static final Logger logger = LoggerFactory.getLogger(ProviderRuntimeBootstrap.class);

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

    Set<ProviderId> restoredProviderIds = new HashSet<>();

    for (ProviderConfiguration configuration : store.findAll()) {
      if (!configuration.enabled()) {
        continue;
      }

      try {
        RuntimeModelProviderFactory.RuntimeProviderAdapter adapter =
            adapterFactory.create(configuration);

        registry.replace(configuration.providerId(), adapter.provider(), adapter.generator());
        restoredProviderIds.add(configuration.providerId());

        logger.info(
            "Restored model provider '{}' (type '{}').",
            configuration.providerId().value(),
            configuration.providerType().value());
      } catch (RuntimeException exception) {
        logger.error(
            "Unable to restore model provider '{}' (type '{}'). "
                + "Its configuration is preserved, but it will remain unavailable until corrected.",
            configuration.providerId().value(),
            configuration.providerType().value(),
            exception);
      }
    }

    for (ProviderId registeredProviderId : registry.listProviders()) {
      if (!restoredProviderIds.contains(registeredProviderId)) {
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
